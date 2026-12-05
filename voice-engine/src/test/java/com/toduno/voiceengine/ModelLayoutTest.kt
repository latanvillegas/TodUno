package com.toduno.voiceengine

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ModelLayoutTest {
    @Test fun preventsUnsafePaths() {
        for (name in listOf("../model.onnx", "/model.onnx", "a/../../model.onnx", "a//b", "a\\b", "C:/b"))
            assertFalse(name, VoiceModelStore.safeEntry(name))
        assertTrue(VoiceModelStore.safeEntry("tiny/encoder.int8.onnx"))
    }
    @Test fun modelLayoutRequiresCompleteFiles() {
        val dir = kotlin.io.path.createTempDirectory("voice-engine").toFile()
        try {
            assertTrue(runCatching { VoiceModelStore.modelRoot(dir, NeuralPack.SUPERTONIC) }.isFailure)
            VoiceModelStore.supertonicFiles.forEach { File(dir, it).writeText("test") }
            assertEquals(dir, VoiceModelStore.modelRoot(dir, NeuralPack.SUPERTONIC))
            assertTrue(runCatching { VoiceModelStore.modelRoot(dir, NeuralPack.WHISPER) }.isFailure)
        } finally { dir.deleteRecursively() }
    }
}
