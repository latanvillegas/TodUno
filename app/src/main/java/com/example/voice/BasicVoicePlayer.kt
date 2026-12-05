package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.Normalizer
import java.util.Locale
import java.util.zip.GZIPInputStream
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/** Limited deterministic grammar. Never speak a partially understood answer. */
internal object BasicVoiceGrammar {
    private val prefixes = listOf("la hora local es ", "hoy es ", "manana sera ",
        "la fase lunar calculada para hoy es ", "la iluminacion lunar calculada para hoy es ",
        "la distancia geocentrica estimada de la luna hoy es ", "la proxima luna ",
        "el resultado es ", "el resultado de la calculadora es ")
    private val fixed = setOf("hola. soy el asistente de voz de toduno.", "temporizador iniciado.",
        "temporizador finalizado.", "consulta la respuesta en pantalla.", "prueba de voz.")
    private val words = ("la hora local es horas y minutos de manana tarde noche hoy sera lunes martes miercoles jueves viernes sabado domingo enero febrero marzo abril mayo junio julio agosto septiembre octubre noviembre diciembre fase lunar calculada para hoy luna nueva creciente cuarto gibosa llena menguante con por ciento iluminacion distancia geocentrica estimada kilometros proxima el resultado calculadora menos coma mil hola soy asistente voz toduno temporizador iniciado finalizado consulta respuesta en pantalla prueba uno un a pe eme").split(" ").toSet()
    private fun normalize(text: String) =
        Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").replace(Regex("[\\s\\p{Zs}]+"), " ").trim()
    private fun number(n: Int): List<String> {
        if (n < 30) return listOf("n$n")
        if (n < 100) return if (n % 10 == 0) listOf("n$n")
            else listOf("n${n / 10 * 10}", "w_y", "n${n % 10}")
        if (n < 1000) {
            if (n % 100 == 0) return listOf("n$n")
            val hundred = if (n < 200) "w_ciento" else "n${n / 100 * 100}"
            return listOf(hundred) + number(n % 100)
        }
        return (if (n / 1000 == 1) emptyList() else number(n / 1000)) +
            listOf("w_mil") + (if (n % 1000 == 0) emptyList() else number(n % 1000))
    }
    fun clips(text: String): List<String>? {
        var q = normalize(text)
        if (prefixes.none { q.startsWith(it) } && q !in fixed) return null
        if (q.startsWith("la hora local es ")) {
            val match = Regex("^la hora local es (\\d{1,2}):(\\d{2})(?:\\s*([ap])\\.?\\s*m\\.?)?\\.?$").matchEntire(q) ?: return null
            val h = match.groupValues[1].toInt()
            val m = match.groupValues[2].toInt()
            if (h !in 0..23 || m !in 0..59) return null
            q = "la hora local es $h horas y $m minutos" +
                when (match.groupValues[3]) { "a" -> " a eme"; "p" -> " pe eme"; else -> "" }
        }
        if (q.startsWith("el resultado") && q.none { it.isDigit() }) return null
        val tokens = Regex("[+-]?\\d+(?:[.,]\\d+)?|[a-z]+|[^\\s]").findAll(q).map { it.value }.toList()
        val result = mutableListOf<String>()
        for (token in tokens) {
            when {
                token in setOf(".", ",", ";") -> Unit
                token in words -> result += "w_$token"
                token.matches(Regex("-?\\d{1,6}(?:[.,]\\d{1,10})?")) -> {
                    if (token.startsWith("-")) result += "w_menos"
                    val parts = token.removePrefix("-").split('.', ',')
                    result += number(parts[0].toInt())
                    if (parts.size == 2) {
                        result += "w_coma"
                        result += parts[1].map { "n$it" }
                    }
                }
                else -> return null
            }
        }
        return result.takeIf { it.isNotEmpty() && it.size <= 64 }
    }
}

/** Single bounded PCM buffer, no inference runtime and no temporary recordings. */
internal class BasicVoicePlayer(private val context: Context, private val onStatus: (String) -> Unit) : AutoCloseable {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null
    private var epoch = 0L
    private val decode = IntArray(256) { code ->
        val q = (code - 128).coerceIn(-127, 127)
        val magnitude = ((256.0.pow(abs(q) / 127.0) - 1) / 255 * 32768).roundToInt()
        (if (q < 0) -magnitude else magnitude).coerceIn(-32768,32767)
    }
    fun play(text: String): Boolean {
        stop()
        val clips = BasicVoiceGrammar.clips(text) ?: return false
        val id = epoch
        job = scope.launch {
            try {
                val data = withContext(Dispatchers.IO) {
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    for (clip in clips) {
                        currentCoroutineContext().ensureActive()
                        context.assets.open("voice_basic/$clip.ulaw.bin").use { asset ->
                            GZIPInputStream(asset).use { pcm ->
                                while (true) {
                                    currentCoroutineContext().ensureActive()
                                    val n = pcm.read(buffer)
                                    if (n < 0) break
                                    require(out.size() + n * 2 <= 1_920_000)
                                    repeat(n) { index ->
                                        val sample = decode[buffer[index].toInt() and 255]
                                        out.write(sample and 255)
                                        out.write((sample shr 8) and 255)
                                    }
                                }
                            }
                        }
                    }
                    out.toByteArray()
                }
                if (id != epoch) return@launch
                onStatus("Voz básica local · sin conexión")
                withContext(Dispatchers.IO) {
                    require(data.isNotEmpty() && data.size % 2 == 0)
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                        .setAudioFormat(AudioFormat.Builder().setSampleRate(16000)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                        .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(data.size).build()
                    try {
                        check(track.state == AudioTrack.STATE_INITIALIZED)
                        check(track.write(data, 0, data.size) == data.size)
                        currentCoroutineContext().ensureActive()
                        track.play()
                        val deadline = SystemClock.elapsedRealtime() + data.size * 1000L / 32000 + 1500
                        while (track.playbackHeadPosition < data.size / 2 && SystemClock.elapsedRealtime() < deadline) {
                            delay(25)
                        }
                    } finally { runCatching { track.stop() }; track.release() }
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { if (id == epoch) onStatus("No se pudo leer con la voz básica. La respuesta está en pantalla.") }
        }
        return true
    }
    fun stop() { epoch++; job?.cancel(); job = null }
    override fun close() { stop(); scope.cancel() }
}
