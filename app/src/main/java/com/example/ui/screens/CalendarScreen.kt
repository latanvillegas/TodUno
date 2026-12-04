package com.example.ui.screens

import com.example.domain.AgendaPolicy
import com.example.ui.components.AnnualCalendarOverview
import com.example.ui.components.CalendarAgendaEntry
import com.example.ui.components.calendarAgendaOrder
import com.example.ui.components.calendarWeekItems
import com.example.ui.components.calendarWeekDates
import com.example.ui.components.calendarStep
import com.example.ui.components.CalendarPeriodHeader
import com.example.ui.components.CalendarModeSelector
import com.example.ui.components.rememberCalendarViewMode
import com.example.ui.components.CalendarViewMode
import androidx.compose.runtime.LaunchedEffect
import com.example.ui.theme.LocalAppDarkTheme
import androidx.compose.ui.graphics.lerp
import com.example.ui.components.instrumentSurfaceBorder
import com.example.ui.components.instrumentSurfaceBrush
import com.example.ui.components.ReferenceTabs
import androidx.compose.material3.LinearProgressIndicator
import com.example.ui.components.CosmicReferenceCard
import com.example.ui.components.mainPanelItem
import com.example.ui.components.sidePanelItem
import com.example.ui.components.focusableSidePanelItem
import com.example.ui.components.focusableMainPanelItem
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import com.example.ui.theme.LocalAppAnimations
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.components.PremiumDashboard
import com.example.ui.components.PremiumSectionHeader
import com.example.ui.components.fullWidthItem
import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import com.example.R
import com.example.data.BackupImportValidator
import com.example.domain.CalendarDayCell
import com.example.domain.LunarAstronomer
import com.example.domain.MajorPhaseMilestone
import com.example.domain.MoonPhaseType
import com.example.domain.SimpleDate
import com.example.notifications.SeleniaAlertManager
import com.example.ui.CalendarNote
import com.example.ui.SeleniaUiState
import com.example.ui.components.MonthYearPickerDialog
import com.example.ui.components.SeleniaVectorIcons
import com.example.ui.components.enterpriseCalendarColor
import com.example.ui.components.calendarCode
import com.example.ui.components.calendarLegendFraction
import com.example.ui.components.CalendarMoon3D
import com.example.ui.components.calendarGridMinWidth
import com.example.domain.LunarEclipseKind
import com.example.domain.SolarEclipseKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val NOTE_CATEGORIES = listOf("Personal", "Astronomía", "Siembra", "Cálculo")
private val QUICK_REMINDER_TIMES = listOf(
    8 to 0,
    9 to 0,
    12 to 0,
    18 to 0,
    20 to 0
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    uiState: SeleniaUiState,
    onSelectDate: (SimpleDate) -> Unit,
    onChangeMonth: (Int) -> Unit,
    onJumpToYearMonth: (Int, Int) -> Unit = { _, _ -> },
    onJumpToToday: () -> Unit,
    onAddNote: (String, String, Boolean, Int, Int) -> Unit,
    onUpdateNote: (SimpleDate, Long, String, String, Boolean, Int, Int) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteNote: (SimpleDate, Long) -> Unit,
    onExportBackupJson: ((String) -> Unit) -> Unit = {},
    onImportBackupJson: (String) -> Unit = {},
    onDismissBackupMessage: () -> Unit = {},
    modifier: Modifier = Modifier,
    onCreateRepetitions: ((SimpleDate, String, com.example.domain.AgendaRecurrence.Frequency, Int, (String) -> Unit) -> Unit)? = null,
    onChangeSeries: ((String, String?, (String) -> Unit) -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalAppHaptics.current
    val ioScope = rememberCoroutineScope()
    var referenceTab by rememberSaveable { mutableIntStateOf(0) }
    val (calendarMode, setCalendarMode) = rememberCalendarViewMode()
    val weekDates = remember(uiState.selectedDate) { calendarWeekDates(uiState.selectedDate) }
    val showMonth = calendarMode == CalendarViewMode.MONTH || calendarMode == CalendarViewMode.MONTH_AND_DAY
    val showDay = calendarMode == CalendarViewMode.DAY || calendarMode == CalendarViewMode.MONTH_AND_DAY
    var formDateKey by rememberSaveable { mutableStateOf(uiState.selectedDate.storageKey) }
    var showPhaseLegend by rememberSaveable { mutableStateOf(false) }

    var showMonthYearPicker by rememberSaveable { mutableStateOf(false) }
    var showAllNotesDialog by rememberSaveable { mutableStateOf(false) }
    var showReminderTimePicker by rememberSaveable { mutableStateOf(false) }

    var showAddNoteForm by rememberSaveable { mutableStateOf(false) }
    var editingNoteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var noteTitle by rememberSaveable { mutableStateOf("") }
    var noteCategory by rememberSaveable { mutableStateOf("Personal") }
    var noteReminder by rememberSaveable { mutableStateOf(false) }
    var noteReminderHour by rememberSaveable { mutableIntStateOf(9) }
    var noteReminderMinute by rememberSaveable { mutableIntStateOf(0) }
    var dragAccumulatedX by remember { mutableFloatStateOf(0f) }

    var pendingExportJson by remember { mutableStateOf<String?>(null) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        noteReminder = granted
    }

    val createBackupDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val jsonPayload = pendingExportJson
        pendingExportJson = null
        if (uri != null && jsonPayload != null) {
            ioScope.launch(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonPayload.toByteArray(Charsets.UTF_8))
                    }
                }
            }
        }
    }

    val openBackupDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            ioScope.launch(Dispatchers.IO) {
                val result = runCatching {
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: throw IllegalArgumentException("No se puede abrir el respaldo")
                    BackupImportValidator.readBounded(stream)
                }
                result.onSuccess { onImportBackupJson(it) }
                result.onFailure {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            context,
                            "No se pudo leer el JSON. Comprueba el archivo y el límite de 8 MiB.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    fun resetNoteForm() {
        editingNoteId = null
        noteTitle = ""
        noteCategory = "Personal"
        noteReminder = false
        noteReminderHour = 9
        noteReminderMinute = 0
        showAddNoteForm = false
    }

    // Do not allow an open editor to follow a selection to another date.
    LaunchedEffect(uiState.selectedDate) {
        if (formDateKey != uiState.selectedDate.storageKey) {
            resetNoteForm()
            formDateKey = uiState.selectedDate.storageKey
        }
    }

    fun openDay(date: SimpleDate) {
        onSelectDate(date)
        setCalendarMode(CalendarViewMode.DAY)
    }

    if (showMonthYearPicker) {
        MonthYearPickerDialog(
            initialYear = uiState.displayYear,
            initialMonth = uiState.displayMonth,
            onDismiss = { showMonthYearPicker = false },
            onConfirmYearMonth = { year, month ->
                showMonthYearPicker = false
                onJumpToYearMonth(year, month)
            }
        )
    }

    if (showReminderTimePicker) {
        ReminderTimePickerDialog(
            initialHour = noteReminderHour,
            initialMinute = noteReminderMinute,
            onDismiss = { showReminderTimePicker = false },
            onConfirm = { h, m ->
                noteReminderHour = h
                noteReminderMinute = m
                showReminderTimePicker = false
            }
        )
    }

    val allNotesChronological = remember(uiState.notesByDate) {
        uiState.notesByDate.values
            .flatten()
            .sortedWith(
                compareBy<CalendarNote>(
                    { it.date.toPackedKey() },
                    { it.reminderHour },
                    { it.reminderMinute },
                    { it.id }
                )
            )
    }

    if (showAllNotesDialog) {
        AllNotesSearchDialog(
            allNotes = allNotesChronological,
            onJumpToNoteDate = { targetDate ->
                showAllNotesDialog = false
                onSelectDate(targetDate)
            },
            onDeleteNote = onDeleteNote,
            onDismiss = { showAllNotesDialog = false }
        )
    }

    val selectedDayNotes = remember(uiState.notesByDate, uiState.selectedDate) {
        uiState.notesByDate[uiState.selectedDate.toStorageKey()].orEmpty()
    }
    val datesWithNotes = remember(uiState.notesByDate) {
        uiState.notesByDate.filterValues { it.isNotEmpty() }.keys
    }
    val weeks = remember(uiState.calendarCells) {
        uiState.calendarCells.chunked(7).filter { week -> week.any { it.isCurrentMonth } }
    }
    val monthTitle = "${LunarAstronomer.SPANISH_MONTHS[(uiState.displayMonth - 1).coerceIn(0, 11)]} ${uiState.displayYear}"

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        PremiumDashboard(tag = "calendar_screen_list", referencePanels = true) {
            fullWidthItem("calendar_heading") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PremiumSectionHeader(stringResource(R.string.premium_calendar_title), stringResource(R.string.premium_calendar_subtitle))
                    ReferenceTabs(listOf("Calendario", "Ciclo", "Eventos", "Notas", "Respaldo"),
                        referenceTab, "calendar_reference_tab") { referenceTab = it }
                    if (referenceTab == 0) CalendarModeSelector(calendarMode) { next ->
                        if ((next == CalendarViewMode.DAY || next == CalendarViewMode.WEEK) &&
                            (uiState.selectedDate.year != uiState.displayYear ||
                                uiState.selectedDate.month != uiState.displayMonth)) {
                            onJumpToYearMonth(uiState.displayYear, uiState.displayMonth)
                        }
                        setCalendarMode(next)
                    }
                }
            }
            if (referenceTab == 1) fullWidthItem("focused_cycle") { ReferenceCalendarCycle(uiState) }
            if (referenceTab == 0 && calendarMode in listOf(CalendarViewMode.DAY, CalendarViewMode.WEEK)) {
                fullWidthItem("day_week_period") {
                    val delta = if (calendarMode == CalendarViewMode.WEEK) 7 else 1
                    val title = if (calendarMode == CalendarViewMode.DAY) uiState.selectedDate.formatSpanishLong()
                        else weekDates.first().formatSpanishShort() + " – " + weekDates.last().formatSpanishShort()
                    val previous = calendarStep(uiState.selectedDate, -delta)
                    val next = calendarStep(uiState.selectedDate, delta)
                    CalendarPeriodHeader(title, previous != uiState.selectedDate, next != uiState.selectedDate,
                        { onSelectDate(previous) }, { onSelectDate(next) }, onJumpToToday)
                }
            }
            if (referenceTab == 0 && calendarMode == CalendarViewMode.WEEK) {
                calendarWeekItems(weekDates, uiState, ::openDay)
            }
            if (referenceTab == 0 && calendarMode == CalendarViewMode.YEAR) {
                fullWidthItem("year_period") {
                    CalendarPeriodHeader(uiState.displayYear.toString(),
                        uiState.displayYear > AgendaPolicy.MIN_YEAR, uiState.displayYear < AgendaPolicy.MAX_YEAR,
                        { onChangeMonth(-12) }, { onChangeMonth(12) }, onJumpToToday)
                }
                fullWidthItem("year_overview") {
                    AnnualCalendarOverview(uiState.displayYear, uiState) { month ->
                        onJumpToYearMonth(uiState.displayYear, month)
                        setCalendarMode(CalendarViewMode.MONTH)
                    }
                }
            }
            if (referenceTab == 0 && calendarMode == CalendarViewMode.AGENDA) {
                val ordered = calendarAgendaOrder(allNotesChronological)
                if (ordered.isEmpty()) fullWidthItem("empty_agenda") {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No hay eventos registrados", style = MaterialTheme.typography.titleMedium)
                        FilledTonalButton(onClick = { openDay(uiState.today) }) { Text("Abrir hoy") }
                    }
                }
                ordered.forEachIndexed { index, note ->
                    fullWidthItem("agenda_entry_${note.date.storageKey}_${note.id}_$index") {
                        CalendarAgendaEntry(note, includeDate = true) { openDay(note.date) }
                    }
                }
            }
            // Monthly-only fills the whole available width; combined view retains the split.
            if (referenceTab == 0 && showMonth) focusableMainPanelItem("month_header_grid",
                focused = calendarMode == CalendarViewMode.MONTH) {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CosmicReferenceCard(
                    rgbHighlight = true,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                        .pointerInput(uiState.displayYear, uiState.displayMonth, hapticsEnabled) {
                                            detectHorizontalDragGestures(
                                                onDragStart = { dragAccumulatedX = 0f },
                                                onDragCancel = { dragAccumulatedX = 0f },
                                                onDragEnd = {
                                                    if (dragAccumulatedX > 90f) {
                                                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onChangeMonth(-1)
                                                    } else if (dragAccumulatedX < -90f) {
                                                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onChangeMonth(1)
                                                    }
                                                    dragAccumulatedX = 0f
                                                }
                                            ) { _, dragAmount ->
                                                dragAccumulatedX += dragAmount
                                            }
                                        },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onChangeMonth(-1) },
                                    modifier = Modifier.testTag("calendar_prev_month_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = stringResource(R.string.prev_month_desc),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(role = Role.Button) { showMonthYearPicker = true }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("calendar_month_year_picker_trigger")
                                ) {
                                    Text(
                                        text = "$monthTitle ▾",
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("calendar_month_title")
                                    )
                                    Text(
                                        text = "Toca para ir a Mes/Año",
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onChangeMonth(1) },
                                    modifier = Modifier.testTag("calendar_next_month_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = stringResource(R.string.next_month_desc),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            AssistChip(
                                onClick = onJumpToToday,
                                label = { Text(stringResource(R.string.today_button)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = SeleniaVectorIcons.Today,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("calendar_today_button")
                            )
                            if (calendarMode == CalendarViewMode.MONTH) {
                                val visibleSelection = uiState.selectedDate.takeIf {
                                    it.year == uiState.displayYear && it.month == uiState.displayMonth
                                } ?: SimpleDate(uiState.displayYear, uiState.displayMonth, 1)
                                FilledTonalButton(onClick = { openDay(visibleSelection) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("calendar_open_selected_day")) {
                                    Text("Abrir día · ${visibleSelection.formatSpanishShort()}")
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Keep all day targets at least 48 dp wide. Weekday headers
                        // share the scroll position and spacing of their day cells.
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val minimumWidth = calendarGridMinWidth(LocalDensity.current.fontScale).dp
                            val needsScroll = maxWidth < minimumWidth
                            val gridWidth = maxOf(maxWidth, minimumWidth)
                            val scrollState = rememberScrollState()
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (needsScroll) {
                                    Text("Desliza el calendario para ver todos los días.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(
                                    Modifier
                                        .then(if (needsScroll) Modifier.fillMaxWidth().horizontalScroll(scrollState) else Modifier)
                                        .width(gridWidth)
                                        .testTag("calendar_month_grid"),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        LunarAstronomer.SPANISH_WEEKDAYS_SHORT.forEach { dayLabel ->
                                            Text(dayLabel, style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.secondary,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.weight(1f))
                                        }
                                    }
                                    weeks.forEach { weekCells ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            weekCells.forEach { cell ->
                                                CalendarDayCellItem(
                                                    cell = cell,
                                                    isSelected = cell.date == uiState.selectedDate,
                                                    isNorthernHemisphere = uiState.isNorthernHemisphere,
                                                    hasNotes = cell.date.storageKey in datesWithNotes,
                                                    onClick = { onSelectDate(cell.date) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Eight-phase legend uses the same geometry and colors as the day cells.
                TextButton(onClick = { showPhaseLegend = !showPhaseLegend }) {
                    Text(if (showPhaseLegend) "Ocultar leyenda lunar" else "Leyenda lunar")
                }
                if (showPhaseLegend) CosmicReferenceCard(Modifier.fillMaxWidth().testTag("calendar_phase_legend")) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Fases lunares", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MoonPhaseType.entries.forEach { phase ->
                                CalendarPhaseLegendBadge(phaseType = phase,
                                    isNorthernHemisphere = uiState.isNorthernHemisphere)
                            }
                        }
                        Text("E: eclipse · S: superluna · punto: nota",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Colores ilustrativos; no representan el color físico de la Luna.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
              }
            }

            // 3. Personal Notes & Agenda for Selected Day (Create, Edit, Custom HH:mm Reminder & Search All)
            if (referenceTab == 3 && onChangeSeries != null) fullWidthItem("agenda_series") {
                com.example.ui.components.AgendaSeriesPanel(uiState.notesByDate, onChangeSeries)
            }
            if (referenceTab == 3 && onCreateRepetitions != null) fullWidthItem("agenda_repetitions") {
                com.example.ui.components.AgendaRepetitionPanel(uiState.selectedDate, onCreateRepetitions)
            }
            if (referenceTab == 3) fullWidthItem("focused_date_summary") { ReferenceSelectedDate(uiState, onJumpToToday) }
            if ((referenceTab == 0 && showDay) || referenceTab == 3) focusableSidePanelItem("notes_card",
                focused = referenceTab == 3 || calendarMode == CalendarViewMode.DAY) {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (referenceTab == 0) ReferenceSelectedDate(uiState, onJumpToToday)
                CosmicReferenceCard(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column {
                                Text(
                                    text = "Notas y Eventos del Día",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = uiState.selectedDate.formatSpanishShort(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AssistChip(
                                    onClick = { showAllNotesDialog = true },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = SeleniaVectorIcons.EventNote,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        val countSuffix = if (allNotesChronological.isNotEmpty()) {
                                            " (${allNotesChronological.size})"
                                        } else {
                                            ""
                                        }
                                        Text("${stringResource(R.string.all_notes_button)}$countSuffix")
                                    },
                                    modifier = Modifier.testTag("open_all_notes_button")
                                )
                                FilledTonalButton(
                                    onClick = {
                                        if (showAddNoteForm) {
                                            resetNoteForm()
                                        } else {
                                            showAddNoteForm = true
                                        }
                                    },
                                    modifier = Modifier.testTag("toggle_add_note_button")
                                ) {
                                    Icon(
                                        imageVector = if (showAddNoteForm) Icons.Default.Close else Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (showAddNoteForm) "Cerrar" else "Nueva")
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showAddNoteForm,
                            enter = if (LocalAppAnimations.current) fadeIn() + expandVertically() else EnterTransition.None,
                            exit = if (LocalAppAnimations.current) fadeOut() + shrinkVertically() else ExitTransition.None
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            ) {
                                OutlinedTextField(
                                    value = noteTitle,
                                    onValueChange = { noteTitle = it },
                                    label = {
                                        Text(
                                            if (editingNoteId != null) {
                                                "Editar nota seleccionada"
                                            } else {
                                                "Descripción del evento o nota lunar"
                                            }
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("calendar_note_input")
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    NOTE_CATEGORIES.forEach { cat ->
                                        FilterChip(
                                            selected = noteCategory == cat,
                                            onClick = { noteCategory = cat },
                                            label = { Text(cat) }
                                        )
                                    }
                                    FilterChip(
                                        selected = noteReminder,
                                        onClick = {
                                            if (!noteReminder) {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                    !SeleniaAlertManager.hasNotificationPermission(context)
                                                ) {
                                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    noteReminder = true
                                                }
                                            } else {
                                                noteReminder = false
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Notifications,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = {
                                            val formattedTime = "%02d:%02d".format(
                                                Locale.US,
                                                noteReminderHour,
                                                noteReminderMinute
                                            )
                                            Text(
                                                if (noteReminder) {
                                                    "Aviso $formattedTime"
                                                } else {
                                                    stringResource(R.string.note_reminder_toggle)
                                                }
                                            )
                                        },
                                        modifier = Modifier.testTag("note_reminder_chip")
                                    )
                                    if (noteReminder) {
                                        AssistChip(
                                            onClick = { showReminderTimePicker = true },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = SeleniaVectorIcons.AccessTime,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    "%02d:%02d ▾".format(
                                                        Locale.US,
                                                        noteReminderHour,
                                                        noteReminderMinute
                                                    )
                                                )
                                            },
                                            modifier = Modifier.testTag("note_reminder_time_chip")
                                        )
                                    }
                                }
                                if (noteReminder) {
                                    Text("Aviso aproximado: Android puede retrasarlo según el ahorro de energía.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (editingNoteId != null) {
                                        TextButton(onClick = { resetNoteForm() }) {
                                            Text(stringResource(R.string.dialog_cancel_button))
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            if (noteTitle.isNotBlank()) {
                                                val targetId = editingNoteId
                                                if (targetId != null) {
                                                    onUpdateNote(
                                                        uiState.selectedDate,
                                                        targetId,
                                                        noteTitle,
                                                        noteCategory,
                                                        noteReminder,
                                                        noteReminderHour,
                                                        noteReminderMinute
                                                    )
                                                } else {
                                                    onAddNote(
                                                        noteTitle,
                                                        noteCategory,
                                                        noteReminder,
                                                        noteReminderHour,
                                                        noteReminderMinute
                                                    )
                                                }
                                                resetNoteForm()
                                            }
                                        },
                                        modifier = Modifier.testTag("save_calendar_note_button")
                                    ) {
                                        Text(
                                            if (editingNoteId != null) {
                                                "Guardar cambios"
                                            } else {
                                                "Guardar en ${uiState.selectedDate.formatSpanishShort()}"
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedDayNotes.isEmpty()) {
                            Text(
                                text = "Sin notas registradas para este día. Pulsa «Nueva» para agendar recordatorios astronómicos o personales.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            selectedDayNotes.forEach { note ->
                                NoteItemRow(
                                    note = note,
                                    onEdit = {
                                        editingNoteId = note.id
                                        noteTitle = note.title
                                        noteCategory = note.category
                                        noteReminder = note.reminderEnabled
                                        noteReminderHour = note.reminderHour
                                        noteReminderMinute = note.reminderMinute
                                        showAddNoteForm = true
                                    },
                                    onDelete = { onDeleteNote(uiState.selectedDate, note.id) }
                                )
                            }
                        }
                    }
                }
              }
            }

            // 2. Month Major Lunar Milestones Strip
            if (referenceTab == 2 && uiState.monthMilestones.isNotEmpty()) {
                fullWidthItem("month_milestones") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.month_lunar_milestones),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("month_milestones_row")
                        ) {
                            items(
                                items = uiState.monthMilestones,
                                key = { it.date.toPackedKey() }
                            ) { milestone ->
                                MilestoneChipCard(
                                    milestone = milestone,
                                    isSelected = milestone.date == uiState.selectedDate,
                                    isNorthernHemisphere = uiState.isNorthernHemisphere,
                                    onClick = { onSelectDate(milestone.date) }
                                )
                            }
                        }
                    }
                }
            }

            if (referenceTab in 1..2) focusableMainPanelItem("calendar_upcoming_phases", focused = referenceTab == 1) {
                ReferenceCalendarPhases(uiState, onSelectDate)
            }
            if (referenceTab == 2) sidePanelItem("calendar_celestial_events") {
                ReferenceCalendarEvents(uiState, onSelectDate)
            }

            // 4. Zero-Permission Local JSON Backup & Restore (Storage Access Framework)
            if (referenceTab == 4) fullWidthItem("local_backup_card") {
                CosmicReferenceCard(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("local_backup_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.backup_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.backup_card_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        uiState.backupStatusMessage?.let { statusMsg ->
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = statusMsg,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = onDismissBackupMessage) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Cerrar aviso",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onExportBackupJson { json ->
                                        pendingExportJson = json
                                        val stamp = uiState.today.toStorageKey()
                                        createBackupDocumentLauncher.launch("TodUno-respaldo-$stamp.json")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_backup_button")
                            ) {
                                Icon(
                                    imageVector = SeleniaVectorIcons.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.backup_export_button))
                            }

                            FilledTonalButton(
                                onClick = {
                                    openBackupDocumentLauncher.launch(
                                        arrayOf("application/json", "text/plain", "*/*")
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("import_backup_button")
                            ) {
                                Icon(
                                    imageVector = SeleniaVectorIcons.UploadFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.backup_import_button))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferenceCalendarCycle(state: SeleniaUiState) {
    val fraction = state.selectedDayLunarInfo.phaseFraction.toFloat().coerceIn(0f, 1f)
    CosmicReferenceCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.synodic_progress), style = MaterialTheme.typography.titleMedium)
            Text("%.1f%%".format(Locale.US, fraction * 100f), color = MaterialTheme.colorScheme.primary)
            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.secondaryContainer)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MoonPhaseType.entries.forEach { phase ->
                    CalendarMoon3D(phase, phase.calendarLegendFraction(), state.isNorthernHemisphere,
                        modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
private fun ReferenceCalendarPhases(state: SeleniaUiState, onSelect: (SimpleDate) -> Unit) {
    CosmicReferenceCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.upcoming_major_phases), style = MaterialTheme.typography.titleMedium)
            state.upcomingMajorPhases.forEach { phase ->
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onSelect(phase.date) }) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        CalendarMoon3D(phase.phaseType, phase.phaseType.calendarLegendFraction(),
                            state.isNorthernHemisphere, modifier = Modifier.size(32.dp))
                        Column(Modifier.weight(1f)) {
                            Text(phase.phaseType.spanishName, style = MaterialTheme.typography.titleSmall)
                            Text(phase.date.formatSpanishLong(), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferenceCalendarEvents(state: SeleniaUiState, onSelect: (SimpleDate) -> Unit) {
    CosmicReferenceCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.upcoming_eclipses_supermoons), style = MaterialTheme.typography.titleMedium)
            if (state.upcomingCelestialEvents.isEmpty()) {
                Text(stringResource(R.string.reference_no_events), style = MaterialTheme.typography.bodySmall)
            }
            state.upcomingCelestialEvents.take(4).forEach { event ->
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onSelect(event.date) }) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(event.title, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
                        Text(event.date.formatSpanishLong(), style = MaterialTheme.typography.bodySmall)
                        Text(event.subtitle, style = MaterialTheme.typography.bodySmall)
                        Text(event.visibilityRegion, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferenceSelectedDate(uiState: SeleniaUiState, onToday: () -> Unit) {
    val info = uiState.selectedDayLunarInfo
    CosmicReferenceCard(Modifier.fillMaxWidth().testTag("calendar_selected_date_summary"), rgbHighlight = true) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.reference_selected_date), style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = onToday) { Text(stringResource(R.string.reference_today)) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(72.dp)) {
                    CalendarMoon3D(info.phaseType, info.phaseFraction, uiState.isNorthernHemisphere,
                        illuminationPercent = info.illuminationPercent)
                }
                Column(Modifier.weight(1f)) {
                    Text(info.phaseType.spanishName, style = MaterialTheme.typography.titleMedium)
                    Text(uiState.selectedDate.formatSpanishLong(), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val metrics = listOf(
                stringResource(R.string.lunar_illumination_label) to "%.1f%%".format(Locale.US, info.illuminationPercent),
                stringResource(R.string.lunar_age_label) to "%.2f d".format(Locale.US, info.lunarAgeDays),
                stringResource(R.string.distance_earth_moon) to "${info.distanceKm} km",
                stringResource(R.string.angular_diameter_label) to "%.1f′".format(Locale.US, info.angularDiameterArcmin),
                stringResource(R.string.zodiac_constellation) to info.zodiacSign,
                stringResource(R.string.ecliptic_latitude_label) to "%+.2f°".format(Locale.US, info.eclipticLatitudeDeg)
            )
            metrics.forEach { (label, value) ->
                Surface(color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.small, border = instrumentSurfaceBorder()) {
                    Row(Modifier.fillMaxWidth().background(instrumentSurfaceBrush()).padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Text(value, color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var hourText by rememberSaveable { mutableStateOf("%02d".format(Locale.US, initialHour.coerceIn(0, 23))) }
    var minuteText by rememberSaveable { mutableStateOf("%02d".format(Locale.US, initialMinute.coerceIn(0, 59))) }

    val parsedHour = hourText.toIntOrNull()?.coerceIn(0, 23) ?: 9
    val parsedMinute = minuteText.toIntOrNull()?.coerceIn(0, 59) ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.note_reminder_time_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(2)
                            hourText = digits
                        },
                        label = { Text("Hora (0-23)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reminder_hour_input")
                    )
                    Text(
                        text = ":",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(2)
                            minuteText = digits
                        },
                        label = { Text("Min (0-59)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reminder_minute_input")
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUICK_REMINDER_TIMES.forEach { (h, m) ->
                        val label = "%02d:%02d".format(Locale.US, h, m)
                        FilterChip(
                            selected = parsedHour == h && parsedMinute == m,
                            onClick = {
                                hourText = "%02d".format(Locale.US, h)
                                minuteText = "%02d".format(Locale.US, m)
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel_button))
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(parsedHour, parsedMinute) },
                modifier = Modifier.testTag("confirm_reminder_time_button")
            ) {
                Text(stringResource(R.string.dialog_done_button))
            }
        }
    )
}

@Composable
private fun AllNotesSearchDialog(
    allNotes: List<CalendarNote>,
    onJumpToNoteDate: (SimpleDate) -> Unit,
    onDeleteNote: (SimpleDate, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val filteredNotes = remember(allNotes, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) {
            allNotes
        } else {
            allNotes.filter { note ->
                note.title.lowercase(Locale.ROOT).contains(q) ||
                    note.category.lowercase(Locale.ROOT).contains(q) ||
                    note.date.formatSpanishShort().lowercase(Locale.ROOT).contains(q) ||
                    note.date.storageKey.contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.all_notes_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null
                        )
                    },
                    placeholder = {
                        Text(stringResource(R.string.search_notes_placeholder))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_notes_input")
                )

                if (filteredNotes.isEmpty()) {
                    Text(
                        text = stringResource(R.string.all_notes_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .testTag("all_notes_dialog_list")
                    ) {
                        items(filteredNotes, key = { it.id }) { note ->
                            Surface(
                                onClick = { onJumpToNoteDate(note.date) },
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("all_notes_item_${note.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = note.date.formatSpanishShort(),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "• ${note.category}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            if (note.reminderEnabled) {
                                                Text(
                                                    text = "🔔 ${note.formattedReminderTime()}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = note.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteNote(note.date, note.id) }
                                    ) {
                                        Icon(
                                            imageVector = SeleniaVectorIcons.DeleteOutline,
                                            contentDescription = stringResource(R.string.delete_note_desc),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("all_notes_dialog_done")
            ) {
                Text(stringResource(R.string.dialog_done_button))
            }
        }
    )
}

@Composable
private fun CalendarPhaseLegendBadge(
    phaseType: MoonPhaseType,
    isNorthernHemisphere: Boolean
) {
    Row(
        modifier = Modifier.testTag("calendar_legend_" + phaseType.name),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        CalendarMoon3D(phaseType, phaseType.calendarLegendFraction(), isNorthernHemisphere,
            modifier = Modifier.size(24.dp))
        Text(
            text = phaseType.calendarCode() + " · " + phaseType.shortLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CalendarDayCellItem(
    cell: CalendarDayCell,
    isSelected: Boolean,
    isNorthernHemisphere: Boolean,
    hasNotes: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val info = cell.lunarInfo
    val effectiveCellMoonColor = info.phaseType.enterpriseCalendarColor()
    val hasEclipse = info.lunarEclipseKind != LunarEclipseKind.NONE ||
        info.solarEclipseKind != SolarEclipseKind.NONE
    val hasSupermoon = info.isSupermoon
    val selection = isSelected || cell.isToday

    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        cell.isToday -> MaterialTheme.colorScheme.secondary
        (info.isExactMajorPhaseDay || hasEclipse || hasSupermoon) && cell.isCurrentMonth ->
            effectiveCellMoonColor.copy(alpha = 0.85f)
        cell.isCurrentMonth -> effectiveCellMoonColor.copy(alpha = 0.24f)
        else -> Color.Transparent
    }

    val dark = LocalAppDarkTheme.current
    val special = (info.isExactMajorPhaseDay || hasEclipse || hasSupermoon) && cell.isCurrentMonth
    val scheme = MaterialTheme.colorScheme
    val containerColor = when {
        isSelected -> scheme.primaryContainer
        cell.isToday -> scheme.secondaryContainer
        special -> lerp(scheme.surface, effectiveCellMoonColor, if (dark) .14f else .08f)
        cell.isCurrentMonth -> scheme.surface
        else -> scheme.background
    }
    val cellAccent = if (isSelected) scheme.primary else if (cell.isToday) scheme.secondary else effectiveCellMoonColor
    val cellBrush = instrumentSurfaceBrush(base = containerColor, accent = cellAccent,
        emphasized = selection || special)

    val textAlpha = if (cell.isCurrentMonth) 1f else 0.85f
    val dayDescription = buildList {
        add(cell.date.formatSpanishLong())
        add(info.phaseType.spanishName)
        add("%.1f%% de iluminación".format(Locale.US, info.illuminationPercent))
        if (hasSupermoon) add("Superluna")
        if (info.lunarEclipseKind != LunarEclipseKind.NONE) add("Eclipse lunar")
        if (info.solarEclipseKind != SolarEclipseKind.NONE) add("Eclipse solar")
        if (cell.isToday) add(stringResource(R.string.calendar_a11y_today))
        if (hasNotes) add(stringResource(R.string.calendar_a11y_has_notes))
        if (!cell.isCurrentMonth) add(stringResource(R.string.calendar_a11y_other_month))
    }.joinToString(", ")

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .then(if (cell.isCurrentMonth || selection) Modifier.background(cellBrush) else Modifier)
            .border(
                width = if (isSelected || cell.isToday) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .selectable(selected = isSelected, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = dayDescription }
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag("calendar_day_${cell.date.toStorageKey()}")
    ) {
        Text(
            text = cell.date.day.toString(),
            modifier = Modifier.clearAndSetSemantics {},
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected || cell.isToday || cell.lunarInfo.isExactMajorPhaseDay) FontWeight.Bold else FontWeight.Medium,
            color = (if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                .copy(alpha = textAlpha)
        )

        Spacer(modifier = Modifier.height(2.dp))

        Box(Modifier.fillMaxWidth().height(24.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(if (info.isExactMajorPhaseDay || isSelected) 24.dp else 20.dp)) {
                CalendarMoon3D(info.phaseType, info.phaseFraction, isNorthernHemisphere,
                    illuminationPercent = info.illuminationPercent)
            }
        }
        Text(info.phaseType.calendarCode(), style = MaterialTheme.typography.labelSmall,
            maxLines = 1, overflow = TextOverflow.Clip,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.clearAndSetSemantics {})
        if (hasEclipse || hasSupermoon || hasNotes) Row(Modifier.heightIn(min = 12.dp).clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            if (hasEclipse) Text("E", style = MaterialTheme.typography.labelSmall, maxLines = 1)
            if (hasSupermoon) Text("S", style = MaterialTheme.typography.labelSmall, maxLines = 1)
            if (hasNotes) Box(Modifier.size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary))
        }
    }
}

@Composable
private fun MilestoneChipCard(
    milestone: MajorPhaseMilestone,
    isSelected: Boolean,
    isNorthernHemisphere: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.testTag("milestone_${milestone.date.toStorageKey()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalendarMoon3D(milestone.phaseType, milestone.phaseType.calendarLegendFraction(),
                isNorthernHemisphere, modifier = Modifier.size(32.dp))
            Column {
                Text(
                    text = milestone.phaseType.spanishName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${milestone.date.formatSpanishShort()} • ${milestone.illuminationPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun NoteItemRow(
    note: CalendarNote,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = note.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (note.reminderEnabled) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Recordatorio activo",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = note.formattedReminderTime(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                note.eventStart?.let { start ->
                    Text(start.take(2) + ":" + start.substring(2,4) +
                        (note.eventEnd?.let { "–" + it.take(2) + ":" + it.substring(2,4) } ?: "") +
                        " · " + (note.eventZone ?: "Hora flotante"), style = MaterialTheme.typography.labelSmall)
                }
                if (note.seriesId != null) Text("Serie", style = MaterialTheme.typography.labelSmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_note_${note.id}")
                ) {
                    Icon(
                        imageVector = SeleniaVectorIcons.Edit,
                        contentDescription = stringResource(R.string.edit_note_desc),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_note_${note.id}")
                ) {
                    Icon(
                        imageVector = SeleniaVectorIcons.DeleteOutline,
                        contentDescription = stringResource(R.string.delete_note_desc),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
