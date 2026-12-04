package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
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
    private val timeout = Runnable {
        cancelListening()
        onStatus("Tiempo de escucha agotado.")
    }

    init {
        tts = runCatching {
            TextToSpeech(context.applicationContext) { status ->
                handler.post {
                    if (!closed) {
                        ready = status == TextToSpeech.SUCCESS
                        onVoices(if (ready) localSpanishVoices() else emptyList())
                        if (!ready) onStatus("No se pudo iniciar la síntesis de voz.")
                    }
                }
            }
        }.getOrNull()
        if (tts == null) handler.post { if (!closed) onStatus("Síntesis de voz no disponible.") }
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

    fun listen() {
        if (closed) return
        cancelListening()
        tts?.stop()
        if (Build.VERSION.SDK_INT < 31) {
            onStatus("El reconocimiento local de Android requiere Android 12 o superior. Puedes escribir la consulta.")
            return
        }
        if (!runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false)) {
            onStatus("No hay servicio de reconocimiento local disponible. Puedes escribir la consulta.")
            return
        }
        startOnDevice()
    }

    @RequiresApi(31)
    private fun startOnDevice() {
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
                    onStatus("No se pudo reconocer la voz local (código $error). Comprueba el idioma instalado o escribe la consulta.")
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
            active.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-PE")
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            })
        } catch (_: RuntimeException) {
            finish()
            onStatus("No se pudo iniciar la escucha local.")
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
