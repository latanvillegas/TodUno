package com.example.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.speech.tts.Voice
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.SeleniaUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import com.example.ui.SeleniaViewModel
import com.example.ui.components.rememberFestivityOptions
import com.example.ui.components.LocalObserverCoordinates
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun VoiceAssistantEntry(onClick: () -> Unit) {
    val color = MaterialTheme.colorScheme.primary
    IconButton(onClick = onClick, modifier = Modifier.testTag("open_voice_assistant")
        .semantics { contentDescription = "Asistente de voz" }) {
        Canvas(Modifier.size(24.dp)) {
            val w = size.width
            val h = size.height
            drawRoundRect(color, Offset(w*.36f,h*.08f), Size(w*.28f,h*.48f), CornerRadius(w*.14f))
            drawArc(color, 0f, 180f, false, Offset(w*.20f,h*.30f),
                Size(w*.60f,h*.46f), style = Stroke(w*.07f, cap = StrokeCap.Round))
            drawLine(color, Offset(w*.5f,h*.76f), Offset(w*.5f,h*.9f), w*.07f, StrokeCap.Round)
            drawLine(color, Offset(w*.34f,h*.91f), Offset(w*.66f,h*.91f), w*.07f, StrokeCap.Round)
        }
    }
}

@Composable
internal fun VoiceAssistantDialog(state: SeleniaUiState, viewModel: SeleniaViewModel,
    startInSettings: Boolean = false, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("toduno_voice", Context.MODE_PRIVATE) }
    val latestState by rememberUpdatedState(state)
    val (festivities, _) = rememberFestivityOptions()
    val observer = LocalObserverCoordinates.current
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current
    var query by remember { mutableStateOf("") }
    var response by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Procesamiento local. El micrófono solo escucha al pulsarlo.") }
    var spoken by remember { mutableStateOf(prefs.getBoolean("spoken", true)) }
    var voiceName by remember { mutableStateOf(prefs.getString("voice", "").orEmpty()) }
    var speed by remember { mutableStateOf(prefs.getFloat("speed", 1f).coerceIn(.5f, 2f)) }
    var pitch by remember { mutableStateOf(prefs.getFloat("pitch", 1f).coerceIn(.7f, 1.3f)) }
    var voices by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var listening by remember { mutableStateOf(false) }
    var session by remember { mutableStateOf<LocalVoiceSession?>(null) }
    var work by remember { mutableStateOf<Job?>(null) }
    var showPreferences by remember { mutableStateOf(startInSettings) }
    var neuralAsr by remember { mutableStateOf(prefs.getBoolean("neural_asr", false)) }
    var neuralTts by remember { mutableStateOf(prefs.getBoolean("neural_tts", false)) }
    var ttsPack by remember { mutableStateOf(if (prefs.getString("neural_tts_pack", null) == "PIPER") NeuralPack.PIPER else NeuralPack.SUPERTONIC) }
    var speaker by remember { mutableStateOf(prefs.getInt("neural_speaker", 0).coerceIn(0, 9)) }
    var neuralWork by remember { mutableStateOf<Job?>(null) }
    var neuralBusy by remember { mutableStateOf(false) }
    var audioEpoch by remember { mutableStateOf(0L) }
    var pending by remember { mutableStateOf<VoiceAction?>(null) }
    var announcementInterval by remember { mutableStateOf(prefs.getInt("announcement_interval", 0)) }
    var active by remember { mutableStateOf(true) }

    fun stopAudio() {
        audioEpoch++
        neuralWork?.cancel()
        neuralWork = null
        neuralBusy = false
        listening = false
        session?.stop()
    }
    fun speak(text: String) {
        if (!active) return
        stopAudio()
        if (!neuralTts) {
            session?.speak(text, voiceName, speed, pitch)
            return
        }
        val epoch = audioEpoch
        neuralBusy = true
        status = "Generando voz neuronal…"
        neuralWork = scope.launch {
            try {
                NeuralVoiceEngine.speak(context.applicationContext, text, speed, ttsPack, speaker)
                if (audioEpoch == epoch) status = "Respuesta reproducida."
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) { if (audioEpoch == epoch) status = failure.message?.take(180) ?: "No se pudo generar la voz neuronal." }
            catch (_: LinkageError) { if (audioEpoch == epoch) status = "Motor neuronal no disponible en este dispositivo." }
            finally { if (audioEpoch == epoch) neuralBusy = false }
        }
    }
    fun submit(text: String) {
        if (!active || text.isBlank()) return
        work?.cancel()
        stopAudio()
        pending = null
        query = text.take(256)
        val question = query
        val snapshot = latestState
        val localFestivities = festivities
        val lat = observer?.latitude?.value?.replace(',', '.')?.toDoubleOrNull()
        val lon = observer?.longitude?.value?.replace(',', '.')?.toDoubleOrNull()
        val action = VoiceAction.parse(question)
        if (action != null) {
            pending = action
            response = action.confirmation()
            status = "Confirma la acción antes de ejecutarla."
            return
        }
        status = "Consultando los datos de TodUno…"
        work = scope.launch {
            val result = withContext(Dispatchers.Default) {
                runCatching { VoiceQueryRouter.answer(question, snapshot, festivities = localFestivities, latitude = lat, longitude = lon) }
                    .getOrElse { "No se pudo completar la consulta." }
            }
            response = result
            status = "Consulta completada."
            if (spoken) speak(result)
        }
    }
    fun startListening() {
        if (!active) return
        work?.cancel()
        pending = null
        stopAudio()
        if (!neuralAsr) { session?.listen(); return }
        val epoch = audioEpoch
        listening = true
        neuralBusy = true
        status = "Escuchando mediante Whisper…"
        neuralWork = scope.launch {
            var transcript: String? = null
            try {
                transcript = NeuralVoiceEngine.listen(context.applicationContext) {
                    withContext(Dispatchers.Main) { if (audioEpoch == epoch) { listening = false; status = "Interpretando localmente…" } }
                }
                if (audioEpoch == epoch && transcript.isNullOrBlank()) status = "No se reconoció ninguna pregunta."
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) { if (audioEpoch == epoch) status = failure.message?.take(180) ?: "No se pudo reconocer la voz." }
            catch (_: LinkageError) { if (audioEpoch == epoch) status = "Motor neuronal no disponible en este dispositivo." }
            finally { if (audioEpoch == epoch) { listening = false; neuralBusy = false } }
            if (audioEpoch == epoch && !transcript.isNullOrBlank() && active) {
                neuralWork = null
                submit(transcript)
            }
        }
    }
    val submitLatest by rememberUpdatedState<(String) -> Unit>({ submit(it) })
    DisposableEffect(context, lifecycle) {
        val controller = LocalVoiceSession(context, { voices = it }, { listening = it },
            { submitLatest(it) }, { status = it })
        session = controller
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                active = false
                work?.cancel()
                stopAudio()
                pending = null
            } else if (event == Lifecycle.Event.ON_RESUME) active = true
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose {
            active = false
            work?.cancel()
            neuralWork?.cancel()
            lifecycle.lifecycle.removeObserver(observer)
            controller.close()
            session = null
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && active) startListening()
        else status = if (granted) "Pulsa el micrófono de nuevo." else "Permiso de micrófono denegado. Puedes escribir."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Asistente de voz TodUno") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(status, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("voice_status"))
                OutlinedTextField(value = query, onValueChange = {
                    query = it.take(256)
                    if (pending != null) { pending = null; response = ""; status = "Consulta modificada. Vuelve a consultar." }
                },
                    label = { Text("Pregunta") }, modifier = Modifier.fillMaxWidth().testTag("voice_query"),
                    minLines = 1, maxLines = 3)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = {
                        if (listening || neuralBusy) stopAudio()
                        else if (!neuralAsr && android.os.Build.VERSION.SDK_INT < 31) startListening()
                        else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
                            startListening()
                        else permission.launch(Manifest.permission.RECORD_AUDIO)
                    }, modifier = Modifier.testTag("voice_microphone")) { Text(if (listening || neuralBusy) "Cancelar" else "Escuchar") }
                    Button(onClick = { submit(query) }, enabled = query.isNotBlank(),
                        modifier = Modifier.testTag("voice_submit")) { Text("Consultar") }
                }
                if (response.isNotBlank()) {
                    Text(response, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("voice_response"))
                    TextButton(onClick = { speak(response) }) { Text("Leer respuesta") }
                }
                pending?.let { action ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            if (pending != action || !active) return@Button
                            pending = null
                            work?.cancel()
                            stopAudio()
                            work = scope.launch {
                                val result = try { action.execute(context.applicationContext, viewModel) }
                                    catch (cancelled: CancellationException) { throw cancelled }
                                    catch (_: Exception) { "No se pudo completar la acción." }
                                response = result
                                status = "Acción procesada."
                                if (spoken) speak(result)
                            }
                        }, modifier = Modifier.testTag("voice_confirm_action")) { Text("Confirmar") }
                        TextButton(onClick = { pending = null; status = "Acción cancelada." }) { Text("Cancelar") }
                    }
                }
                Text("Consultas rápidas", style = MaterialTheme.typography.titleSmall)
                for (sample in listOf("¿Qué hora es?", "¿Qué fecha es hoy?", "¿En qué fase está la Luna?", "¿Cuándo será luna llena?", "Calcula 12 por 5", "Convierte cinco kilómetros a metros", "Inicia un temporizador de cinco minutos")) {
                    TextButton(onClick = { submit(sample) }) { Text(sample) }
                }
                FilterChip(selected = showPreferences, onClick = { showPreferences = !showPreferences },
                    label = { Text("Ajustes de voz") }, modifier = Modifier.testTag("voice_preferences"))
                if (showPreferences) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Respuestas habladas", Modifier.weight(1f))
                        Switch(checked = spoken, onCheckedChange = {
                            spoken = it
                            prefs.edit().putBoolean("spoken", it).apply()
                            if (!it) stopAudio()
                        }, modifier = Modifier.testTag("voice_spoken"))
                    }
                    Text("Velocidad: " + String.format(java.util.Locale.US, "%.1f", speed))
                    Slider(value = speed, onValueChange = { speed = it }, valueRange = .5f..2f,
                        onValueChangeFinished = { prefs.edit().putFloat("speed", speed).apply() })
                    Text("Tono (solo voz de Android): " + String.format(java.util.Locale.US, "%.1f", pitch))
                    Slider(value = pitch, onValueChange = { pitch = it }, valueRange = .7f..1.3f, enabled = !neuralTts,
                        onValueChangeFinished = { prefs.edit().putFloat("pitch", pitch).apply() })
                    Text("Voces españolas locales instaladas", style = MaterialTheme.typography.titleSmall)
                    if (voices.isEmpty()) Text("No se ha encontrado una voz local. Consulta los ajustes de síntesis de Android.")
                    FilterChip(selected = voiceName.isEmpty(), onClick = {
                        voiceName = ""; prefs.edit().remove("voice").apply()
                    }, label = { Text("Automática") })
                    voices.forEach { voice ->
                        FilterChip(selected = voiceName == voice.name, onClick = {
                            voiceName = voice.name; prefs.edit().putString("voice", voice.name).apply()
                        }, label = { Text("${voice.locale.toLanguageTag()} · ${voice.name}") })
                    }
                    TextButton(onClick = { speak("Hola. Soy el asistente de voz de TodUno.") }) { Text("Probar voz") }
                    TextButton(onClick = { stopAudio() }) { Text("Detener audio") }
                    VoiceModelPanel(neuralAsr, neuralTts, ttsPack,
                        onAsr = { neuralAsr = it; prefs.edit().putBoolean("neural_asr", it).apply() },
                        onTts = { neuralTts = it; prefs.edit().putBoolean("neural_tts", it).apply() },
                        onTtsPack = { ttsPack = it; prefs.edit().putString("neural_tts_pack", it.name).apply() },
                        busy = neuralBusy || listening, onStop = { stopAudio() })
                    if (neuralTts && ttsPack == NeuralPack.SUPERTONIC) {
                        Text("Voz neuronal ${speaker + 1}")
                        Slider(value = speaker.toFloat(), onValueChange = { speaker = it.toInt() },
                            valueRange = 0f..9f, steps = 8,
                            onValueChangeFinished = { prefs.edit().putInt("neural_speaker", speaker).apply() })
                    }
                    Text("Anunciar la hora con TodUno abierto", style = MaterialTheme.typography.titleSmall)
                    for ((minutes, title) in listOf(0 to "Desactivado", 30 to "Cada media hora", 60 to "Cada hora")) {
                        FilterChip(selected = announcementInterval == minutes, onClick = {
                            announcementInterval = minutes
                            prefs.edit().putInt("announcement_interval", minutes).apply()
                        }, label = { Text(title) })
                    }
                    Text("Los anuncios se suspenden al salir de la aplicación o al abrir el asistente.",
                        style = MaterialTheme.typography.bodySmall)
                }
                Text("No se guardan preguntas ni grabaciones. Los modelos neuronales importados funcionan sin conexión; no se usa un servicio remoto como alternativa.",
                    style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Listo") } }
    )
}
