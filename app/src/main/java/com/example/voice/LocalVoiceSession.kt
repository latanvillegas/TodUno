package com.example.voice

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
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
    private val timeout = Runnable {
        cancelListening()
        onStatus("Tiempo de escucha agotado.")
    }

    init { refreshTts() }

    fun refreshTts() {
        if (closed) return
        val epoch = ++ttsEpoch
        ready = false
        runCatching { tts?.stop(); tts?.shutdown() }
        onVoices(emptyList())
        tts = runCatching {
            TextToSpeech(context.applicationContext) { status ->
                handler.post {
                    if (!closed && ttsEpoch == epoch) {
                        ready = status == TextToSpeech.SUCCESS
                        onVoices(if (ready) localSpanishVoices() else emptyList())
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
        val engine = tts
        val voices = if (ready) localSpanishVoices() else emptyList()
        val voice = voices.firstOrNull { it.name == voiceName } ?: voices.firstOrNull()
        if (engine == null || voice == null) {
            onStatus("No hay una voz española local instalada. Instálala en los ajustes de síntesis de voz de Android.")
            return
        }
        val success = runCatching {
            engine.setVoice(voice) == TextToSpeech.SUCCESS &&
                engine.setSpeechRate(rate.coerceIn(.5f, 2f)) == TextToSpeech.SUCCESS &&
                engine.setPitch(pitch.coerceIn(.7f, 1.3f)) == TextToSpeech.SUCCESS &&
                engine.speak(text.take(2000), TextToSpeech.QUEUE_FLUSH, null, "toduno-response") == TextToSpeech.SUCCESS
        }.getOrDefault(false)
        if (!success) onStatus("No se pudo reproducir la voz local.")
    }

    fun listen(language: String = "es-ES") {
        if (closed) return
        cancelListening()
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
    }
}
