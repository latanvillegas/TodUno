package com.toduno.voiceengine

import android.content.Context
import android.net.Uri
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipInputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex

internal enum class NeuralPack(val folder: String, val maxBytes: Long) {
    WHISPER("whisper", 512L * 1024 * 1024),
    PIPER("piper", 256L * 1024 * 1024),
    SUPERTONIC("supertonic", 256L * 1024 * 1024)
}

/** Private data only. Never extract APKs, native libraries, scripts or executable code. */
internal object VoiceModelStore {
    val access = Mutex()
    private fun root(context: Context) = File(context.noBackupFilesDir, "voice_models")
    fun selected(context: Context, kind: NeuralPack): File? {
        val base = File(root(context), kind.folder)
        val id = runCatching { android.util.AtomicFile(File(base, "selected")).readFully().toString(Charsets.UTF_8).trim() }.getOrNull()
            ?.takeIf { it.matches(Regex("[a-f0-9-]{36}")) } ?: return null
        return File(base, id).takeIf { it.isDirectory && File(it, "sha256.txt").isFile }
    }

    internal fun safeEntry(name: String): Boolean {
        if (name.isBlank() || name.length > 240 || name.startsWith("/") || '\\' in name ||
            name.any { it.code < 32 } || ':' in name) return false
        val parts = name.trimEnd('/').split('/')
        return parts.all { it.isNotBlank() && it != "." && it != ".." }
    }

    val supertonicFiles = listOf("duration_predictor.int8.onnx", "text_encoder.int8.onnx",
        "vector_estimator.int8.onnx", "vocoder.int8.onnx", "tts.json", "unicode_indexer.bin", "voice.bin")

    internal fun modelRoot(directory: File, kind: NeuralPack): File {
        fun valid(dir: File): Boolean = when (kind) {
            NeuralPack.WHISPER -> dir.listFiles().orEmpty().count { it.isFile && it.name.endsWith(".onnx") && it.name.contains("encoder") && !it.name.contains(".en-") } == 1 &&
                dir.listFiles().orEmpty().count { it.isFile && it.name.endsWith(".onnx") && it.name.contains("decoder") } == 1 &&
                dir.listFiles().orEmpty().count { it.isFile && it.name.endsWith("tokens.txt") } == 1
            NeuralPack.PIPER -> dir.listFiles().orEmpty().count { it.isFile && it.extension == "onnx" } == 1 &&
                File(dir, "tokens.txt").isFile && File(dir, "lexicon.txt").isFile
            NeuralPack.SUPERTONIC -> supertonicFiles.all { File(dir, it).let { f -> f.isFile && f.length() > 0 } }
        }
        return (listOf(directory) + directory.listFiles().orEmpty().filter { it.isDirectory })
            .singleOrNull(::valid) ?: throw IllegalArgumentException("Paquete incompatible. Revisa los archivos requeridos para Whisper, Piper con léxico o Supertonic.")
    }

    internal fun file(dir: File, predicate: (File) -> Boolean): File =
        dir.listFiles().orEmpty().single { it.isFile && predicate(it) }

    private fun allowed(name: String, kind: NeuralPack): Boolean {
        val file = name.substringAfterLast('/')
        if (kind == NeuralPack.SUPERTONIC && file in listOf("voice.bin", "unicode_indexer.bin")) return true
        return file.endsWith(".onnx") || file.endsWith(".txt") || file.endsWith(".json") ||
            file in setOf("LICENSE", "README", "README.md", "MODEL_CARD", "MODEL_CARD.md")
    }

    suspend fun importArchive(context: Context, uri: Uri, kind: NeuralPack): String {
        val base = File(root(context), kind.folder).apply { mkdirs() }
        val id = UUID.randomUUID().toString()
        val staging = File(base, id).apply { check(mkdir()) }
        val digest = MessageDigest.getInstance("SHA-256")
        var total = 0L
        var count = 0
        val paths = HashSet<String>()
        try {
            val input = context.contentResolver.openInputStream(uri) ?: error("No se puede abrir el archivo")
            input.buffered().use { source ->
                if (OfficialModelArchive.isBzip2(source)) {
                    OfficialModelArchive.extract(source, staging, kind, digest)
                } else ZipInputStream(source).use { zip ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val entry = zip.nextEntry ?: break
                        val name = entry.name.trimEnd('/')
                        require(++count <= 4096 && safeEntry(entry.name) && paths.add(name)) { "ZIP no válido" }
                        val output = File(staging, name)
                        require(output.canonicalPath.startsWith(staging.canonicalPath + File.separator))
                        if (entry.isDirectory) {
                            check(output.mkdirs() || output.isDirectory)
                        } else {
                            require(allowed(name, kind)) { "Archivo no permitido: $name" }
                            check(output.parentFile?.let { it.mkdirs() || it.isDirectory } == true)
                            require(!output.exists())
                            digest.update(name.toByteArray(Charsets.UTF_8))
                            output.outputStream().buffered().use { out ->
                                val buffer = ByteArray(64 * 1024)
                                while (true) {
                                    currentCoroutineContext().ensureActive()
                                    val n = zip.read(buffer)
                                    if (n < 0) break
                                    total += n
                                    require(total <= kind.maxBytes) { "Modelo demasiado grande" }
                                    digest.update(buffer, 0, n)
                                    out.write(buffer, 0, n)
                                }
                            }
                            require(output.length() > 0L) { "Archivo vacío" }
                        }
                        zip.closeEntry()
                    }
                }
            }
            val model = modelRoot(staging, kind)
            require(model.listFiles().orEmpty().filter { it.extension == "onnx" }.all { it.length() >= 16 }) { "Modelo ONNX vacío o truncado" }
            val hash = digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
            File(staging, "sha256.txt").writeText(hash)
            currentCoroutineContext().ensureActive()
            val pointer = android.util.AtomicFile(File(base, "selected"))
            val stream = pointer.startWrite()
            try { stream.write(id.toByteArray(Charsets.UTF_8)); pointer.finishWrite(stream) }
            catch (e: Exception) { pointer.failWrite(stream); throw e }
            // Caller holds access mutex; no inference can retain a replaced pack.
            base.listFiles().orEmpty().filter { it.isDirectory && it != staging }.forEach { it.deleteRecursively() }
            return hash
        } catch (e: Throwable) {
            staging.deleteRecursively()
            throw e
        }
    }

    fun remove(context: Context, kind: NeuralPack) {
        File(root(context), kind.folder).deleteRecursively()
    }
}
