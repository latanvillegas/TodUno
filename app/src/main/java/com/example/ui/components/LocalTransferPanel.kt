package com.example.ui.components

import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.TextButton
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.BackupImportValidator
import com.example.domain.CalendarIcs
import com.example.ui.SeleniaUiState
import com.example.ui.SeleniaViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun LocalTransferPanel(state: SeleniaUiState, viewModel: SeleniaViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var payload by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun write(uri: android.net.Uri?) {
        val data = payload
        payload = null
        if (uri == null || data == null) { busy = false; return }
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri, "wt") ?: error("Sin destino")
                    output.use { it.write(data.toByteArray(Charsets.UTF_8)) }
                }
                status = "Archivo guardado."
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { status = "No se pudo guardar el archivo." }
            finally { busy = false }
        }
    }
    val jsonSave = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json"), ::write)
    val icsSave = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar"), ::write)
    val partsSave = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree == null) {
            busy = false
        } else {
            scope.launch {
                var written = 0
                try {
                    val resolver = context.contentResolver
                    val parent = DocumentsContract.buildDocumentUriUsingTree(
                        tree, DocumentsContract.getTreeDocumentId(tree))
                    val group = "TodUno-respaldo-" + java.util.UUID.randomUUID().toString()
                    val total = viewModel.exportBackupJsonParts { number, json ->
                        val name = "$group-parte-" + "%04d".format(java.util.Locale.US, number) + ".json"
                        val file = DocumentsContract.createDocument(resolver, parent, "application/json", name)
                            ?: error("Sin destino para la parte")
                        try {
                            val stream = resolver.openOutputStream(file, "wt") ?: error("Sin destino")
                            stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                            written++
                        } catch (failure: Exception) {
                            // Only remove the newly-created incomplete file, never previous parts.
                            runCatching { DocumentsContract.deleteDocument(resolver, file) }
                            throw failure
                        }
                    }
                    status = "$total archivos JSON guardados. Restaura todas las partes del mismo respaldo, empezando por la parte 0001."
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    status = "Respaldo incompleto: $written archivos guardados. Vuelve a exportar todas las partes."
                } finally {
                    busy = false
                }
            }
        }
    }
    fun read(uri: android.net.Uri?, ics: Boolean) {
        if (uri == null) return
        busy = true
        scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri) ?: error("Sin archivo")
                    BackupImportValidator.readBounded(input)
                }
                if (ics) viewModel.importCalendarIcs(text) else viewModel.importBackupJson(text)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { status = "No se pudo leer el archivo." }
            finally { busy = false }
        }
    }
    val jsonOpen = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { read(it, false) }
    val icsOpen = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { read(it, true) }
    Column(Modifier.fillMaxWidth().padding(4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Respaldo y agenda", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        FilledTonalButton(enabled = !busy, onClick = {
            viewModel.exportBackupJson { json ->
                payload = json
                busy = true
                jsonSave.launch("TodUno-respaldo.json")
            }
        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_backup_button")) { Text("Exportar JSON") }
        OutlinedButton(enabled = !busy, onClick = {
            busy = true
            try { partsSave.launch(null) } catch (_: Exception) {
                busy = false
                status = "No se pudo abrir el selector de carpetas."
            }
        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Exportar JSON por partes") }
        OutlinedButton(enabled = !busy, onClick = { jsonOpen.launch(arrayOf("application/json", "text/plain")) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("import_backup_button")) { Text("Restaurar JSON") }
        HorizontalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Text("ICS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        OutlinedButton(enabled = !busy, onClick = {
            scope.launch {
                busy = true
                try {
                    payload = withContext(Dispatchers.Default) {
                        CalendarIcs.export(state.notesByDate.values.flatten().map { CalendarIcs.Event(it.date, it.title, it.eventStart, it.eventEnd, it.eventZone, it.seriesId, it.externalUid) })
                    }
                    icsSave.launch("TodUno-agenda.ics")
                } catch (cancelled: CancellationException) { busy = false; throw cancelled }
                catch (_: Exception) { busy = false; status = "No se pudo generar la agenda ICS." }
            }
        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Exportar agenda ICS") }
        OutlinedButton(enabled = !busy, onClick = { icsOpen.launch(arrayOf("text/calendar", "text/plain", "application/octet-stream")) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Importar agenda ICS") }
        Text("ICS: día completo, horarios UTC/locales y RRULE finitas compatibles. Exporta RRULE cuando la serie se puede reconstruir sin pérdida; en otros casos exporta ocurrencias individuales. No transfiere alertas; usa JSON para conservar también la memoria científica y los temporizadores. Los temporizadores importados quedan pausados.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        status?.let { Text(it) }
        state.backupStatusMessage?.let {
            Text(it)
            TextButton(onClick = viewModel::dismissBackupStatusMessage) { Text("Cerrar aviso") }
        }
    }
}
