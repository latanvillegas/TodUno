package com.example.voice

import android.content.Context
import android.net.Uri
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.AudioAttributes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal object VoiceAudioStore {
    private const val MAX_BYTES = 10L * 1024 * 1024
    private fun directory(context: Context) = File(context.noBackupFilesDir, "voice_audio").apply { mkdirs() }
    fun selected(context: Context): File? = File(directory(context), "alert.audio").takeIf { it.isFile }

    suspend fun importAudio(context: Context, uri: Uri) {
        val temp = File.createTempFile("import-", ".audio", directory(context))
        try {
            val source = context.contentResolver.openInputStream(uri) ?: error("Archivo inaccesible")
            source.use { input ->
                temp.outputStream().use { output ->
                    var bytes = 0L
                    val buffer = ByteArray(65536)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buffer)
                        if (n < 0) break
                        bytes += n
                        require(bytes <= MAX_BYTES) { "Máximo 10 MiB" }
                        output.write(buffer, 0, n)
                    }
                    require(bytes > 0)
                }
            }
            val metadata = MediaMetadataRetriever()
            try {
                metadata.setDataSource(temp.absolutePath)
                val duration = metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0
                require(duration in 1..30_000 &&
                    metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes" &&
                    metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) != "yes") {
                    "Selecciona audio válido de hasta 30 segundos"
                }
            } finally { metadata.release() }
            currentCoroutineContext().ensureActive()
            // Atomic rename inside the same private directory.
            check(temp.renameTo(File(directory(context), "alert.audio"))) { "No se pudo guardar el audio" }
        } finally { temp.delete() }
    }

    fun remove(context: Context) { selected(context)?.delete() }

    /** Optional timer alert. MediaPlayer ownership and callbacks are confined to the main looper. */
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var isPreview = false
    private var timeout: Runnable? = null

    private fun release() {
        timeout?.let(main::removeCallbacks)
        timeout = null
        val old = player
        player = null
        isPreview = false
        runCatching { old?.release() }
    }

    fun stopPreview() {
        main.post { if (isPreview) release() }
    }

    fun play(context: Context, preview: Boolean = false, onFailure: () -> Unit = {}): Boolean {
        val file = selected(context) ?: return false
        main.post {
            // A test sound must never interrupt a real timer alarm.
            if (preview && player != null && !isPreview) return@post
            release()
            try {
                val next = MediaPlayer()
                player = next
                isPreview = preview
                fun fail() {
                    if (player === next) {
                        release()
                        onFailure()
                    }
                }
                next.setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(if (preview) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                next.setDataSource(file.absolutePath)
                next.setOnCompletionListener { if (player === next) release() }
                next.setOnErrorListener { _, _, _ -> fail(); true }
                next.setOnPreparedListener { if (player === next) runCatching { it.start() }.onFailure { fail() } }
                next.prepareAsync()
                val safety = Runnable { if (player === next) release() }
                timeout = safety
                main.postDelayed(safety, 32_000)
            } catch (_: Exception) {
                release()
                onFailure()
            }
        }
        return true
    }
}

@Composable
internal fun VoiceModelPanel(
    neuralAsr: Boolean, neuralTts: Boolean, ttsPack: NeuralPack,
    onAsr: (Boolean) -> Unit, onTts: (Boolean) -> Unit, onTtsPack: (NeuralPack) -> Unit,
    busy: Boolean, onStop: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    DisposableEffect(Unit) { onDispose { VoiceAudioStore.stopPreview() } }
    var version by remember { mutableStateOf(0) }
    var importing by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val packs = remember(version) { NeuralPack.entries.associateWith { VoiceModelStore.selected(context, it) } }
    val audio = remember(version) { VoiceAudioStore.selected(context) }
    fun operation(block: suspend () -> Unit) {
        if (importing || busy) return
        importing = true
        onStop()
        VoiceAudioStore.stopPreview()
        scope.launch {
            try {
                withContext(Dispatchers.IO) { VoiceModelStore.access.withLock { block() } }
                version++
                message = "Archivo actualizado."
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) { message = failure.message?.take(180) ?: "No se pudo importar." }
            finally { importing = false }
        }
    }
    val whisperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { operation { VoiceModelStore.importZip(context, it, NeuralPack.WHISPER) } }
    }
    val piperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { operation { VoiceModelStore.importZip(context, it, NeuralPack.PIPER) } }
    }
    val supertonicPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { operation { VoiceModelStore.importZip(context, it, NeuralPack.SUPERTONIC) } }
    }
    val noticesPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    context.assets.open("licenses/voice-native-notices.txt").use { input ->
                        val output = context.contentResolver.openOutputStream(uri, "w") ?: error("Destino no disponible")
                        output.use { input.copyTo(it) }
                    }
                }
                message = "Avisos de terceros exportados."
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { message = "No se pudieron exportar los avisos de terceros." }
        }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { operation { VoiceAudioStore.importAudio(context, it) } }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Motores neuronales offline", style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = { noticesPicker.launch("TodUno-licencias-voz.txt") },
            modifier = Modifier.testTag("voice_export_notices")) { Text("Exportar licencias y avisos de voz") }
        Text("Importa únicamente modelos de fuentes confiables. Whisper necesita un encoder, un decoder y tokens; Piper requiere ONNX, tokens y léxico compatible; Supertonic 3 necesita cuatro ONNX, tts.json, unicode_indexer.bin y voice.bin. Empaqueta los archivos en ZIP, sin scripts ni APK.")
        FilterChip(selected = neuralAsr, enabled = !busy && !importing && packs[NeuralPack.WHISPER] != null,
            onClick = { onAsr(!neuralAsr) }, label = { Text("Whisper ONNX") }, modifier = Modifier.testTag("voice_neural_asr"))
        FilterChip(selected = neuralTts, enabled = !busy && !importing && packs[ttsPack] != null,
            onClick = { onTts(!neuralTts) }, label = { Text("Síntesis neuronal") }, modifier = Modifier.testTag("voice_neural_tts"))
        for (kind in listOf(NeuralPack.SUPERTONIC, NeuralPack.PIPER)) {
            FilterChip(selected = ttsPack == kind, enabled = !busy && !importing && packs[kind] != null,
                onClick = { onTtsPack(kind) }, label = { Text(if (kind == NeuralPack.SUPERTONIC) "Supertonic 3" else "Piper con léxico") })
        }
        for (kind in NeuralPack.entries) {
            val pack = packs[kind]
            Text(if (pack == null) "${kind.name}: sin modelo" else "${kind.name}: modelo instalado · " +
                File(pack, "sha256.txt").readText().take(12), style = MaterialTheme.typography.bodySmall)
            Button(enabled = !busy && !importing, onClick = {
                val types = arrayOf("application/zip", "application/octet-stream")
                when (kind) {
                    NeuralPack.WHISPER -> whisperPicker.launch(types)
                    NeuralPack.PIPER -> piperPicker.launch(types)
                    NeuralPack.SUPERTONIC -> supertonicPicker.launch(types)
                }
            }, modifier = Modifier.testTag("voice_import_${kind.folder}")) { Text("Importar / reemplazar ${kind.name}") }
            if (pack != null) TextButton(enabled = !busy && !importing, onClick = {
                if (kind == NeuralPack.WHISPER) onAsr(false) else if (kind == ttsPack) onTts(false)
                operation { VoiceModelStore.remove(context, kind) }
            }) { Text("Eliminar ${kind.name}") }
        }
        Text("Sonido personalizado del temporizador", style = MaterialTheme.typography.titleSmall)
        Button(enabled = !busy && !importing, onClick = { audioPicker.launch(arrayOf("audio/*")) },
            modifier = Modifier.testTag("voice_import_audio")) { Text("Importar audio (máx. 30 s)") }
        if (audio != null) {
            Text("Audio importado", style = MaterialTheme.typography.bodySmall)
            TextButton(enabled = !busy && !importing, onClick = { onStop(); VoiceAudioStore.play(context, preview = true) { message = "No se pudo reproducir el audio." } }) { Text("Probar sonido") }
            TextButton(enabled = !busy && !importing, onClick = { operation { VoiceAudioStore.remove(context) } }) { Text("Restaurar sonido original") }
        }
        Text("Los sonidos de las alarmas recurrentes se gestionan en los canales de notificación de Android.")
        TextButton(onClick = {
            runCatching {
                val intent = if (android.os.Build.VERSION.SDK_INT >= 26)
                    android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                else android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:" + context.packageName))
                context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure { message = "Abre los ajustes de notificaciones de Android." }
        }) { Text("Configurar sonido de alarmas en Android") }
        if (importing) Text("Importando archivo…") else if (message.isNotBlank()) Text(message)
    }
}
