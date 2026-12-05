package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

internal enum class VoiceProvider { AUTOMATIC, FUTO, ANDROID, TODUNO_ENGINE }

internal object ExternalVoiceProvider {
    const val FUTO_PACKAGE = "org.futo.voiceinput"
    const val ENGINE_PACKAGE = "com.toduno.voiceengine"
    const val ENGINE_ACTIVITY = "com.toduno.voiceengine.EngineActivity"
    const val ENGINE_IMPORT = "com.toduno.voiceengine.IMPORT_MODEL"
    const val FUTO_SITE = "https://voiceinput.futo.tech/"
    const val WHISPER_TINY_URL = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-whisper-tiny.tar.bz2"
    const val WHISPER_BASE_URL = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-whisper-base.tar.bz2"
    const val SUPERTONIC_URL = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/sherpa-onnx-supertonic-3-tts-int8-2026-05-11.tar.bz2"
    const val PIPER_GUIDE = "https://k2-fsa.github.io/sherpa/onnx/faqs/update-v1.x-to-v2.x-espeak-ng.html"
    val languages = listOf("es-PE" to "Español (Perú)", "es-ES" to "Español (España)",
        "es-MX" to "Español (México)", "es-US" to "Español (EE. UU.)", "es" to "Español")

    fun saved(value: String?): VoiceProvider = VoiceProvider.entries.firstOrNull { it.name == value }
        ?: VoiceProvider.AUTOMATIC

    fun language(value: String?): String = value?.replace('_', '-')?.takeIf { it.matches(Regex("(?i)es(?:-[a-z0-9]{2,8})?")) } ?: "es-ES"

    fun recognitionIntent(language: String) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, ExternalVoiceProvider.language(language))
        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
    }

    fun futoIntent(language: String) = recognitionIntent(language).setPackage(FUTO_PACKAGE)

    fun hasFuto(context: Context): Boolean = runCatching {
        futoIntent("es").resolveActivity(context.packageManager) != null
    }.getOrDefault(false)

    fun engineIntent(action: String, model: String? = null) = Intent(action)
        .setClassName(ENGINE_PACKAGE, ENGINE_ACTIVITY)
        .apply { if (model != null) putExtra("model_kind", model) }

    fun hasEngine(context: Context): Boolean = runCatching {
        engineIntent(ENGINE_IMPORT).resolveActivity(context.packageManager) != null
    }.getOrDefault(false)

    fun localAvailable(context: Context): Boolean = Build.VERSION.SDK_INT >= 31 &&
        runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false)

    fun resolve(provider: VoiceProvider, hasFuto: Boolean, androidLocal: Boolean = true): VoiceProvider = when (provider) {
        VoiceProvider.AUTOMATIC -> if (androidLocal) VoiceProvider.ANDROID else if (hasFuto) VoiceProvider.FUTO else VoiceProvider.ANDROID
        else -> provider
    }

    /** Prefer the selected Spanish locale, then a compatible installed Spanish variant. */
    fun chooseSpanish(preferred: String, available: List<String>): String? {
        val candidates = available.filter { it.replace('_', '-').matches(Regex("(?i)es(?:-[a-z0-9]{2,8})?")) }
        return candidates.firstOrNull { it.replace('_', '-').equals(preferred.replace('_', '-'), true) }
            ?: candidates.firstOrNull { it.replace('_', '-').equals("es-ES", true) }
            ?: candidates.firstOrNull()
    }

    fun errorMessage(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO -> "No se pudo capturar audio (3). Comprueba que el micrófono no esté bloqueado o en uso."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permiso de micrófono insuficiente (9). Revisa los permisos de Android."
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "El idioma no es compatible (12). Selecciona otra variante de español o FUTO."
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "Falta el modelo del idioma (13). Instala el idioma offline o utiliza FUTO."
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No se reconoció voz ($code). Acércate al micrófono y vuelve a intentarlo."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "El reconocedor está ocupado (8). Cancela otra grabación y vuelve a intentarlo."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "El servicio necesita conexión ($code). Usa un modelo descargado o FUTO. TodUno no cambiará a reconocimiento remoto."
        else -> "Error del reconocimiento local ($code). Comprueba el servicio, idioma y permisos, o selecciona FUTO."
    }
}
