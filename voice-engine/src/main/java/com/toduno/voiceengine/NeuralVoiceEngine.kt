package com.toduno.voiceengine

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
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
import com.k2fsa.sherpa.onnx.OfflineTtsSupertonicModelConfig
import com.k2fsa.sherpa.onnx.GenerationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withLock

/** Serialize native model allocation and release. No model remains resident between requests. */
internal object NeuralVoiceEngine {
    private val nativeMutex = VoiceModelStore.access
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
            val pcm = ByteArray(audio.samples.size * 2)
            for (i in audio.samples.indices) {
                val value = (audio.samples[i].coerceIn(-1f, 1f) * 32767f).toInt()
                pcm[2*i] = value.toByte()
                pcm[2*i+1] = (value shr 8).toByte()
            }
            Pcm(audio.sampleRate, pcm)
        }
    }
}
