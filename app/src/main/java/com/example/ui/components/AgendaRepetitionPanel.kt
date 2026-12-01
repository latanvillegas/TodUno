package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.AgendaRecurrence
import com.example.domain.SimpleDate

@Composable
internal fun AgendaRepetitionPanel(date: SimpleDate,
    onCreate: (SimpleDate, String, AgendaRecurrence.Frequency, Int, (String) -> Unit) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var count by rememberSaveable { mutableStateOf("4") }
    var index by rememberSaveable { mutableStateOf(1) }
    var busy by remember { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf("") }
    val frequency = AgendaRecurrence.Frequency.entries[index]
    val number = count.toIntOrNull()?.takeIf { it in 1..366 }
    val dates = remember(date, frequency, number) {
        number?.let { runCatching { AgendaRecurrence.dates(date, frequency, it) }.getOrNull() }
    }
    CosmicReferenceCard(Modifier.fillMaxWidth().testTag("agenda_repetition")) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Repetir evento", style = MaterialTheme.typography.titleMedium)
            Text("Desde " + date.formatSpanishLong())
            OutlinedTextField(title, { if (it.length <= 240) title = it }, label = { Text("Evento") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            ReferenceTabs(listOf("Diario", "Semanal", "Mensual"), index, "agenda_frequency") { index = it }
            OutlinedTextField(count, { if (it.length <= 3) count = it }, label = { Text("Ocurrencias (1–366)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), isError = dates == null)
            dates?.lastOrNull()?.let { Text("Última fecha: " + it.formatSpanishLong()) }
            Text("Guarda ocurrencias de día completo en una serie; puedes editar el título o eliminar toda la serie. En repetición mensual se omiten meses sin ese día.",
                style = MaterialTheme.typography.bodySmall)
            TextButton(enabled = !busy && title.isNotBlank() && dates != null && number != null, onClick = {
                val n = number ?: return@TextButton
                busy = true
                onCreate(date, title.trim(), frequency, n) { message -> status = message; busy = false }
            }) { Text("Guardar repeticiones") }
            if (status.isNotEmpty()) Text(status)
        }
    }
}
