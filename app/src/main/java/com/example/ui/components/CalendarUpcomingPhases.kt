package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AgendaPolicy
import com.example.domain.MajorPhaseMilestone
import com.example.domain.MoonPhaseType
import com.example.domain.SimpleDate
import java.util.Locale

private val months = listOf("ene","feb","mar","abr","may","jun","jul","ago","sep","oct","nov","dic")

/** Uses the already computed major phase dates. Never computes a second ephemeris. */
internal fun visibleCalendarPhases(from: SimpleDate, phases: List<MajorPhaseMilestone>): List<MajorPhaseMilestone> =
    phases.asSequence().filter { it.date >= from && it.date.year in AgendaPolicy.MIN_YEAR..AgendaPolicy.MAX_YEAR &&
        it.phaseType in setOf(MoonPhaseType.NEW_MOON, MoonPhaseType.FIRST_QUARTER, MoonPhaseType.FULL_MOON, MoonPhaseType.LAST_QUARTER) }
        .sortedBy { it.date }.distinctBy { it.date }.take(4).toList()

@Composable
internal fun CalendarUpcomingPhases(from: SimpleDate, phases: List<MajorPhaseMilestone>,
    northern: Boolean, onSelect: (SimpleDate) -> Unit) {
    val entries = remember(from, phases) { visibleCalendarPhases(from, phases) }
    CosmicReferenceCard(Modifier.fillMaxWidth().testTag("calendar_upcoming_phases")) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Próximas fases principales", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold)
            Text("Desde ${from.formatSpanishShort()}", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (entries.isEmpty()) {
                Text("Sin fases en el intervalo admitido.", style = MaterialTheme.typography.bodySmall)
            } else {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val effective = maxWidth.value / maxOf(1f, LocalDensity.current.fontScale)
                    val columns = if (effective >= 360f) 4 else if (effective >= 160f) 2 else 1
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        entries.chunked(columns).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.Top) {
                                row.forEach { phase ->
                                    CalendarPhaseTile(phase, northern, from.year,
                                        Modifier.weight(1f)) { onSelect(phase.date) }
                                }
                                repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarPhaseTile(milestone: MajorPhaseMilestone, northern: Boolean, referenceYear: Int,
    modifier: Modifier, onSelect: () -> Unit) {
    val phase = milestone.phaseType
    val label = when (phase) {
        MoonPhaseType.NEW_MOON -> "Luna nueva"
        MoonPhaseType.FIRST_QUARTER -> "Cuarto creciente"
        MoonPhaseType.FULL_MOON -> "Luna llena"
        MoonPhaseType.LAST_QUARTER -> "Cuarto menguante"
        else -> phase.spanishName
    }
    // Canonical major-phase geometry, not the noon illumination of the milestone date.
    val fraction = phase.calendarLegendFraction()
    val illumination = when (phase) {
        MoonPhaseType.NEW_MOON -> 0.0
        MoonPhaseType.FULL_MOON -> 100.0
        else -> 50.0
    }
    val texture by rememberLunarTexture(fraction, illumination, northern, compact = true)
    Column(modifier.heightIn(min = 48.dp).clip(MaterialTheme.shapes.medium)
        .clickable(role = Role.Button, onClick = onSelect)
        .semantics { contentDescription = "$label, ${milestone.date.formatSpanishLong()}" }
        .testTag("calendar_upcoming_phase_${milestone.date.storageKey}")
        .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
            modifier = Modifier.clearAndSetSemantics {})
        Box(Modifier.size(54.dp).clearAndSetSemantics {}) {
            NaturalLunarDisk(fraction, illumination, northern, showInstrumentBezel = false,
                texture = texture.image)
        }
        Text(String.format(Locale.ROOT, "%02d", milestone.date.day),
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 25.sp),
            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clearAndSetSemantics {})
        Text(months[milestone.date.month - 1] +
            if (milestone.date.year != referenceYear) " ${milestone.date.year}" else "",
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clearAndSetSemantics {})
    }
}
