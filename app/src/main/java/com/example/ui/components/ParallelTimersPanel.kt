package com.example.ui.components

import android.Manifest
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notifications.ParallelTimerStore
import com.example.notifications.SeleniaAlertManager
import com.example.notifications.RecurringAlarmStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
internal fun ParallelTimersPanel() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by ParallelTimerStore.state.collectAsStateWithLifecycle()
    var label by rememberSaveable { mutableStateOf("") }
    var seconds by rememberSaveable { mutableStateOf("300") }
    var elapsed by remember { mutableStateOf(SystemClock.elapsedRealtime()) }
    var wall by remember { mutableStateOf(System.currentTimeMillis()) }
    val boot = remember(context) { ParallelTimerStore.bootCount(context) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun act(block: () -> Unit) { scope.launch { withContext(Dispatchers.IO) { block() } } }
    LaunchedEffect(context, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            withContext(Dispatchers.IO) { ParallelTimerStore.reconcile(context) }
            ParallelTimerStore.state.map { snapshot -> snapshot.rows.any { it.running } }
                .distinctUntilChanged().collectLatest { running ->
                    // Refresh once on resume even if every timer is paused.
                    elapsed = SystemClock.elapsedRealtime()
                    wall = System.currentTimeMillis()
                    if (running) {
                        while (true) {
                            elapsed = SystemClock.elapsedRealtime()
                            wall = System.currentTimeMillis()
                            if (ParallelTimerStore.state.value.rows.any {
                                    it.running && it.remaining(elapsed, wall, boot) == 0L
                                }) {
                                withContext(Dispatchers.IO) { ParallelTimerStore.reconcile(context) }
                            }
                            delay(1000L)
                        }
                    }
                }
        }
    }
    CosmicReferenceCard(Modifier.fillMaxWidth().testTag("parallel_timers")) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Temporizadores simultáneos", style = MaterialTheme.typography.titleLarge)
            Text(if (RecurringAlarmStore.canScheduleExactly(context)) "Avisos con programación exacta."
                else "Avisos aproximados. El permiso de alarma exacta se gestiona desde Reloj.", style = MaterialTheme.typography.bodySmall)
            if (state.error) {
                Text("No se pudo guardar o programar un temporizador.", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { act { ParallelTimerStore.reconcile(context) } }) { Text("Reintentar") }
            }
            state.rows.forEach { timer ->
                val remaining = (timer.remaining(elapsed, wall, boot) + 999L) / 1000L
                Text(timer.label, style = MaterialTheme.typography.titleSmall)
                Text("%02d:%02d:%02d".format(Locale.US, remaining / 3600, (remaining / 60) % 60, remaining % 60),
                    style = MaterialTheme.typography.titleLarge)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = {
                        if (!timer.running && Build.VERSION.SDK_INT >= 33 && !SeleniaAlertManager.hasNotificationPermission(context))
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        act { ParallelTimerStore.toggle(context, timer.id) }
                    }) { Text(if (timer.running) "Pausar" else "Iniciar") }
                    TextButton(onClick = { act { ParallelTimerStore.reset(context, timer.id) } }) { Text("Reiniciar") }
                    TextButton(onClick = { act { ParallelTimerStore.delete(context, timer.id) } }) { Text("Eliminar") }
                }
            }
            if (state.loaded && state.rows.size < ParallelTimerStore.LIMIT) {
                OutlinedTextField(label, { if (it.length <= 80) label = it }, singleLine = true,
                    label = { Text("Nombre") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(seconds, { if (it.length <= 5) seconds = it }, singleLine = true,
                    label = { Text("Duración en segundos (1–86400)") }, modifier = Modifier.fillMaxWidth())
                val duration = seconds.toLongOrNull()?.takeIf { it in 1L..86400L }
                TextButton(enabled = label.isNotBlank() && duration != null, onClick = {
                    val name = label.trim(); val value = duration ?: return@TextButton
                    act { ParallelTimerStore.add(context, name, value) }; label = ""
                }) { Text("Agregar temporizador") }
            }
        }
    }
}
