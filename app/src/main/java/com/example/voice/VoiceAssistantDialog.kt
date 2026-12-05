package com.example.voice

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.LaunchedEffect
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
    var voiceEnabled by remember { mutableStateOf(prefs.getBoolean("voice_enabled", true)) }
    var basicOnly by remember { mutableStateOf(prefs.getBoolean("basic_voice_only", false)) }
    var advanced by remember { mutableStateOf(false) }
    var androidLocal by remember { mutableStateOf(ExternalVoiceProvider.localAvailable(context)) }
    var preparing by remember { mutableStateOf(false) }
    var spoken by remember { mutableStateOf(prefs.getBoolean("spoken", true)) }
    var voiceName by remember { mutableStateOf(prefs.getString("voice", "").orEmpty()) }
    var speed by remember { mutableStateOf(prefs.getFloat("speed", 1f).coerceIn(.5f, 2f)) }
    var pitch by remember { mutableStateOf(prefs.getFloat("pitch", 1f).coerceIn(.7f, 1.3f)) }
    var voices by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var listening by remember { mutableStateOf(false) }
    var session by remember { mutableStateOf<LocalVoiceSession?>(null) }
    var work by remember { mutableStateOf<Job?>(null) }
    var showPreferences by remember { mutableStateOf(startInSettings) }
    var provider by remember { mutableStateOf(ExternalVoiceProvider.saved(prefs.getString("recognition_provider", null))) }
    var language by remember { mutableStateOf(ExternalVoiceProvider.language(prefs.getString("recognition_language", null))) }
    var hasFuto by remember { mutableStateOf(ExternalVoiceProvider.hasFuto(context)) }
    var hasEngine by remember { mutableStateOf(ExternalVoiceProvider.hasEngine(context)) }
    var externalTranscript by remember { mutableStateOf<String?>(null) }
    var permissionReady by remember { mutableStateOf(false) }
    var externalPending by remember { mutableStateOf(false) }
    var refreshVoiceOnResume by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<VoiceAction?>(null) }
    var announcementInterval by remember { mutableStateOf(prefs.getInt("announcement_interval", 0)) }
    var active by remember { mutableStateOf(true) }

    fun stopAudio() {
        listening = false
        permissionReady = false
        session?.stop()
        VoiceAudioStore.stopPreview()
    }
    fun speak(text: String) {
        if (!active || !voiceEnabled) return
        stopAudio()
        session?.speak(text, voiceName, speed, pitch)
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
    fun startLocalListening() {
        if (!active) return
        work?.cancel()
        pending = null
        stopAudio()
        session?.listen(language)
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
            } else if (event == Lifecycle.Event.ON_RESUME) {
                active = true
                hasFuto = ExternalVoiceProvider.hasFuto(context)
                hasEngine = ExternalVoiceProvider.hasEngine(context)
                androidLocal = ExternalVoiceProvider.localAvailable(context)
                if (refreshVoiceOnResume) {
                    refreshVoiceOnResume = false
                    controller.refreshTts()
                }
            }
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
        permissionReady = granted
        if (!granted) { preparing = false; status = "Permiso de micrófono denegado. Puedes seguir consultando por escrito." }
    }
    val externalVoice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        externalPending = false
        val transcript = if (result.resultCode == Activity.RESULT_OK)
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()?.take(256)
        else null
        if (!transcript.isNullOrBlank()) externalTranscript = transcript
        else status = "El proveedor no devolvió texto. Comprueba su micrófono, idioma y modelo instalado."
    }
    val modelImporter = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val model = result.data?.getStringExtra("model_kind").orEmpty()
            if (model == "WHISPER") {
                provider = VoiceProvider.TODUNO_ENGINE
                prefs.edit().putString("recognition_provider", provider.name).apply()
                status = "Whisper cargado. Pulsa Escuchar."
            } else status = "Voz neuronal cargada. Selecciona TodUno Voice Engine como motor TTS en Android."
            session?.refreshTts()
        } else status = "Importación cerrada o cancelada. Verifica el estado del complemento."
    }
    fun importModel(model: String) {
        stopAudio()
        if (!ExternalVoiceProvider.hasEngine(context)) {
            status = "Instala primero el APK separado TodUno Voice Engine; después vuelve a cargar el modelo."
            return
        }
        try { modelImporter.launch(ExternalVoiceProvider.engineIntent(ExternalVoiceProvider.ENGINE_IMPORT, model)) }
        catch (_: Exception) { status = "No se pudo abrir el importador del complemento." }
    }
    LaunchedEffect(active, externalTranscript) {
        if (active) externalTranscript?.let {
            externalTranscript = null
            submit(it)
        }
    }
    fun prepareLocal() {
        if (!active || !voiceEnabled) return
        preparing = false
        session?.refreshTts()
        session?.prepareRecognition(language) { chosen ->
            language = ExternalVoiceProvider.language(chosen)
            prefs.edit().putString("recognition_language", language).apply()
        }
    }
    LaunchedEffect(active, permissionReady) {
        if (active && permissionReady) {
            permissionReady = false
            if (preparing) prepareLocal() else startLocalListening()
        }
    }
    fun openExternal(intent: Intent, refreshTts: Boolean = false) {
        stopAudio()
        refreshVoiceOnResume = refreshTts
        try { context.startActivity(intent) }
        catch (_: Exception) {
            refreshVoiceOnResume = false
            status = "No se pudo abrir la aplicación o configuración externa."
        }
    }
    fun startMicrophone() {
        if (!active || !voiceEnabled || externalPending) return
        if (listening) { stopAudio(); status = "Escucha cancelada."; return }
        work?.cancel()
        pending = null
        stopAudio()
        preparing = false
        when (ExternalVoiceProvider.resolve(provider, hasFuto, androidLocal)) {
            VoiceProvider.TODUNO_ENGINE -> {
                if (!ExternalVoiceProvider.hasEngine(context)) {
                    status = "Instala TodUno Voice Engine y carga Whisper desde Ajustes de voz."
                    showPreferences = true
                    return
                }
                try {
                    externalPending = true
                    externalVoice.launch(ExternalVoiceProvider.engineIntent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH))
                } catch (_: Exception) { externalPending = false; status = "No se pudo abrir TodUno Voice Engine." }
            }
            VoiceProvider.FUTO -> {
                if (!ExternalVoiceProvider.hasFuto(context)) {
                    status = "Instala FUTO Voice Input y su modelo de español desde Ajustes de voz."
                    showPreferences = true
                    return
                }
                try {
                    externalPending = true
                    status = "Escuchando en FUTO Voice Input…"
                    externalVoice.launch(ExternalVoiceProvider.futoIntent(language))
                } catch (_: Exception) {
                    externalPending = false
                    status = "No se pudo iniciar FUTO Voice Input. Abre FUTO y configura el modelo."
                }
            }
            else -> {
                if (android.os.Build.VERSION.SDK_INT < 31) startLocalListening()
                else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
                    startLocalListening()
                else permission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Asistente Smart Voice Lite") },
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
                    Button(onClick = { startMicrophone() }, enabled = voiceEnabled && !externalPending,
                        modifier = Modifier.testTag("voice_microphone")) { Text(if (listening) "Cancelar" else "Escuchar") }
                    Button(onClick = { submit(query) }, enabled = query.isNotBlank(),
                        modifier = Modifier.testTag("voice_submit")) { Text("Consultar") }
                }
                if (response.isNotBlank()) {
                    Text(response, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("voice_response"))
                    TextButton(onClick = { speak(response) }, enabled = voiceEnabled) { Text("Leer respuesta") }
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
                FilterChip(selected = showPreferences, onClick = { showPreferences = !showPreferences },
                    label = { Text("Ajustes de voz") }, modifier = Modifier.testTag("voice_preferences"))
                if (!showPreferences) {
                Text("Consultas rápidas", style = MaterialTheme.typography.titleSmall)
                for (sample in listOf("¿Qué hora es?", "¿Qué fecha es hoy?", "¿En qué fase está la Luna?", "¿Cuándo será luna llena?", "Calcula 12 por 5", "Convierte cinco kilómetros a metros", "Inicia un temporizador de cinco minutos")) {
                    TextButton(onClick = { submit(sample) }) { Text(sample) }
                }
                }
                if (showPreferences) {
                    Text("Configuración rápida", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Activar funciones de voz", Modifier.weight(1f))
                        Switch(checked = voiceEnabled, onCheckedChange = {
                            voiceEnabled = it
                            prefs.edit().putBoolean("voice_enabled", it).apply()
                            if (!it) stopAudio()
                        }, modifier = Modifier.testTag("voice_enabled"))
                    }
                    Text(if (androidLocal) "Micrófono: servicio local de Android disponible"
                        else "Micrófono: sin servicio local compatible. Consulta por texto o usa un proveedor opcional.",
                        modifier = Modifier.testTag("voice_microphone_status"))
                    Text(if (voices.isNotEmpty() && !basicOnly) "Voz: síntesis local de Android disponible"
                        else "Voz: respaldo básico integrado para hora, fecha, Luna y cálculos sencillos.",
                        modifier = Modifier.testTag("voice_speech_status"))
                    Text("Idioma: " + language)
                    Button(enabled = voiceEnabled && !externalPending, onClick = {
                        stopAudio()
                        provider = VoiceProvider.AUTOMATIC
                        prefs.edit().putString("recognition_provider", provider.name).apply()
                        if (androidLocal && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                            preparing = true
                            permission.launch(Manifest.permission.RECORD_AUDIO)
                        } else prepareLocal()
                    }, modifier = Modifier.fillMaxWidth().testTag("voice_prepare")) { Text("Preparar asistente") }
                    Text("Comprueba el idioma local; si falta y Android lo permite, solicita instalarlo. Puede necesitar una descarga del sistema, nunca modelos pesados de TodUno.", style = MaterialTheme.typography.bodySmall)
                    TextButton(enabled = voiceEnabled && !externalPending, onClick = { startMicrophone() },
                        modifier = Modifier.testTag("voice_test_microphone")) { Text("Probar micrófono") }
                    TextButton(enabled = voiceEnabled, onClick = { speak("Hola. Soy el asistente de voz de TodUno.") },
                        modifier = Modifier.testTag("voice_test_speech")) { Text("Probar voz") }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Usar solo voz básica integrada", Modifier.weight(1f))
                        Switch(checked = basicOnly, onCheckedChange = {
                            basicOnly = it
                            prefs.edit().putBoolean("basic_voice_only", it).apply()
                            stopAudio()
                        }, modifier = Modifier.testTag("voice_basic_only"))
                    }
                    if (voices.isEmpty()) TextButton(onClick = {
                        openExternal(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA), refreshTts = true)
                    }) { Text("Instalar voz española del sistema (opcional)") }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Respuestas habladas", Modifier.weight(1f))
                        Switch(checked = spoken, onCheckedChange = {
                            spoken = it
                            prefs.edit().putBoolean("spoken", it).apply()
                            if (!it) stopAudio()
                        }, modifier = Modifier.testTag("voice_spoken"))
                    }
                    Text("Velocidad de voz Android: " + String.format(java.util.Locale.US, "%.1f", speed))
                    Slider(value = speed, onValueChange = { speed = it }, valueRange = .5f..2f,
                        onValueChangeFinished = { prefs.edit().putFloat("speed", speed).apply() })
                    Text("Tono de voz Android: " + String.format(java.util.Locale.US, "%.1f", pitch))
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
                    TextButton(onClick = { stopAudio() }) { Text("Detener audio") }
                    FilterChip(selected = advanced, onClick = { advanced = !advanced },
                        label = { Text("Opciones avanzadas (opcionales)") }, modifier = Modifier.testTag("voice_advanced"))
                    if (advanced) {
                    Text("Cargar modelos neuronales externos", style = MaterialTheme.typography.titleMedium)
                    Text(if (hasEngine) "Complemento TodUno Voice Engine instalado."
                        else "Instala el APK independiente TodUno Voice Engine para cargar modelos desde Descargas. TodUno seguirá siendo ligero.")
                    TextButton(onClick = { openExternal(Intent(Intent.ACTION_VIEW, Uri.parse(ExternalVoiceProvider.WHISPER_TINY_URL))) },
                        modifier = Modifier.fillMaxWidth().testTag("voice_download_whisper_tiny")) { Text("Descargar Whisper Tiny · 116 MB (recomendado)") }
                    TextButton(onClick = { openExternal(Intent(Intent.ACTION_VIEW, Uri.parse(ExternalVoiceProvider.WHISPER_BASE_URL))) },
                        modifier = Modifier.fillMaxWidth().testTag("voice_download_whisper_base")) { Text("Descargar Whisper Base · 208 MB") }
                    Button(onClick = { importModel("WHISPER") }, modifier = Modifier.fillMaxWidth().testTag("voice_import_whisper")) { Text("Cargar modelo Whisper (reconocimiento)") }
                    TextButton(onClick = { openExternal(Intent(Intent.ACTION_VIEW, Uri.parse(ExternalVoiceProvider.SUPERTONIC_URL))) },
                        modifier = Modifier.fillMaxWidth().testTag("voice_download_supertonic")) { Text("Descargar Supertonic 3 INT8 · 129 MB") }
                    Button(onClick = { importModel("SUPERTONIC") }, modifier = Modifier.fillMaxWidth().testTag("voice_import_supertonic")) { Text("Cargar modelo Supertonic 3 (voz)") }
                    TextButton(onClick = { openExternal(Intent(Intent.ACTION_VIEW, Uri.parse(ExternalVoiceProvider.PIPER_GUIDE))) },
                        modifier = Modifier.fillMaxWidth().testTag("voice_piper_guide")) { Text("Piper: guía de modelos con léxico compatible") }
                    Button(onClick = { importModel("PIPER") }, modifier = Modifier.fillMaxWidth().testTag("voice_import_piper")) { Text("Cargar modelo Piper (voz)") }
                    TextButton(onClick = {
                        val intent = if (hasEngine) ExternalVoiceProvider.engineIntent(Intent.ACTION_MAIN)
                            else Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/latanvillegas/TodUno/actions/runs/47459565527"))
                        openExternal(intent, refreshTts = true)
                    }) { Text(if (hasEngine) "Administrar modelos externos" else "Ver última compilación del complemento") }
                    Text("Descarga con el navegador y carga el TAR.BZ2 sin descomprimir (Voice Engine 1.0.1 o superior). También admite ZIP preparado; Piper requiere léxico. No se incorporan modelos al APK de TodUno.",
                        style = MaterialTheme.typography.bodySmall)
                    Text("Reconocimiento externo", style = MaterialTheme.typography.titleMedium)
                    for ((choice, label) in listOf(VoiceProvider.AUTOMATIC to "Automático (Android primero)",
                        VoiceProvider.FUTO to "FUTO Voice Input", VoiceProvider.ANDROID to "Android local",
                        VoiceProvider.TODUNO_ENGINE to "TodUno Voice Engine (Whisper)")) {
                        FilterChip(selected = provider == choice, onClick = {
                            stopAudio()
                            provider = choice
                            prefs.edit().putString("recognition_provider", choice.name).apply()
                        }, label = { Text(label) }, modifier = Modifier.testTag("voice_provider_" + choice.name.lowercase(java.util.Locale.ROOT)))
                    }
                    Text("FUTO: " + if (hasFuto) "Disponible" else "No instalado o incompatible")
                    TextButton(onClick = {
                        val intent = context.packageManager.getLaunchIntentForPackage(ExternalVoiceProvider.FUTO_PACKAGE)
                            ?: Intent(Intent.ACTION_VIEW, Uri.parse(ExternalVoiceProvider.FUTO_SITE))
                        openExternal(intent)
                    }, modifier = Modifier.testTag("voice_external_futo")) {
                        Text(if (hasFuto) "Abrir FUTO: cargar modelo e idioma" else "Obtener FUTO Voice Input")
                    }
                    Text("Idioma de reconocimiento", style = MaterialTheme.typography.titleSmall)
                    for ((code, label) in ExternalVoiceProvider.languages) {
                        FilterChip(selected = language == code, onClick = {
                            stopAudio()
                            language = code
                            prefs.edit().putString("recognition_language", code).apply()
                        }, label = { Text(label) })
                    }
                    TextButton(onClick = { session?.downloadLanguage(language) }) {
                        Text("Instalar idioma offline en Android")
                    }
                    TextButton(onClick = { openExternal(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + context.packageName))) }) { Text("Permisos del micrófono de TodUno") }
                    Text("Motor de voz externo", style = MaterialTheme.typography.titleMedium)
                    Text("Selecciona un motor TTS instalado en Android (incluidos motores neuronales externos), importa sus voces desde su propia aplicación y regresa aquí. TodUno solo utiliza voces que declaran funcionar sin conexión.")
                    TextButton(onClick = {
                        val settingsIntent = Intent("com.android.settings.TTS_SETTINGS")
                        val intent = if (settingsIntent.resolveActivity(context.packageManager) != null)
                            settingsIntent else Intent(Settings.ACTION_SETTINGS)
                        openExternal(intent, refreshTts = true)
                    }, modifier = Modifier.testTag("voice_external_tts")) { Text("Seleccionar motor TTS en Android") }
                    TextButton(onClick = {
                        openExternal(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA), refreshTts = true)
                    }) { Text("Instalar datos de voz del motor") }
                    TextButton(onClick = { openExternal(Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/woheller69/ttsEngine"))) }) {
                        Text("Ver SherpaTTS externo")
                    }
                    TextButton(onClick = { session?.refreshTts() }) { Text("Actualizar voces instaladas") }
                    }
                    VoiceAudioPanel(busy = listening || externalPending, onStop = { stopAudio() })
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
                Text("TodUno usa reconocimiento local de Android cuando está disponible y una voz básica integrada de respaldo. Los motores externos son opcionales. No se guardan consultas ni grabaciones ni se activa reconocimiento remoto automáticamente.",
                    style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Listo") } }
    )
}
