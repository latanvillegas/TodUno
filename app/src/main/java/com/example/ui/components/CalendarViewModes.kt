package com.example.ui.components

import com.example.domain.FestivityOptions
import com.example.domain.CalendarFestivities
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AgendaPolicy
import com.example.domain.LunarAstronomer
import com.example.domain.LunarDayInfo
import com.example.domain.SimpleDate
import com.example.ui.CalendarNote
import com.example.ui.SeleniaUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class CalendarViewMode(val label: String, val description: String) {
    DAY("Vista diaria", "Fecha y agenda del día"),
    WEEK("Vista semanal", "Siete días con sus eventos"),
    MONTH("Vista mensual", "Cuadrícula lunar del mes"),
    MONTH_AND_DAY("Vista mensual y diaria", "Mes y detalle de la fecha"),
    YEAR("Vista anual", "Los doce meses de un año"),
    AGENDA("Lista de eventos simple", "Notas y eventos por fecha");

    companion object {
        fun fromStored(value: String?): CalendarViewMode =
            entries.firstOrNull { it.name == value } ?: MONTH_AND_DAY
    }
}

internal fun calendarWeekdayIndex(date: SimpleDate): Int {
    val offset = LunarAstronomer.daysBetween(SimpleDate(2000, 1, 3), date)
    return ((offset % 7) + 7) % 7
}

internal fun calendarWeekDates(date: SimpleDate): List<SimpleDate> {
    val monday = LunarAstronomer.addDays(date, -calendarWeekdayIndex(date))
    return (0..6).map { LunarAstronomer.addDays(monday, it) }
        .filter { it.year in AgendaPolicy.MIN_YEAR..AgendaPolicy.MAX_YEAR }
}

internal fun calendarStep(date: SimpleDate, days: Int): SimpleDate {
    val min = SimpleDate(AgendaPolicy.MIN_YEAR, 1, 1)
    val max = SimpleDate(AgendaPolicy.MAX_YEAR, 12, 31)
    return LunarAstronomer.addDays(date, days).coerceIn(min, max)
}

internal fun annualMonthRows(year: Int, month: Int): List<List<Int?>> {
    require(year in AgendaPolicy.MIN_YEAR..AgendaPolicy.MAX_YEAR && month in 1..12)
    val offset = calendarWeekdayIndex(SimpleDate(year, month, 1))
    val count = LunarAstronomer.daysInMonth(year, month)
    return List(42) { index -> (index - offset + 1).takeIf { it in 1..count } }.chunked(7)
}

internal fun calendarAgendaOrder(notes: Collection<CalendarNote>): List<CalendarNote> =
    notes.sortedWith(compareBy<CalendarNote>({ it.date }, { it.eventStart.orEmpty() }, { it.id }))

/** UI-only preference: not part of agenda data, JSON or the Room schema. */
@Composable
internal fun rememberCalendarViewMode(): Pair<CalendarViewMode, (CalendarViewMode) -> Unit> {
    val context = LocalContext.current.applicationContext
    val prefs = remember(context) { context.getSharedPreferences("toduno_calendar_ui", Context.MODE_PRIVATE) }
    var name by rememberSaveable {
        mutableStateOf(CalendarViewMode.fromStored(prefs.getString("view_mode", null)).name)
    }
    return CalendarViewMode.fromStored(name) to { next ->
        name = next.name
        prefs.edit().putString("view_mode", next.name).apply()
    }
}

@Composable
internal fun CalendarModeSelector(mode: CalendarViewMode, onChange: (CalendarViewMode) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Vista del calendario", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = { expanded = true },
            modifier = Modifier.heightIn(min = 48.dp).testTag("calendar_view_selector")) {
            Text(mode.label + " ▾")
        }
    }
    if (expanded) AlertDialog(
        onDismissRequest = { expanded = false },
        title = { Text("Vista del calendario") },
        text = {
            Column(Modifier.selectableGroup().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CalendarViewMode.entries.forEach { option ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .selectable(option == mode, role = Role.RadioButton, onClick = {
                            expanded = false
                            onChange(option)
                        }).padding(vertical = 6.dp)
                        .testTag("calendar_view_" + option.name.lowercase(java.util.Locale.ROOT)),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RadioButton(selected = option == mode, onClick = null)
                        Column(Modifier.weight(1f)) {
                            Text(option.label, style = MaterialTheme.typography.bodyLarge)
                            Text(option.description, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { expanded = false }) { Text("Cerrar") } }
    )
}

@Composable
internal fun CalendarPeriodHeader(
    title: String, previousEnabled: Boolean, nextEnabled: Boolean,
    onPrevious: () -> Unit, onNext: () -> Unit, onToday: () -> Unit
) {
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large, border = instrumentSurfaceBorder(emphasized = true)) {
        Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(enabled = previousEnabled, onClick = onPrevious,
                    modifier = Modifier.testTag("calendar_period_previous")) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Período anterior")
                }
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                IconButton(enabled = nextEnabled, onClick = onNext,
                    modifier = Modifier.testTag("calendar_period_next")) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Período siguiente")
                }
            }
            TextButton(onClick = onToday, modifier = Modifier.heightIn(min = 48.dp)) { Text("Hoy") }
        }
    }
}

internal fun LazyGridScope.calendarWeekItems(
    dates: List<SimpleDate>,
    state: SeleniaUiState,
    options: FestivityOptions,
    onOpenDay: (SimpleDate) -> Unit
) {
    val known = state.calendarCells.associate { it.date to it.lunarInfo }
    dates.forEach { date ->
        val entries = calendarAgendaOrder(state.notesByDate[date.storageKey].orEmpty())
        fullWidthItem("week_day_" + date.storageKey) {
            WeekDayHeader(date, state.today, state.isNorthernHemisphere, known[date], entries.size, options) { onOpenDay(date) }
        }
        entries.forEachIndexed { index, note ->
            fullWidthItem("week_entry_${date.storageKey}_${note.id}_$index") {
                CalendarAgendaEntry(note, includeDate = false) { onOpenDay(date) }
            }
        }
    }
}

@Composable
private fun WeekDayHeader(
    date: SimpleDate, today: SimpleDate, northern: Boolean, cached: LunarDayInfo?,
    count: Int, options: FestivityOptions, onOpen: () -> Unit
) {
    val info by produceState<LunarDayInfo?>(cached, date, cached) {
        value = cached ?: withContext(Dispatchers.Default) { LunarAstronomer.getLunarInfo(date) }
    }
    Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium,
        border = instrumentSurfaceBorder(emphasized = date == today),
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onOpen)
            .testTag("calendar_week_day_" + date.storageKey)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val phase = info?.takeIf { it.date == date }
            if (phase != null) MoonPhaseBadgeIcon(phaseType = phase.phaseType, size = 32.dp,
                litColor = MaterialTheme.colorScheme.onSurface, southernHemisphere = !northern)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(date.formatSpanishLong(), style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold)
                val festivities = remember(date, options) { CalendarFestivities.on(date, options) }
                festivities.forEach { Text(it.icon + " " + it.title, style = MaterialTheme.typography.bodyMedium) }
                Text(listOfNotNull(phase?.phaseType?.spanishName, "$count eventos",
                    "Hoy".takeIf { date == today }).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Abrir día",
                tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun CalendarAgendaEntry(note: CalendarNote, includeDate: Boolean, onOpenDay: () -> Unit) {
    val start = note.eventStart
    val eventTime = start?.takeIf { it.length >= 4 }?.let { it.take(2) + ":" + it.substring(2, 4) }
    val endTime = note.eventEnd?.takeIf { it.length >= 4 }?.let { it.take(2) + ":" + it.substring(2, 4) }
    val timing = if (eventTime != null) eventTime + (endTime?.let { "–$it" } ?: "") +
        " · " + (note.eventZone ?: "Hora flotante") else "Sin horario"
    Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onOpenDay)
            .testTag("calendar_agenda_note_" + note.id)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (includeDate) Text(note.date.formatSpanishLong(), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
            Text(note.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text("$timing · ${note.category}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (note.reminderEnabled) Text("Aviso " + note.formattedReminderTime(),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
internal fun AnnualCalendarOverview(year: Int, state: SeleniaUiState, options: FestivityOptions, onMonthSelected: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val effective = maxWidth.value / maxOf(1f, LocalDensity.current.fontScale)
        val columns = when {
            effective >= 690f -> 3
            effective >= 450f -> 2
            else -> 1
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Abre un mes para consultar sus fases lunares y eventos.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            (1..12).chunked(columns).forEach { months ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    months.forEach { month ->
                        AnnualMonthTile(year, month, state, options, Modifier.weight(1f)) { onMonthSelected(month) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnualMonthTile(year: Int, month: Int, state: SeleniaUiState, options: FestivityOptions, modifier: Modifier, onOpen: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val name = LunarAstronomer.SPANISH_MONTHS[month - 1]
    val rows = remember(year, month) { annualMonthRows(year, month) }
    val count = remember(rows, year, month, state.notesByDate) {
        rows.flatten().filterNotNull().sumOf { day -> state.notesByDate[SimpleDate(year, month, day).storageKey].orEmpty().size }
    }
    val dark = com.example.ui.theme.LocalAppDarkTheme.current
    val grid = remember(rows, year, month, state.today, state.notesByDate, options, dark, scheme.onSurface) {
        buildAnnotatedString {
            append(" L  M  X  J  V  S  D")
            rows.forEach { week ->
                append("\n")
                week.forEachIndexed { index, day ->
                    if (index > 0) append(" ")
                    if (day == null) append("  ")
                    else {
                        val date = SimpleDate(year, month, day)
                        val isToday = date == state.today
                        val hasNotes = options.personal && state.notesByDate[date.storageKey].orEmpty().isNotEmpty()
                        val observances = CalendarFestivities.on(date, options)
                        val holiday = observances.any { it.kind == com.example.domain.FestivityKind.HOLIDAY ||
                            it.kind == com.example.domain.FestivityKind.PROJECTED_HOLIDAY }
                        withStyle(SpanStyle(color = calendarDateColor(dark, holiday, observances.isNotEmpty()),
                            fontWeight = if (isToday || hasNotes || observances.isNotEmpty()) FontWeight.Bold else FontWeight.Normal)) {
                            append(day.toString().padStart(2, ' '))
                        }
                    }
                }
            }
        }
    }
    val selected = year == state.displayYear && month == state.displayMonth
    Surface(modifier = modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onOpen)
        .semantics { contentDescription = "$name $year, $count eventos" }
        .testTag("calendar_year_month_$month"),
        color = scheme.surface, shape = MaterialTheme.shapes.medium,
        border = instrumentSurfaceBorder(emphasized = selected)) {
        Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(grid, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 17.sp,
                color = scheme.onSurfaceVariant, modifier = Modifier.clearAndSetSemantics {})
            Text("$count eventos", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        }
    }
}
