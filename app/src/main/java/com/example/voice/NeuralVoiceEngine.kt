package com.example.voice

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.abs

/** Serialize native model allocation and release. No model remains resident between requests. */
internal object NeuralVoiceEngine {
    private val nativeMutex = Mutex()
    private const val RATE = 16000
    private const val MAX_SAMPLES = RATE * 15

    @SuppressLint("MissingPermission")
    suspend fun listen(context: Context, onTranscribing: suspend () -> Unit): String = nativeMutex.withLock {
        withContext(Dispatchers.IO) {
            check(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
            val pack = VoiceModelStore.selected(context, NeuralPack.WHISPER) ?: error("Importa un modelo Whisper primero")
            val dir = VoiceModelStore.modelRoot(pack, NeuralPack.WHISPER)
            val min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            require(min > 0) { "Micrófono no compatible" }
            val samples = FloatArray(MAX_SAMPLES)
            val pcm = ShortArray(320)
            var count = 0
            var voiced = false
            var silence = 0
            val record = AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, maxOf(min, 6400))
            try {
                check(record.state == AudioRecord.STATE_INITIALIZED) { "No se pudo abrir el micrófono" }
                record.startRecording()
                check(record.recordingState == AudioRecord.RECORDSTATE_RECORDING)
                val deadline = android.os.SystemClock.elapsedRealtime() + 15_000L
                while (count < samples.size && android.os.SystemClock.elapsedRealtime() < deadline) {
                    currentCoroutineContext().ensureActive()
                    val n = record.read(pcm, 0, minOf(pcm.size, samples.size - count), AudioRecord.READ_NON_BLOCKING)
                    if (n < 0) error("Error de micrófono: $n")
                    if (n == 0) { delay(10); continue }
                    var energy = 0.0
                    for (i in 0 until n) {
                        val v = pcm[i] / 32768f
                        samples[count++] = v
                        energy += v * v
                    }
                    if (energy / n > .00015) { voiced = true; silence = 0 } else if (voiced) silence += n
                    if (voiced && silence >= RATE && count >= RATE) break
                }
            } finally {
                runCatching { record.stop() }
                record.release()
            }
            require(voiced && count >= 3200) { "No se detectó voz" }
            onTranscribing()
            currentCoroutineContext().ensureActive()
            val recognizer = OfflineRecognizer(config = OfflineRecognizerConfig(
                modelConfig = OfflineModelConfig(
                    whisper = OfflineWhisperModelConfig(
                        encoder = VoiceModelStore.file(dir) { it.extension == "onnx" && it.name.contains("encoder") }.absolutePath,
                        decoder = VoiceModelStore.file(dir) { it.extension == "onnx" && it.name.contains("decoder") }.absolutePath,
                        language = "es", task = "transcribe"
                    ),
                    tokens = VoiceModelStore.file(dir) { it.name.endsWith("tokens.txt") }.absolutePath,
                    modelType = "whisper", numThreads = 2, provider = "cpu"
                )
            ))
            try {
                val stream = recognizer.createStream()
                try {
                    stream.acceptWaveform(samples.copyOf(count), RATE)
                    recognizer.decode(stream)
                    currentCoroutineContext().ensureActive()
                    recognizer.getResult(stream).text.trim().take(256)
                } finally { stream.release() }
            } finally { recognizer.release() }
        }
    }

    suspend fun speak(context: Context, text: String, speed: Float) = nativeMutex.withLock {
        withContext(Dispatchers.IO) {
            val pack = VoiceModelStore.selected(context, NeuralPack.PIPER) ?: error("Importa una voz Piper primero")
            val dir = VoiceModelStore.modelRoot(pack, NeuralPack.PIPER)
            val tts = OfflineTts(config = OfflineTtsConfig(
                model = OfflineTtsModelConfig(vits = OfflineTtsVitsModelConfig(
                    model = VoiceModelStore.file(dir) { it.extension == "onnx" }.absolutePath,
                    tokens = java.io.File(dir, "tokens.txt").absolutePath,
                    dataDir = java.io.File(dir, "espeak-ng-data").absolutePath
                ), numThreads = 2, provider = "cpu")
            ))
            val audio = try {
                tts.generate(text.take(400), sid = 0, speed = speed.coerceIn(.5f, 2f))
            } finally { tts.release() }
            currentCoroutineContext().ensureActive()
            require(audio.sampleRate in 8000..48000 && audio.samples.isNotEmpty() &&
                audio.samples.size <= audio.sampleRate * 90) { "Audio fuera de límites" }
            val pcm = ShortArray(audio.samples.size) { i ->
                (audio.samples[i].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
            }
            val track = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(audio.sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setBufferSizeInBytes(pcm.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
            try {
                check(track.state == AudioTrack.STATE_INITIALIZED)
                check(track.write(pcm, 0, pcm.size) == pcm.size)
                track.play()
                val deadline = android.os.SystemClock.elapsedRealtime() + pcm.size * 1000L / audio.sampleRate + 2000
                while (track.playbackHeadPosition < pcm.size && android.os.SystemClock.elapsedRealtime() < deadline) {
                    currentCoroutineContext().ensureActive()
                    delay(30)
                }
            } finally { runCatching { track.stop() }; track.release() }
        }
    }
}
