package com.toduno.voiceengine

import android.media.AudioFormat
import android.speech.tts.SynthesisCallback
import android.speech.tts.SynthesisRequest
import android.speech.tts.TextToSpeech
import android.speech.tts.TextToSpeechService
import android.speech.tts.Voice
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference

/** Android's standard TTS protocol; callers receive PCM from the installed model, never a network request. */
class NeuralTtsService : TextToSpeechService() {
    private val current = AtomicReference<Job?>(null)
    private fun selectedKind(): NeuralPack =
        if (getSharedPreferences("engine", MODE_PRIVATE).getString("tts_pack", null) == "PIPER") NeuralPack.PIPER else NeuralPack.SUPERTONIC
    private fun installed() = VoiceModelStore.selected(this, selectedKind()) != null
    override fun onGetLanguage(): Array<String> = arrayOf("spa", "ESP", "")
    override fun onIsLanguageAvailable(lang: String?, country: String?, variant: String?): Int {
        if (lang != "spa" && lang != "es") return TextToSpeech.LANG_NOT_SUPPORTED
        return if (!installed()) TextToSpeech.LANG_MISSING_DATA else TextToSpeech.LANG_AVAILABLE
    }
    override fun onLoadLanguage(lang: String?, country: String?, variant: String?): Int =
        onIsLanguageAvailable(lang, country, variant)
    override fun onGetVoices(): List<Voice> = if (installed()) listOf(
        Voice("toduno-es", Locale.forLanguageTag("es-ES"), Voice.QUALITY_HIGH,
            Voice.LATENCY_HIGH, false, emptySet())
    ) else emptyList()
    override fun onIsValidVoiceName(voiceName: String?): Int =
        if (voiceName == "toduno-es" && installed()) TextToSpeech.SUCCESS else TextToSpeech.ERROR
    override fun onLoadVoice(voiceName: String?): Int = onIsValidVoiceName(voiceName)
    override fun onGetDefaultVoiceNameFor(lang: String?, country: String?, variant: String?): String? =
        if (onIsLanguageAvailable(lang, country, variant) >= 0) "toduno-es" else null
    override fun onStop() { current.get()?.cancel() }
    override fun onDestroy() { onStop(); super.onDestroy() }
    override fun onSynthesizeText(request: SynthesisRequest, callback: SynthesisCallback) {
        if (!installed()) { callback.error(TextToSpeech.ERROR_NOT_INSTALLED_YET); return }
        val job = Job()
        current.getAndSet(job)?.cancel()
        try {
            val text = request.charSequenceText.toString()
            if (text.isBlank()) { callback.error(); return }
            // Limit work per synthesis request; do not silently truncate.
            require(text.length <= TextToSpeech.getMaxSpeechInputLength())
            val chunks = text.chunked(380)
            var started = false
            var rate = 0
            runBlocking(job) {
                for (chunk in chunks) {
                    val pcm = NeuralVoiceEngine.synthesize(applicationContext, chunk, request.speechRate / 100f, selectedKind())
                    if (!job.isActive) throw CancellationException()
                    if (!started) {
                        rate = pcm.sampleRate
                        check(callback.start(rate, AudioFormat.ENCODING_PCM_16BIT, 1) == TextToSpeech.SUCCESS)
                        started = true
                    }
                    check(rate == pcm.sampleRate)
                    val limit = callback.maxBufferSize and -2
                    check(limit > 0)
                    var offset = 0
                    while (offset < pcm.bytes.size && job.isActive) {
                        val count = minOf(limit, pcm.bytes.size - offset)
                        check(callback.audioAvailable(pcm.bytes, offset, count) == TextToSpeech.SUCCESS)
                        offset += count
                    }
                }
                if (job.isActive) callback.done()
            }
        } catch (_: CancellationException) { callback.error() }
        catch (_: Exception) { callback.error(TextToSpeech.ERROR_SYNTHESIS) }
        catch (_: LinkageError) { callback.error(TextToSpeech.ERROR_SYNTHESIS) }
        finally { current.compareAndSet(job, null); job.cancel() }
    }
}
