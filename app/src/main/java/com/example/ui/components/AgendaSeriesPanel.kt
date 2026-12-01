package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.CalendarNote

@Composable
internal fun AgendaSeriesPanel(notes: Map<String, List<CalendarNote>>, onChange: (String, String?, (String) -> Unit) -> Unit) {
    val groups = remember(notes) { notes.values.flatten().filter { it.seriesId != null }.groupBy { requireNotNull(it.seriesId) } }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var title by rememberSaveable { mutableStateOf("") }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    if (groups.isEmpty()) return
    CosmicReferenceCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Series de agenda", style = MaterialTheme.typography.titleMedium)
            groups.forEach { (id, rows) ->
                Text(rows.first().title + " · " + rows.size + " ocurrencias")
                Row {
                    TextButton(enabled = !busy, onClick = { selected = id; title = rows.first().title; deleting = false }) { Text("Renombrar serie") }
                    TextButton(enabled = !busy, onClick = { selected = id; deleting = true }) { Text("Eliminar serie") }
                }
            }
            if (status.isNotEmpty()) Text(status)
        }
    }
    selected?.let { id ->
        AlertDialog(onDismissRequest = { selected = null },
            title = { Text(if (deleting) "Eliminar todas las ocurrencias" else "Renombrar toda la serie") },
            text = {
                if (deleting) Text("Se eliminarán las notas de la serie y sus avisos.")
                else OutlinedTextField(title, { if (it.length <= 240) title = it }, label = { Text("Título") })
            },
            confirmButton = { TextButton(enabled = deleting || title.isNotBlank(), onClick = {
                selected = null; busy = true
                onChange(id, if (deleting) null else title.trim()) { status = it; busy = false }
            }) { Text(if (deleting) "Eliminar" else "Guardar") } },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("Cancelar") } })
    }
}
