package com.example.ui.components

import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.heightIn
import android.Manifest
import android.os.Build
import android.content.Intent
import android.provider.Settings
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.WeeklyAlarmTime
import com.example.notifications.RecurringAlarmStore
import com.example.notifications.SeleniaAlertManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val dayLabels = listOf("Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb")

@Composable
internal fun ReferenceRecurringAlarms(is24Hour: Boolean) {
    val context = LocalContext.current.applicationContext
    val snapshot by RecurringAlarmStore.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var editorId by rememberSaveable { mutableStateOf<String?>(null) }
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current
    fun notificationsAvailable(): Boolean {
        if (!SeleniaAlertManager.hasNotificationPermission(context) ||
            !NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(RecurringAlarmStore.CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE) return false
        }
        return true
    }
    var permitted by remember { mutableStateOf(notificationsAvailable()) }
    var exactAllowed by remember { mutableStateOf(RecurringAlarmStore.canScheduleExactly(context)) }
    var settingsFailed by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permitted = notificationsAvailable()
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permitted = notificationsAvailable()
                exactAllowed = RecurringAlarmStore.canScheduleExactly(context)
                scope.launch { withContext(Dispatchers.IO) { RecurringAlarmStore.reconcile(context) } }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    fun perform(block: () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try { withContext(Dispatchers.IO) { block() } } finally { busy = false }
        }
    }
    LaunchedEffect(context) {
        withContext(Dispatchers.IO) { RecurringAlarmStore.reconcile(context) }
        permitted = notificationsAvailable()
    }
    CosmicReferenceCard(Modifier.fillMaxWidth().testTag("reference_recurring_alarms")) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Alarmas", style = MaterialTheme.typography.titleLarge)
            Text(if (exactAllowed) "Despertador exacto del sistema habilitado. La entrega audible depende de notificaciones, modo No molestar y restricciones del dispositivo."
                else "Programación aproximada: permite alarmas exactas para avisos a la hora indicada.",
                style = MaterialTheme.typography.bodySmall)
            if (!exactAllowed && Build.VERSION.SDK_INT >= 31) {
                TextButton(onClick = {
                    settingsFailed = runCatching {
                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            android.net.Uri.parse("package:" + context.packageName))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.isFailure
                }, modifier = Modifier.testTag("request_exact_alarm")) { Text("Permitir alarmas exactas") }
                if (settingsFailed) Text("No se pudo abrir el permiso de alarmas.", color = MaterialTheme.colorScheme.error)
            }
            if (!permitted) {
                Text("Las notificaciones de alarmas están desactivadas.", color = MaterialTheme.colorScheme.error)
                if (Build.VERSION.SDK_INT >= 33 && !SeleniaAlertManager.hasNotificationPermission(context)) {
                    TextButton(onClick = { permission.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                        Text("Permitir notificaciones")
                    }
                }
                TextButton(onClick = {
                    val settings = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        .setData(android.net.Uri.parse("package:" + context.packageName))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    settingsFailed = runCatching { context.startActivity(settings) }
                        .recoverCatching { context.startActivity(fallback) }.isFailure
                }) { Text("Configurar notificaciones") }
                if (settingsFailed) Text("No se pudo abrir la configuración.", color = MaterialTheme.colorScheme.error)
            }
            if (snapshot.error) {
                Text("No se pudo guardar o programar alguna alarma. Revisa e inténtalo de nuevo.",
                    color = MaterialTheme.colorScheme.error)
                TextButton(enabled = !busy, onClick = { perform { RecurringAlarmStore.reconcile(context) } }) { Text("Reintentar") }
            }
            if (!snapshot.loaded) Text("Cargando alarmas…")
            else if (snapshot.entries.isEmpty() && !snapshot.error) Text("Todavía no hay alarmas.")
            snapshot.entries.sortedWith(compareBy({ it.hour }, { it.minute })).forEach { row ->
                val time = if (is24Hour) "%02d:%02d".format(Locale.US, row.hour, row.minute)
                    else "%d:%02d %s".format(Locale.US, (row.hour + 11) % 12 + 1, row.minute,
                        if (row.hour < 12) "a. m." else "p. m.")
                Surface(color = if (row.enabled) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (row.enabled) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                  Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(time, style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 36.sp, lineHeight = 42.sp, fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold)
                        Text(when (row.days) {
                            WeeklyAlarmTime.EVERY_DAY -> "Diario"
                            WeeklyAlarmTime.WEEKDAYS -> "Entre semana"
                            WeeklyAlarmTime.WEEKEND -> "Fin de semana"
                            else -> dayLabels.filterIndexed { index, _ -> row.days and (1 shl index) != 0 }.joinToString(", ")
                        }, style = MaterialTheme.typography.bodySmall)
                        if (row.enabled && row.nextMillis > 0) {
                            val fmt = SimpleDateFormat(if (is24Hour) "EEE d MMM, HH:mm" else "EEE d MMM, h:mm a", Locale("es", "PE"))
                            Text("Próximo: " + fmt.format(Date(row.nextMillis)), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Switch(checked = row.enabled, enabled = !busy,
                        onCheckedChange = { checked -> perform { RecurringAlarmStore.setEnabled(context, row.id, checked) } },
                        modifier = Modifier.semantics { contentDescription = "Activar alarma $time" })
                }
                    FlowRowCompat(
                        edit = { editorId = row.id; editorOpen = true },
                        delete = { deleteId = row.id },
                        enabled = !busy
                    )
                  }
                }
            }
            Button(enabled = snapshot.loaded && !busy && snapshot.entries.size < RecurringAlarmStore.MAX_ALARMS,
                onClick = { editorId = null; editorOpen = true },
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).testTag("new_recurring_alarm")) {
                Text("＋ Nueva alarma")
            }
        }
    }
    if (editorOpen && snapshot.loaded && (editorId == null || snapshot.entries.any { it.id == editorId })) {
        val entry = snapshot.entries.firstOrNull { it.id == editorId }
        AlarmEditor(entry, onDismiss = { editorOpen = false }, onSave = { hour, minute, days ->
            val id = editorId
            editorOpen = false
            perform { RecurringAlarmStore.save(context, id, hour, minute, days) }
        })
    }
    deleteId?.let { id ->
        AlertDialog(onDismissRequest = { deleteId = null }, title = { Text("Eliminar alarma") },
            text = { Text("Se cancelarán sus próximos avisos.") },
            confirmButton = { TextButton(onClick = {
                deleteId = null
                perform { RecurringAlarmStore.delete(context, id) }
            }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { deleteId = null }) { Text("Cancelar") } })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowCompat(edit: () -> Unit, delete: () -> Unit, enabled: Boolean) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = edit, enabled = enabled) { Text("Editar") }
        TextButton(onClick = delete, enabled = enabled) { Text("Eliminar") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmEditor(entry: RecurringAlarmStore.Entry?, onDismiss: () -> Unit,
    onSave: (Int, Int, Int) -> Unit) {
    var hour by rememberSaveable(entry?.id) { mutableStateOf((entry?.hour ?: 7).toString()) }
    var minute by rememberSaveable(entry?.id) { mutableStateOf((entry?.minute ?: 0).toString().padStart(2, '0')) }
    var days by rememberSaveable(entry?.id) { mutableStateOf(entry?.days ?: WeeklyAlarmTime.EVERY_DAY) }
    val h = hour.toIntOrNull()?.takeIf { it in 0..23 }
    val m = minute.toIntOrNull()?.takeIf { it in 0..59 }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (entry == null) "Nueva alarma" else "Editar alarma") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(hour, { if (it.length <= 2) hour = it }, label = { Text("Hora (24 h)") },
                        isError = h == null, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f))
                    OutlinedTextField(minute, { if (it.length <= 2) minute = it }, label = { Text("Minuto") },
                        isError = m == null, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f))
                }
                Text("Repetir")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    dayLabels.forEachIndexed { index, label ->
                        val bit = 1 shl index
                        FilterChip(selected = days and bit != 0, onClick = { days = days xor bit }, label = { Text(label) })
                    }
                }
                if (days == 0) Text("Selecciona al menos un día.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(enabled = h != null && m != null && days != 0,
            onClick = { if (h != null && m != null && days != 0) onSave(h, m, days) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}
