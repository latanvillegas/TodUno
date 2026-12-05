package com.toduno.voiceengine

import java.io.BufferedInputStream
import java.io.File
import java.io.FilterInputStream
import java.io.InputStream
import java.security.MessageDigest
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream

/** Read model data only from official-style archives; never extract scripts or links. */
internal object OfficialModelArchive {
    private const val MAX_ENTRIES = 4096
    private const val MAX_DECOMPRESSED = 1024L * 1024 * 1024
    private val whisperPrefixes = setOf("tiny", "base")
    private val whisperNames = whisperPrefixes.flatMap {
        listOf("$it-encoder.int8.onnx", "$it-decoder.int8.onnx", "$it-tokens.txt")
    }.toSet()

    fun isBzip2(input: BufferedInputStream): Boolean {
        input.mark(4)
        val header = ByteArray(3)
        val count = input.read(header)
        input.reset()
        return count == 3 && BZip2CompressorInputStream.matches(header, count)
    }

    internal fun wanted(name: String, kind: NeuralPack): Boolean {
        val file = name.substringAfterLast('/')
        return when (kind) {
            NeuralPack.WHISPER -> file in whisperNames
            NeuralPack.SUPERTONIC -> file in VoiceModelStore.supertonicFiles
            NeuralPack.PIPER -> false
        }
    }

    /** Bound even skipped content and tar metadata, not just extracted files. */
    private class Bounded(source: InputStream) : FilterInputStream(source) {
        private var consumed = 0L
        private fun add(n: Long) {
            if (n > 0) {
                consumed += n
                require(consumed <= MAX_DECOMPRESSED) { "Archivo descomprimido demasiado grande" }
            }
        }
        override fun read(): Int = super.read().also { if (it >= 0) add(1) }
        override fun read(b: ByteArray, off: Int, len: Int): Int =
            `in`.read(b, off, len).also { add(it.toLong()) }
        override fun skip(n: Long): Long = super.skip(n).also { add(it) }
    }

    suspend fun extract(input: InputStream, staging: File, kind: NeuralPack, digest: MessageDigest) {
        require(kind != NeuralPack.PIPER) { "Piper necesita un ZIP preparado con léxico compatible." }
        var total = 0L
        var entries = 0
        val found = HashSet<String>()
        val buffer = ByteArray(64 * 1024)
        TarArchiveInputStream(Bounded(BZip2CompressorInputStream(input))).use { tar ->
            while (true) {
                currentCoroutineContext().ensureActive()
                val entry = tar.nextEntry ?: break
                require(++entries <= MAX_ENTRIES && VoiceModelStore.safeEntry(entry.name)) { "Archivo TAR no válido" }
                require(!entry.isSymbolicLink && !entry.isLink && !entry.isSparse &&
                    (entry.isDirectory || entry.isFile)) { "Entrada TAR no permitida" }
                if (entry.isDirectory) continue
                val name = entry.name.substringAfterLast('/')
                val keep = wanted(entry.name, kind)
                val output = File(staging, name)
                if (keep) {
                    require(found.add(name) && !output.exists() && entry.size > 0 &&
                        entry.size <= kind.maxBytes - total) { "Modelo duplicado o demasiado grande" }
                    digest.update(name.toByteArray(Charsets.UTF_8))
                    output.outputStream().buffered().use { out ->
                        var written = 0L
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val count = tar.read(buffer)
                            if (count < 0) break
                            total += count
                            written += count
                            require(total <= kind.maxBytes)
                            digest.update(buffer, 0, count)
                            out.write(buffer, 0, count)
                        }
                        require(written == entry.size) { "Modelo truncado" }
                    }
                } else {
                    // Consume skipped data in bounded chunks; do not write it to storage.
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        if (tar.read(buffer) < 0) break
                    }
                }
            }
        }
        if (kind == NeuralPack.WHISPER) {
            require(whisperPrefixes.any { prefix ->
                found == setOf("$prefix-encoder.int8.onnx", "$prefix-decoder.int8.onnx", "$prefix-tokens.txt")
            }) { "Se necesita un Whisper Tiny o Base multilingüe INT8 completo." }
        } else require(found == VoiceModelStore.supertonicFiles.toSet()) { "Supertonic 3 INT8 incompleto." }
    }
}
