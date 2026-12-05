package com.toduno.voiceengine

import kotlinx.coroutines.runBlocking
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorOutputStream
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest

class OfficialModelArchiveTest {
    private fun archive(names: List<String>): ByteArray {
        val bytes = ByteArrayOutputStream()
        TarArchiveOutputStream(BZip2CompressorOutputStream(bytes)).use { tar ->
            names.forEach { name ->
                val data = ByteArray(32) { 1 }
                val entry = TarArchiveEntry(name, true).apply { size = data.size.toLong() }
                tar.putArchiveEntry(entry)
                tar.write(data)
                tar.closeArchiveEntry()
            }
        }
        return bytes.toByteArray()
    }
    private fun extract(names: List<String>, kind: NeuralPack): Set<String> {
        val folder = kotlin.io.path.createTempDirectory("model-tar-test").toFile()
        try {
            val input = ByteArrayInputStream(archive(names)).buffered()
            assertTrue(OfficialModelArchive.isBzip2(input))
            runBlocking { OfficialModelArchive.extract(input, folder, kind, MessageDigest.getInstance("SHA-256")) }
            return folder.listFiles().orEmpty().map { it.name }.toSet()
        } finally { folder.deleteRecursively() }
    }
    @Test fun officialWhisperKeepsOnlyInt8() {
        val names = listOf("tiny-encoder.int8.onnx", "tiny-decoder.int8.onnx", "tiny-tokens.txt")
        assertEquals(names.toSet(), extract((names + listOf("tiny-encoder.onnx", "tiny-decoder.onnx",
            "test.py", "test_wavs/sample.wav")).map { "sherpa-onnx-whisper-tiny/$it" }, NeuralPack.WHISPER))
    }
    @Test fun completeSupertonic() {
        val names = VoiceModelStore.supertonicFiles
        assertEquals(names.toSet(), extract(names.map { "supertonic/$it" }, NeuralPack.SUPERTONIC))
    }
    @Test fun incompleteOrUnsafeRejected() {
        val names = listOf("tiny-encoder.int8.onnx", "tiny-decoder.int8.onnx", "tiny-tokens.txt")
        assertTrue(runCatching { extract(names.dropLast(1), NeuralPack.WHISPER) }.isFailure)
        assertTrue(runCatching { extract(names + "../bad.onnx", NeuralPack.WHISPER) }.isFailure)
        assertTrue(runCatching { extract(names + names.first(), NeuralPack.WHISPER) }.isFailure)
        assertTrue(runCatching { extract(names, NeuralPack.PIPER) }.isFailure)
    }
}
