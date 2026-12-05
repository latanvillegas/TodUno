package com.example.voice

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.tts.UtteranceProgressListener
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.annotation.RequiresApi
import java.util.Locale

/** Main-thread session; never falls back to a potentially network-backed recognizer. */
internal class LocalVoiceSession(
    private val context: Context,
    private val onVoices: (List<Voice>) -> Unit,
    private val onListening: (Boolean) -> Unit,
    private val onTranscript: (String) -> Unit,
    private val onStatus: (String) -> Unit
) : AutoCloseable {
    private val handler = Handler(Looper.getMainLooper())
    private var closed = false
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ready = false
    private var ttsEpoch = 0L
    private val basic = BasicVoicePlayer(context.applicationContext, onStatus)
    private var utterance = 0L
    private var pendingSpeech: Pair<String,String>? = null
    private val prefs = context.applicationContext.getSharedPreferences("toduno_voice", Context.MODE_PRIVATE)
    private fun fallback(text: String) {
        if (!basic.play(text)) onStatus("Voz básica no disponible para esta respuesta. Consulta el texto en pantalla o instala una voz española local.")
    }
    fun localStatus(): Boolean = ExternalVoiceProvider.localAvailable(context)
    private val timeout = Runnable {
        cancelListening()
        onStatus("Tiempo de escucha agotado.")
    }

    init { refreshTts() }

    fun refreshTts() {
        if (closed) return
        val epoch = ++ttsEpoch
        pendingSpeech = null
        basic.stop()
        ready = false
        runCatching { tts?.stop(); tts?.shutdown() }
        onVoices(emptyList())
        tts = runCatching {
            TextToSpeech(context.applicationContext) { status ->
                handler.post {
                    if (!closed && ttsEpoch == epoch) {
                        ready = status == TextToSpeech.SUCCESS
                        onVoices(if (ready) localSpanishVoices() else emptyList())
                        if (ready) tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) = Unit
                            override fun onDone(utteranceId: String?) { handler.post { if (pendingSpeech?.first == utteranceId) pendingSpeech = null } }
                            override fun onError(utteranceId: String?) {
                                handler.post {
                                    if (!closed && ttsEpoch == epoch && pendingSpeech?.first == utteranceId) {
                                        val text = pendingSpeech?.second
                                        pendingSpeech = null
                                        if (text != null) fallback(text)
                                    }
                                }
                            }
                        })
                        // Keep recognition status independent of asynchronous TTS initialization.
                    }
                }
            }
        }.getOrNull()

    }

    private fun localSpanishVoices(): List<Voice> = runCatching {
        tts?.voices.orEmpty().filter {
            it.locale.language == "es" && !it.isNetworkConnectionRequired &&
                TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features
        }.sortedWith(compareByDescending<Voice> { it.locale.country == "PE" }
            .thenByDescending { it.quality }.thenBy { it.name })
    }.getOrDefault(emptyList())

    fun speak(text: String, voiceName: String, rate: Float, pitch: Float) {
        if (closed) return
        cancelListening()
        basic.stop()
        pendingSpeech = null
        runCatching { tts?.stop() }
        if (prefs.getBoolean("basic_voice_only", false)) { fallback(text); return }
        val engine = tts
        val voices = if (ready) localSpanishVoices() else emptyList()
        val voice = voices.firstOrNull { it.name == voiceName } ?: voices.firstOrNull()
        if (engine == null || voice == null) {
            fallback(text)
            return
        }
        val id = "toduno-response-" + (++utterance)
        pendingSpeech = id to text
        val success = runCatching {
            engine.setVoice(voice) == TextToSpeech.SUCCESS &&
                engine.setSpeechRate(rate.coerceIn(.5f, 2f)) == TextToSpeech.SUCCESS &&
                engine.setPitch(pitch.coerceIn(.7f, 1.3f)) == TextToSpeech.SUCCESS &&
                engine.speak(text.take(2000), TextToSpeech.QUEUE_FLUSH, null, id) == TextToSpeech.SUCCESS
        }.getOrDefault(false)
        if (!success) { pendingSpeech = null; fallback(text) }
    }

    fun listen(language: String = "es-ES") {
        if (closed) return
        cancelListening()
        pendingSpeech = null
        basic.stop()
        tts?.stop()
        if (Build.VERSION.SDK_INT < 31) {
            onStatus("El reconocedor local de Android requiere Android 12+. Selecciona FUTO Voice Input para usar voz externa o escribe.")
            return
        }
        if (!runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false)) {
            onStatus("Android no tiene un servicio de reconocimiento local disponible. Instala FUTO Voice Input o escribe.")
            return
        }
        startOnDevice(language)
    }

    @RequiresApi(31)
    private fun startOnDevice(language: String) {
        val active = runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(context) }.getOrNull()
        if (active == null) {
            onStatus("No se pudo abrir el reconocedor local.")
            return
        }
        recognizer = active
        fun current() = !closed && recognizer === active
        fun finish() {
            if (!current()) return
            recognizer = null
            handler.removeCallbacks(timeout)
            runCatching { active.destroy() }
            onListening(false)
        }
        try {
            active.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { if (current()) onStatus("Escuchando…") }
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() { if (current()) onStatus("Interpretando…") }
                override fun onError(error: Int) {
                    if (!current()) return
                    finish()
                    onStatus(ExternalVoiceProvider.errorMessage(error))
                }
                override fun onResults(results: Bundle?) {
                    if (!current()) return
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.take(256)
                    finish()
                    if (!text.isNullOrBlank()) onTranscript(text) else onStatus("No se reconoció ninguna pregunta.")
                }
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            onListening(true)
            onStatus("Preparando micrófono local…")
            handler.postDelayed(timeout, 20_000L)
            active.startListening(ExternalVoiceProvider.recognitionIntent(language))
        } catch (_: RuntimeException) {
            finish()
            onStatus("No se pudo iniciar la escucha local.")
        }
    }

    fun prepareRecognition(language: String, onLanguage: (String) -> Unit) {
        if (closed) return
        stop()
        if (!localStatus()) {
            onStatus("No hay reconocedor offline de Android. La consulta escrita y voz básica siguen disponibles; proveedores externos son opcionales.")
            return
        }
        if (Build.VERSION.SDK_INT < 33) {
            onStatus("Reconocedor local disponible. Pulsa Probar micrófono; Android 12 no permite comprobar idiomas por esta interfaz.")
            return
        }
        checkLanguages(language, onLanguage)
    }

    @RequiresApi(33)
    private fun checkLanguages(language: String, onLanguage: (String) -> Unit) {
        val active = runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(context) }.getOrNull()
        if (active == null) { onStatus("No se pudo consultar el servicio local."); return }
        recognizer = active
        onStatus("Comprobando idiomas de Android…")
        handler.postDelayed(timeout, 20_000L)
        try {
            active.checkRecognitionSupport(ExternalVoiceProvider.recognitionIntent(language), context.mainExecutor,
                object : RecognitionSupportCallback {
                    override fun onSupportResult(support: RecognitionSupport) {
                        if (closed || recognizer !== active) return
                        handler.removeCallbacks(timeout)
                        val installed = ExternalVoiceProvider.chooseSpanish(language, support.installedOnDeviceLanguages)
                        if (installed != null) {
                            cancelListening()
                            onLanguage(installed.replace('_', '-'))
                            onStatus("Idioma local preparado: $installed. Pulsa Probar micrófono.")
                            return
                        }
                        val pending = ExternalVoiceProvider.chooseSpanish(language, support.pendingOnDeviceLanguages)
                        if (pending != null) {
                            cancelListening()
                            onStatus("Android está instalando $pending. Prueba después.")
                            return
                        }
                        val candidate = ExternalVoiceProvider.chooseSpanish(language, support.supportedOnDeviceLanguages)
                        if (candidate == null) {
                            cancelListening()
                            onStatus("El servicio no informa de un idioma español descargable. Prueba el micrófono o configura Android.")
                            return
                        }
                        onLanguage(candidate.replace('_', '-'))
                        try {
                            active.triggerModelDownload(ExternalVoiceProvider.recognitionIntent(candidate.replace('_', '-')))
                            onStatus("Android recibió la solicitud del idioma $candidate. Puede necesitar conexión. Comprueba de nuevo cuando termine.")
                        } catch (_: RuntimeException) {
                            cancelListening()
                            onStatus("El servicio no permite instalar este idioma automáticamente.")
                        }
                    }
                    override fun onError(error: Int) {
                        if (closed || recognizer !== active) return
                        cancelListening()
                        onStatus("No se pudo comprobar el idioma ($error). Prueba el micrófono o configura Android.")
                    }
                })
        } catch (_: RuntimeException) {
            cancelListening()
            onStatus("Este servicio no admite el diagnóstico de idiomas. Prueba el micrófono.")
        }
    }

    fun downloadLanguage(language: String) {
        if (closed) return
        stop()
        if (Build.VERSION.SDK_INT < 33) {
            onStatus("Instala los datos de reconocimiento en los ajustes de Android o utiliza FUTO.")
            return
        }
        if (!runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false)) {
            onStatus("No hay un servicio local que pueda instalar ese idioma. Utiliza FUTO.")
            return
        }
        requestLocalModel(language)
    }

    @RequiresApi(33)
    private fun requestLocalModel(language: String) {
        val active = runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(context) }.getOrNull()
        if (active == null) { onStatus("No se pudo acceder al servicio local."); return }
        recognizer = active
        try {
            active.triggerModelDownload(ExternalVoiceProvider.recognitionIntent(language))
            onStatus("Solicitud de descarga enviada al servicio de Android. Puede requerir Internet y confirmación. Prueba después de instalar el idioma.")
        } catch (_: RuntimeException) {
            cancelListening()
            onStatus("El servicio no admite instalar el idioma desde aquí. Configúralo externamente o usa FUTO.")
        }
    }

    fun cancelListening() {
        handler.removeCallbacks(timeout)
        val active = recognizer
        recognizer = null
        if (active != null) {
            runCatching { active.cancel() }
            runCatching { active.destroy() }
        }
        onListening(false)
    }

    fun stop() {
        pendingSpeech = null
        basic.stop()
        cancelListening()
        runCatching { tts?.stop() }
    }

    override fun close() {
        if (closed) return
        closed = true
        stop()
        handler.removeCallbacksAndMessages(null)
        runCatching { tts?.shutdown() }
        tts = null
        basic.close()
    }
}
