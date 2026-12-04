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
internal fun VoiceAssistantDialog(state: SeleniaUiState, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("toduno_voice", Context.MODE_PRIVATE) }
    val latestState by rememberUpdatedState(state)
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
    var showPreferences by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(true) }

    fun submit(text: String) {
        if (!active || text.isBlank()) return
        work?.cancel()
        session?.stop()
        query = text.take(256)
        val question = query
        val snapshot = latestState
        status = "Consultando los datos de TodUno…"
        work = scope.launch {
            val result = withContext(Dispatchers.Default) {
                runCatching { VoiceQueryRouter.answer(question, snapshot) }
                    .getOrElse { "No se pudo completar la consulta." }
            }
            response = result
            status = "Consulta completada."
            if (spoken) session?.speak(result, voiceName, speed, pitch)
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
                controller.stop()
            } else if (event == Lifecycle.Event.ON_RESUME) active = true
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose {
            active = false
            work?.cancel()
            lifecycle.lifecycle.removeObserver(observer)
            controller.close()
            session = null
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && active) session?.listen()
        else status = if (granted) "Pulsa el micrófono de nuevo." else "Permiso de micrófono denegado. Puedes escribir."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Asistente de voz TodUno") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(status, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("voice_status"))
                OutlinedTextField(value = query, onValueChange = { query = it.take(256) },
                    label = { Text("Pregunta") }, modifier = Modifier.fillMaxWidth().testTag("voice_query"),
                    minLines = 1, maxLines = 3)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = {
                        if (listening) session?.cancelListening()
                        else if (android.os.Build.VERSION.SDK_INT < 31) session?.listen()
                        else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
                            session?.listen()
                        else permission.launch(Manifest.permission.RECORD_AUDIO)
                    }, modifier = Modifier.testTag("voice_microphone")) { Text(if (listening) "Cancelar escucha" else "Escuchar") }
                    Button(onClick = { submit(query) }, enabled = query.isNotBlank(),
                        modifier = Modifier.testTag("voice_submit")) { Text("Consultar") }
                }
                if (response.isNotBlank()) {
                    Text(response, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("voice_response"))
                    TextButton(onClick = { session?.speak(response, voiceName, speed, pitch) }) { Text("Leer respuesta") }
                }
                Text("Consultas rápidas", style = MaterialTheme.typography.titleSmall)
                for (sample in listOf("¿Qué hora es?", "¿Qué fecha es hoy?", "¿En qué fase está la Luna?", "¿Cuándo será luna llena?", "Calcula 12 por 5")) {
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
                            if (!it) session?.stop()
                        }, modifier = Modifier.testTag("voice_spoken"))
                    }
                    Text("Velocidad: " + String.format(java.util.Locale.US, "%.1f", speed))
                    Slider(value = speed, onValueChange = { speed = it }, valueRange = .5f..2f,
                        onValueChangeFinished = { prefs.edit().putFloat("speed", speed).apply() })
                    Text("Tono: " + String.format(java.util.Locale.US, "%.1f", pitch))
                    Slider(value = pitch, onValueChange = { pitch = it }, valueRange = .7f..1.3f,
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
                    TextButton(onClick = { session?.speak("Hola. Soy el asistente de voz de TodUno.", voiceName, speed, pitch) }) { Text("Probar voz") }
                    TextButton(onClick = { session?.stop() }) { Text("Detener audio") }
                }
                Text("No se guardan preguntas ni grabaciones. El reconocimiento requiere un servicio local compatible; no se usa un servicio remoto como alternativa.",
                    style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Listo") } }
    )
}
