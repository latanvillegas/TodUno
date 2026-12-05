package com.toduno.voiceengine

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** No network or arbitrary executable imports. All model operations are explicit and visible. */
class EngineActivity : ComponentActivity() {
    private lateinit var layout: LinearLayout
    private lateinit var status: TextView
    private lateinit var summary: TextView
    private var kind: NeuralPack? = null
    private var job: Job? = null
    private var recording = false
    private var recognized = false
    private val prefs by lazy { getSharedPreferences("engine", MODE_PRIVATE) }
    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val requested = kind
        if (uri == null || requested == null) {
            status.text = "Importación cancelada."
        } else if (job?.isActive != true) {
            status.text = "Validando e importando modelo…"
            job = lifecycleScope.launch {
                try {
                    val hash = withContext(Dispatchers.IO) {
                        VoiceModelStore.access.withLock { VoiceModelStore.importArchive(applicationContext, uri, requested) }
                    }
                    if (requested != NeuralPack.WHISPER) prefs.edit().putString("tts_pack", requested.name).apply()
                    status.text = "Modelo cargado: " + hash.take(12)
                    updateSummary()
                    if (intent.action == ACTION_IMPORT) {
                        setResult(Activity.RESULT_OK, Intent().putExtra("model_kind", requested.name))
                        finish()
                    }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (e: Exception) { status.text = e.message?.take(200) ?: "No se pudo importar." }
            }
        }
    }
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) status.text = "Permiso concedido. Pulsa Escuchar para iniciar."
        else status.text = "Permiso de micrófono denegado."
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        recognized = intent.action == RecognizerIntent.ACTION_RECOGNIZE_SPEECH
        kind = savedInstanceState?.getString("kind")?.let { value -> NeuralPack.entries.firstOrNull { it.name == value } }
        val pad = (20 * resources.displayMetrics.density).toInt()
        layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        setContentView(ScrollView(this).apply {
            addView(layout)
            androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
                val bars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                layout.setPadding(pad + bars.left, pad + bars.top, pad + bars.right, pad + bars.bottom)
                insets
            }
        })
        text("TodUno Voice Engine", 24f)
        status = text(if (recognized) "Pulsa Escuchar para iniciar el reconocimiento offline." else "Selecciona archivos oficiales TAR.BZ2 o ZIP compatibles.", 16f)
        summary = text("", 16f)
        updateSummary()
        if (recognized) {
            button("Escuchar") { listen() }
            button("Cancelar") { job?.cancel(); setResult(Activity.RESULT_CANCELED); finish() }
        } else {
            button("Descargar Whisper Tiny (116 MB)") { openDownload("https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-whisper-tiny.tar.bz2") }
            button("Descargar Whisper Base (208 MB)") { openDownload("https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-whisper-base.tar.bz2") }
            button("Descargar Supertonic 3 (129 MB)") { openDownload("https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/sherpa-onnx-supertonic-3-tts-int8-2026-05-11.tar.bz2") }
            text("Después de descargar, selecciona el archivo TAR.BZ2 sin descomprimir. Piper requiere ZIP con léxico compatible.", 14f)
            text("Whisper: encoder y decoder ONNX multilingües, tokens. Supertonic 3: cuatro ONNX INT8, tts.json, unicode_indexer.bin y voice.bin. Piper: ONNX, tokens.txt y lexicon.txt. Solo fuentes confiables.", 14f)
            NeuralPack.entries.forEach { pack ->
                button("Cargar / reemplazar " + pack.name) { choose(pack) }
                button("Eliminar " + pack.name) {
                    android.app.AlertDialog.Builder(this).setMessage("¿Eliminar el modelo " + pack.name + "?")
                        .setNegativeButton("Cancelar", null).setPositiveButton("Eliminar") { _, _ -> remove(pack) }.show()
                }
            }
            button("Usar Supertonic 3 para hablar") { selectTts(NeuralPack.SUPERTONIC) }
            button("Usar Piper para hablar") { selectTts(NeuralPack.PIPER) }
            button("Exportar licencias") { notices.launch("TodUno-Voice-licencias.txt") }
            button("Volver a TodUno") { finish() }
            if (savedInstanceState == null && intent.action == ACTION_IMPORT) {
                val requested = NeuralPack.entries.firstOrNull { it.name == intent.getStringExtra("model_kind") }
                if (requested != null) {
                    // Explicit user click in TodUno opened this activity for model import.
                    layout.post { if (!isFinishing) choose(requested) }
                } else status.text = "Tipo de modelo no compatible."
            }
        }
    }
    private val notices = registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    assets.open("licenses/voice-native-notices.txt").use { input ->
                        contentResolver.openOutputStream(uri, "w")!!.use { input.copyTo(it) }
                    }
                }
                status.text = "Avisos exportados."
            } catch (e: Exception) { status.text = "No se pudieron exportar los avisos." }
        }
    }
    private fun text(value: String, size: Float): TextView = TextView(this).apply {
        text = value; textSize = size; setPadding(0, 8, 0, 12); this@EngineActivity.layout.addView(this)
    }
    private fun button(label: String, click: () -> Unit) {
        layout.addView(Button(this).apply { text = label; setOnClickListener { click() } })
    }
    private fun updateSummary() {
        summary.text = NeuralPack.entries.joinToString("\n") {
            it.name + ": " + if (VoiceModelStore.selected(this, it) != null) "Instalado" else "Sin modelo"
        } + "\nVoz seleccionada: " + prefs.getString("tts_pack", "SUPERTONIC")
    }
    private fun openDownload(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))) }
        catch (_: Exception) { status.text = "No hay un navegador disponible." }
    }
    private fun choose(pack: NeuralPack) {
        if (job?.isActive == true) return
        kind = pack
        picker.launch(arrayOf("application/zip", "application/x-bzip2", "application/x-bzip", "application/x-compressed-tar", "application/octet-stream", "application/x-tar", "*/*"))
    }
    private fun remove(pack: NeuralPack) {
        if (job?.isActive == true) return
        job = lifecycleScope.launch {
            withContext(Dispatchers.IO) { VoiceModelStore.access.withLock { VoiceModelStore.remove(applicationContext, pack) } }
            updateSummary()
            status.text = "Modelo eliminado."
        }
    }
    private fun selectTts(pack: NeuralPack) {
        if (VoiceModelStore.selected(this, pack) == null) { status.text = "Carga primero ese modelo."; return }
        prefs.edit().putString("tts_pack", pack.name).apply()
        updateSummary()
    }
    private fun listen() {
        if (job?.isActive == true) return
        if (VoiceModelStore.selected(this, NeuralPack.WHISPER) == null) {
            status.text = "Falta el modelo Whisper. Cárgalo desde Ajustes de voz de TodUno."
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.RECORD_AUDIO); return
        }
        recording = true
        status.text = "Escuchando… habla durante un máximo de 15 segundos."
        job = lifecycleScope.launch {
            try {
                val result = NeuralVoiceEngine.listen(applicationContext) {
                    withContext(Dispatchers.Main) { status.text = "Interpretando con Whisper…" }
                }
                if (result.isBlank()) { status.text = "No se reconoció voz. Reintenta."; return@launch }
                setResult(Activity.RESULT_OK, Intent().putStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS, arrayListOf(result)))
                finish()
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (e: Exception) { status.text = e.message?.take(200) ?: "Error de reconocimiento." }
            catch (_: LinkageError) { status.text = "Motor nativo incompatible con este dispositivo." }
            finally { recording = false }
        }
    }
    override fun onStop() {
        super.onStop()
        if (recording) job?.cancel()
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("kind", kind?.name)
        super.onSaveInstanceState(outState)
    }
    companion object { const val ACTION_IMPORT = "com.toduno.voiceengine.IMPORT_MODEL" }
}
