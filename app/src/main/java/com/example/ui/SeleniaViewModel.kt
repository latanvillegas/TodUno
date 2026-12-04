package com.example.ui

import com.example.domain.AppearanceMode
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.SeleniaPersistedSettings
import com.example.data.SeleniaRepository
import com.example.domain.CalculationRecord
import com.example.domain.CalendarDayCell
import com.example.domain.CelestialEvent
import com.example.domain.LunarAstronomer
import com.example.domain.LunarDayInfo
import com.example.domain.MajorPhaseMilestone
import com.example.domain.ScientificCalculatorEngine
import com.example.domain.SimpleDate
import com.example.notifications.SeleniaAlertManager
import com.example.widget.SeleniaMoonWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

enum class AppDestination {
    CALENDAR,
    MOON_OBSERVATORY,
    CLOCK,
    CALCULATOR
}

enum class ClockSubTab {
    WORLD_CLOCK,
    STOPWATCH,
    TIMER
}

@Immutable
data class CalendarNote(
    val id: Long,
    val date: SimpleDate,
    val title: String,
    val category: String,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val eventStart: String? = null,
    val eventEnd: String? = null,
    val eventZone: String? = null,
    val seriesId: String? = null,
    val externalUid: String? = null
) {
    fun formattedReminderTime(): String =
        "%02d:%02d".format(Locale.US, reminderHour.coerceIn(0, 23), reminderMinute.coerceIn(0, 59))
}

@Immutable
data class StopwatchLap(
    val lapNumber: Int,
    val lapDurationMs: Long,
    val totalElapsedMs: Long
)

/**
 * Returns monotonic milliseconds immune to NTP/manual wall-clock changes.
 * Falls back cleanly to JVM [System.nanoTime] in local unit tests where Android's
 * stubbed [SystemClock.elapsedRealtime] returns 0L.
 */
internal fun currentMonotonicMs(): Long {
    val elapsed = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(0L)
    return if (elapsed > 0L) elapsed else (System.nanoTime() / 1_000_000L)
}

@Immutable
data class SeleniaUiState(
    val currentDestination: AppDestination = AppDestination.CALENDAR,
    val today: SimpleDate = LunarAstronomer.today(),
    val selectedDate: SimpleDate = LunarAstronomer.today(),
    val displayYear: Int = LunarAstronomer.today().year,
    val displayMonth: Int = LunarAstronomer.today().month,
    val isNorthernHemisphere: Boolean = true,
    val lunarAlertsEnabled: Boolean = false,
    val calendarCells: List<CalendarDayCell> = emptyList(),
    val monthMilestones: List<MajorPhaseMilestone> = emptyList(),
    val selectedDayLunarInfo: LunarDayInfo = LunarAstronomer.getLunarInfo(LunarAstronomer.today()),
    val upcomingMajorPhases: List<MajorPhaseMilestone> = emptyList(),
    val upcomingCelestialEvents: List<CelestialEvent> = emptyList(),
    val notesByDate: Map<String, List<CalendarNote>> = emptyMap(),
    val backupStatusMessage: String? = null,

    // Clock & World Cities State
    val clockSubTab: ClockSubTab = ClockSubTab.WORLD_CLOCK,
    val is24HourFormat: Boolean = true,
    val selectedWorldCityIds: List<String> = emptyList(),
    val watchDialPresetName: String = SeleniaPersistedSettings.DEFAULT_WATCH_DIAL_PRESET,
    val timeZoneRevision: Int = 0,

    // Persistent Monotonic Stopwatch State (0 background ticks when off-screen!)
    val stopwatchRunning: Boolean = false,
    val stopwatchAccumulatedMs: Long = 0L,
    val stopwatchLastStartMonoMs: Long = 0L,
    val stopwatchLaps: List<StopwatchLap> = emptyList(),

    // Persistent Monotonic Timer State (0 background ticks when off-screen!)
    val timerTotalSeconds: Int = 300,
    val timerRemainingPausedMs: Long = 300_000L,
    val timerEndTargetMonoMs: Long = 0L,
    val timerRunning: Boolean = false,
    val timerFinishedAlert: Boolean = false,

    // Calculator State
    val isRadiansMode: Boolean = false,
    val isInverseTrigMode: Boolean = false,
    val expression: String = "",
    val liveResultPreview: String = "0",
    val lastAnswer: String = "0",
    val scientificMemory: Double = 0.0,
    val calculationHistory: List<CalculationRecord> = emptyList(),
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val animationsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
) {
    fun computeStopwatchElapsedMs(nowMonoMs: Long = currentMonotonicMs()): Long {
        return if (stopwatchRunning) {
            stopwatchAccumulatedMs + (nowMonoMs - stopwatchLastStartMonoMs).coerceAtLeast(0L)
        } else {
            stopwatchAccumulatedMs
        }
    }

    fun computeTimerRemainingMs(nowMonoMs: Long = currentMonotonicMs()): Long {
        return if (timerRunning) {
            (timerEndTargetMonoMs - nowMonoMs).coerceAtLeast(0L)
        } else {
            timerRemainingPausedMs
        }
    }
}

class SeleniaViewModel(
    private val repository: SeleniaRepository? = null,
    appContext: Context? = null,
    // In-memory preview/host tests may run synchronously; the real app uses Default.
    private val calendarDispatcher: CoroutineDispatcher? = if (repository == null) null else Dispatchers.Default
) : ViewModel() {

    private val appContext: Context? = appContext?.applicationContext
    private val idCounter = AtomicLong(System.currentTimeMillis())
    private var hasHydratedClockState = false
    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<SeleniaUiState> = _uiState.asStateFlow()
    private var calendarNavigationJob: Job? = null
    private data class CalendarRequest(val target: CalendarNavigationTarget, val today: SimpleDate)
    private var requestedCalendar: CalendarRequest? = null

    init {
        if (repository != null) {
            viewModelScope.launch {
                repository.notesByDateFlow.collect { persistedNotes ->
                    _uiState.update { it.copy(notesByDate = persistedNotes) }
                }
            }
            viewModelScope.launch {
                repository.calculationHistoryFlow.collect { history ->
                    _uiState.update { current ->
                        current.copy(
                            calculationHistory = history,
                            lastAnswer = history.firstOrNull()?.result ?: current.lastAnswer
                        )
                    }
                }
            }
            viewModelScope.launch {
                repository.settingsFlow.collect { settings ->
                    val shouldHydrateClock = !hasHydratedClockState
                    hasHydratedClockState = true
                    var expiredPersistedTimerSec: Int? = null
                    var activePersistedTimerRemainingMs: Long? = null

                    _uiState.update { current ->
                        val preview = if (current.expression.isBlank()) {
                            current.liveResultPreview
                        } else {
                            ScientificCalculatorEngine.evaluateFormatted(current.expression, settings.isRadiansMode)
                                .getOrDefault(current.liveResultPreview)
                        }

                        var next = current.copy(
                            appearanceMode = settings.appearanceMode,
                            animationsEnabled = settings.animationsEnabled,
                            hapticsEnabled = settings.hapticsEnabled,
                            scientificMemory = settings.scientificMemory,
                            isNorthernHemisphere = settings.isNorthernHemisphere,
                            is24HourFormat = settings.is24HourFormat,
                            isRadiansMode = settings.isRadiansMode,
                            lunarAlertsEnabled = settings.lunarAlertsEnabled,
                            selectedWorldCityIds = settings.selectedWorldCityIds,
                            watchDialPresetName = settings.watchDialPresetName,
                            liveResultPreview = preview
                        )

                        if (shouldHydrateClock) {
                            val nowWall = System.currentTimeMillis()
                            val nowMono = currentMonotonicMs()

                            val hydratedSwAccumulated = if (
                                settings.stopwatchRunning && settings.stopwatchStartWallEpochMs > 0L
                            ) {
                                settings.stopwatchAccumulatedMs +
                                    (nowWall - settings.stopwatchStartWallEpochMs).coerceAtLeast(0L)
                            } else {
                                settings.stopwatchAccumulatedMs
                            }
                            val hydratedSwStartMono = if (settings.stopwatchRunning) nowMono else 0L

                            var hydratedTimerRunning = false
                            var hydratedTimerPausedMs = settings.timerRemainingPausedMs
                            var hydratedTimerEndMono = 0L
                            var hydratedTimerFinished = false

                            if (settings.timerRunning && settings.timerEndWallEpochMs > 0L) {
                                val remainingMs = (settings.timerEndWallEpochMs - nowWall)
                                    .coerceAtMost(SeleniaRepository.MAX_TIMER_SECONDS * 1000L)
                                if (remainingMs > 0L) {
                                    hydratedTimerRunning = true
                                    hydratedTimerPausedMs = remainingMs
                                    hydratedTimerEndMono = nowMono + remainingMs
                                    activePersistedTimerRemainingMs = remainingMs
                                } else {
                                    hydratedTimerRunning = false
                                    hydratedTimerPausedMs = 0L
                                    hydratedTimerFinished = true
                                    expiredPersistedTimerSec = settings.timerTotalSeconds
                                }
                            }

                            next = next.copy(
                                stopwatchRunning = settings.stopwatchRunning,
                                stopwatchAccumulatedMs = hydratedSwAccumulated,
                                stopwatchLastStartMonoMs = hydratedSwStartMono,
                                stopwatchLaps = settings.stopwatchLaps,
                                timerTotalSeconds = settings.timerTotalSeconds,
                                timerRunning = hydratedTimerRunning,
                                timerRemainingPausedMs = hydratedTimerPausedMs,
                                timerEndTargetMonoMs = hydratedTimerEndMono,
                                timerFinishedAlert = hydratedTimerFinished
                            )
                        } else if (!next.timerRunning && next.timerTotalSeconds != settings.timerTotalSeconds) {
                            next = next.copy(
                                timerTotalSeconds = settings.timerTotalSeconds,
                                timerRemainingPausedMs = settings.timerRemainingPausedMs
                            )
                        }
                        next
                    }

                    expiredPersistedTimerSec?.let { totalSec ->
                        repository.saveTimerSnapshot(
                            totalSeconds = totalSec,
                            running = false,
                            remainingPausedMs = 0L,
                            endWallEpochMs = 0L
                        )
                    }
                    val activeRem = activePersistedTimerRemainingMs
                    if (activeRem != null && this@SeleniaViewModel.appContext != null) {
                        SeleniaAlertManager.scheduleBackgroundTimerAlert(
                            context = this@SeleniaViewModel.appContext,
                            remainingDurationMs = activeRem,
                            totalSeconds = settings.timerTotalSeconds
                        )
                    }
                }
            }
        }
    }

    private fun createInitialState(): SeleniaUiState {
        val today = LunarAstronomer.today()
        val cells = LunarAstronomer.getMonthGrid(today.year, today.month, today)
        val milestones = LunarAstronomer.getMonthMajorMilestones(today.year, today.month)
        val lunarInfo = LunarAstronomer.getLunarInfo(today)
        val upcoming = LunarAstronomer.getUpcomingMajorPhases(today, count = 4)
        val celestialEvents = LunarAstronomer.getUpcomingCelestialEvents(today, count = 6)

        return SeleniaUiState(
            today = today,
            selectedDate = today,
            displayYear = today.year,
            displayMonth = today.month,
            calendarCells = cells,
            monthMilestones = milestones,
            selectedDayLunarInfo = lunarInfo,
            upcomingMajorPhases = upcoming,
            upcomingCelestialEvents = celestialEvents,
            notesByDate = emptyMap(),
            calculationHistory = emptyList(),
            lastAnswer = "0"
        )
    }

    /**
     * Called on Activity ON_RESUME:
     * 1. Detects midnight calendar rollover if the app remained in memory overnight.
     * 2. Reconciles timer completion if a background countdown finished while stopped.
     */
    fun onAppResumed() {
        val currentToday = LunarAstronomer.today()
        val nowMono = currentMonotonicMs()
        val dayChanged = refreshCalendarDate(currentToday)
        var timerCompletedWhileStopped = false
        var completedTimerSec = 300

        _uiState.update { current ->
            var next = current
            if (next.timerRunning && nowMono >= next.timerEndTargetMonoMs) {
                timerCompletedWhileStopped = true
                completedTimerSec = next.timerTotalSeconds
                next = next.copy(
                    timerRunning = false,
                    timerRemainingPausedMs = 0L,
                    timerFinishedAlert = true
                )
            }
            next
        }

        if (dayChanged) {
            appContext?.let { ctx ->
                viewModelScope.launch(Dispatchers.Default) {
                    SeleniaMoonWidgetProvider.refreshAllWidgets(
                        context = ctx,
                        isNorthernHemisphereOverride = _uiState.value.isNorthernHemisphere
                    )
                }
            }
        }
        if (timerCompletedWhileStopped && repository != null) {
            viewModelScope.launch {
                repository.saveTimerSnapshot(
                    totalSeconds = completedTimerSec,
                    running = false,
                    remainingPausedMs = 0L,
                    endWallEpochMs = 0L
                )
            }
        }
    }

    /**
     * Triggered dynamically when the OS broadcasts ACTION_TIMEZONE_CHANGED, ACTION_TIME_CHANGED,
     * or ACTION_DATE_CHANGED while the app is open.
     */
    fun onSystemTimeOrZoneChanged() {
        _uiState.update { it.copy(timeZoneRevision = it.timeZoneRevision + 1) }
        onAppResumed()
        val ctx = appContext
        if (ctx != null) {
            SeleniaMoonWidgetProvider.refreshAllWidgets(
                context = ctx,
                isNorthernHemisphereOverride = _uiState.value.isNorthernHemisphere
            )
            if (repository != null) {
                viewModelScope.launch {
                    if (_uiState.value.lunarAlertsEnabled) {
                        SeleniaAlertManager.syncUpcomingLunarPhaseAlerts(ctx, true)
                    }
                    repository.getReminderNotes().forEach { note ->
                        SeleniaAlertManager.scheduleNoteReminder(
                            context = ctx,
                            noteId = note.id,
                            date = note.date,
                            title = note.title,
                            category = note.category,
                            reminderHour = note.reminderHour,
                            reminderMinute = note.reminderMinute
                        )
                    }
                }
            }
        }
    }

    fun navigateTo(destination: AppDestination) {
        _uiState.update { current ->
            if (current.currentDestination == destination) current
            else current.copy(currentDestination = destination)
        }
    }

    fun selectClockSubTab(subTab: ClockSubTab) {
        _uiState.update { current ->
            if (current.clockSubTab == subTab) current
            else current.copy(clockSubTab = subTab)
        }
    }

    fun selectWatchDialPreset(presetName: String) {
        if (presetName.isBlank()) return
        _uiState.update { current ->
            if (current.watchDialPresetName == presetName) current
            else current.copy(watchDialPresetName = presetName)
        }
        if (repository != null) {
            viewModelScope.launch { repository.setWatchDialPresetName(presetName) }
        }
    }

    fun toggle24HourFormat() {
        val next = !_uiState.value.is24HourFormat
        _uiState.update { it.copy(is24HourFormat = next) }
        if (repository != null) {
            viewModelScope.launch { repository.set24HourFormat(next) }
        }
    }

    fun toggleWorldCity(timeZoneId: String) {
        if (timeZoneId.isBlank()) return
        var updatedIds: List<String> = emptyList()
        _uiState.update { current ->
            val next = if (timeZoneId in current.selectedWorldCityIds) {
                current.selectedWorldCityIds - timeZoneId
            } else {
                (current.selectedWorldCityIds + timeZoneId).distinct()
            }
            updatedIds = next
            current.copy(selectedWorldCityIds = next)
        }
        if (repository != null) {
            viewModelScope.launch { repository.setSelectedWorldCityIds(updatedIds) }
        }
    }

    // --- Stopwatch Actions (Monotonic in RAM + Persisted Across Process Death) ---

    private fun persistStopwatchState(state: SeleniaUiState, nowMono: Long) {
        val repo = repository ?: return
        val nowWall = System.currentTimeMillis()
        val startWall = if (state.stopwatchRunning) {
            val activeDelta = (nowMono - state.stopwatchLastStartMonoMs).coerceAtLeast(0L)
            (nowWall - activeDelta).coerceAtLeast(1L)
        } else {
            0L
        }
        viewModelScope.launch {
            repo.saveStopwatchSnapshot(
                running = state.stopwatchRunning,
                accumulatedMs = state.stopwatchAccumulatedMs,
                startWallEpochMs = startWall,
                laps = state.stopwatchLaps
            )
        }
    }

    fun toggleStopwatch() {
        val nowMono = currentMonotonicMs()
        lateinit var updated: SeleniaUiState
        _uiState.update { current ->
            val next = if (current.stopwatchRunning) {
                val total = current.stopwatchAccumulatedMs +
                    (nowMono - current.stopwatchLastStartMonoMs).coerceAtLeast(0L)
                current.copy(
                    stopwatchRunning = false,
                    stopwatchAccumulatedMs = total
                )
            } else {
                current.copy(
                    stopwatchRunning = true,
                    stopwatchLastStartMonoMs = nowMono
                )
            }
            updated = next
            next
        }
        persistStopwatchState(updated, nowMono)
    }

    fun lapStopwatch() {
        val nowMono = currentMonotonicMs()
        var updated: SeleniaUiState? = null
        _uiState.update { current ->
            val currentTotal = current.computeStopwatchElapsedMs(nowMono)
            if (currentTotal <= 0L) return@update current
            val previousTotal = current.stopwatchLaps.firstOrNull()?.totalElapsedMs ?: 0L
            val lapDiff = (currentTotal - previousTotal).coerceAtLeast(0L)
            val nextLapNumber = (current.stopwatchLaps.firstOrNull()?.lapNumber ?: 0) + 1
            val newLap = StopwatchLap(
                lapNumber = nextLapNumber,
                lapDurationMs = lapDiff,
                totalElapsedMs = currentTotal
            )
            val next = current.copy(
                stopwatchLaps = (listOf(newLap) + current.stopwatchLaps).take(200)
            )
            updated = next
            next
        }
        updated?.let { persistStopwatchState(it, nowMono) }
    }

    fun resetStopwatch() {
        val nowMono = currentMonotonicMs()
        lateinit var updated: SeleniaUiState
        _uiState.update { current ->
            val next = current.copy(
                stopwatchRunning = false,
                stopwatchAccumulatedMs = 0L,
                stopwatchLastStartMonoMs = 0L,
                stopwatchLaps = emptyList()
            )
            updated = next
            next
        }
        persistStopwatchState(updated, nowMono)
    }

    // --- Timer Actions (Monotonic in RAM + Persisted Across Process Death, up to 23:59:59) ---

    private fun persistTimerState(state: SeleniaUiState, nowMono: Long) {
        val repo = repository ?: return
        val nowWall = System.currentTimeMillis()
        val endWall = if (state.timerRunning) {
            val remaining = (state.timerEndTargetMonoMs - nowMono).coerceAtLeast(0L)
            nowWall + remaining
        } else {
            0L
        }
        viewModelScope.launch {
            repo.saveTimerSnapshot(
                totalSeconds = state.timerTotalSeconds,
                running = state.timerRunning,
                remainingPausedMs = state.timerRemainingPausedMs,
                endWallEpochMs = endWall
            )
        }
    }

    fun selectTimerPresetSeconds(seconds: Int) {
        val nowMono = currentMonotonicMs()
        val clamped = seconds.coerceIn(
            SeleniaRepository.MIN_TIMER_SECONDS,
            SeleniaRepository.MAX_TIMER_SECONDS
        )
        appContext?.let { SeleniaAlertManager.cancelBackgroundTimerAlert(it) }
        lateinit var updated: SeleniaUiState
        _uiState.update { current ->
            val next = current.copy(
                timerRunning = false,
                timerFinishedAlert = false,
                timerTotalSeconds = clamped,
                timerRemainingPausedMs = clamped * 1000L,
                timerEndTargetMonoMs = 0L
            )
            updated = next
            next
        }
        persistTimerState(updated, nowMono)
    }

    fun setCustomTimerDuration(hours: Int, minutes: Int, seconds: Int) {
        val total = (hours.coerceIn(0, 23) * 3600) +
            (minutes.coerceIn(0, 59) * 60) +
            seconds.coerceIn(0, 59)
        selectTimerPresetSeconds(total.coerceAtLeast(SeleniaRepository.MIN_TIMER_SECONDS))
    }

    fun adjustTimerSeconds(deltaSec: Int) {
        val nowMono = currentMonotonicMs()
        var scheduleRemainingMs: Long? = null
        var scheduleTotalSec = 0
        lateinit var updated: SeleniaUiState

        _uiState.update { current ->
            val nextSec = (current.timerTotalSeconds.toLong() + deltaSec.toLong()).coerceIn(
                SeleniaRepository.MIN_TIMER_SECONDS.toLong(),
                SeleniaRepository.MAX_TIMER_SECONDS.toLong()
            ).toInt()
            scheduleTotalSec = nextSec
            val next = if (!current.timerRunning) {
                current.copy(
                    timerTotalSeconds = nextSec,
                    timerFinishedAlert = false,
                    timerRemainingPausedMs = nextSec * 1000L
                )
            } else {
                val appliedDeltaMs = (nextSec.toLong() - current.timerTotalSeconds) * 1000L
                val adjustedEnd = if (appliedDeltaMs == 0L) current.timerEndTargetMonoMs
                    else nowMono + ((current.timerEndTargetMonoMs - nowMono).coerceAtLeast(0L) +
                        appliedDeltaMs).coerceIn(1L, SeleniaRepository.MAX_TIMER_SECONDS * 1000L)
                scheduleRemainingMs = adjustedEnd - nowMono
                current.copy(
                    timerTotalSeconds = nextSec,
                    timerEndTargetMonoMs = adjustedEnd
                )
            }
            updated = next
            next
        }

        val rem = scheduleRemainingMs
        if (rem != null && appContext != null) {
            SeleniaAlertManager.scheduleBackgroundTimerAlert(appContext, rem, scheduleTotalSec)
        }
        persistTimerState(updated, nowMono)
    }

    fun toggleTimerStartPause() {
        val nowMono = currentMonotonicMs()
        var scheduleRemainingMs: Long? = null
        var scheduleTotalSec = 0
        var shouldCancel = false
        lateinit var updated: SeleniaUiState

        _uiState.update { current ->
            val next = if (current.timerRunning) {
                shouldCancel = true
                val remaining = (current.timerEndTargetMonoMs - nowMono).coerceAtLeast(0L)
                current.copy(
                    timerRunning = false,
                    timerFinishedAlert = false,
                    timerRemainingPausedMs = remaining
                )
            } else {
                val durationMs = if (current.timerRemainingPausedMs <= 0L) {
                    current.timerTotalSeconds * 1000L
                } else {
                    current.timerRemainingPausedMs
                }
                scheduleRemainingMs = durationMs
                scheduleTotalSec = current.timerTotalSeconds
                current.copy(
                    timerRunning = true,
                    timerFinishedAlert = false,
                    timerRemainingPausedMs = durationMs,
                    timerEndTargetMonoMs = nowMono + durationMs
                )
            }
            updated = next
            next
        }

        if (shouldCancel) {
            appContext?.let { SeleniaAlertManager.cancelBackgroundTimerAlert(it) }
        } else {
            val rem = scheduleRemainingMs
            if (rem != null && appContext != null) {
                SeleniaAlertManager.scheduleBackgroundTimerAlert(appContext, rem, scheduleTotalSec)
            }
        }
        persistTimerState(updated, nowMono)
    }

    fun resetTimer() {
        val nowMono = currentMonotonicMs()
        appContext?.let { SeleniaAlertManager.cancelBackgroundTimerAlert(it) }
        lateinit var updated: SeleniaUiState
        _uiState.update { current ->
            val next = current.copy(
                timerRunning = false,
                timerFinishedAlert = false,
                timerRemainingPausedMs = current.timerTotalSeconds * 1000L,
                timerEndTargetMonoMs = 0L
            )
            updated = next
            next
        }
        persistTimerState(updated, nowMono)
    }

    fun onForegroundTimerReachedZero() {
        val nowMono = currentMonotonicMs()
        var didTransitionToFinished = false
        var updated: SeleniaUiState? = null
        _uiState.update { current ->
            if (!current.timerRunning || nowMono < current.timerEndTargetMonoMs) return@update current
            didTransitionToFinished = true
            val next = current.copy(
                timerRunning = false,
                timerRemainingPausedMs = 0L,
                timerFinishedAlert = true
            )
            updated = next
            next
        }
        if (didTransitionToFinished) {
            appContext?.let { SeleniaAlertManager.triggerTimerFinishedFeedback(it) }
            updated?.let { persistTimerState(it, nowMono) }
        }
    }

    // --- Calendar, Notes & JSON Backup/Restore ---

    private fun calendarTarget(): CalendarNavigationTarget =
        requestedCalendar?.target ?: CalendarNavigationTarget.from(_uiState.value)

    /** Reconcile midnight or timezone changes through the same latest-wins pipeline. */
    internal fun refreshCalendarDate(today: SimpleDate): Boolean {
        val base = _uiState.value
        val previousToday = requestedCalendar?.today ?: base.today
        if (today == previousToday) return false
        val target = calendarTarget()
        val next = if (target.date == previousToday) {
            val selected = target.select(today)
            if (target.year == previousToday.year && target.month == previousToday.month) selected
            else target.copy(date = selected.date)
        } else target
        requestCalendar(next, today)
        return true
    }

    /**
     * Called on Main from UI. Cancel obsolete navigation, compute outside the
     * atomic update and publish a coherent date/month/ephemeris snapshot.
     */
    private fun requestCalendar(
        target: CalendarNavigationTarget,
        today: SimpleDate = requestedCalendar?.today ?: _uiState.value.today
    ) {
        calendarNavigationJob?.cancel()
        requestedCalendar = null
        val current = _uiState.value
        if (target == CalendarNavigationTarget.from(current) && today == current.today) return
        val dispatcher = calendarDispatcher
        if (dispatcher == null) {
            val result = calculateCalendarNavigation(current, target, today)
            _uiState.update { result.applyTo(it) }
            return
        }
        // A fresh request object prevents an old cancelled job from clearing a new
        // request even when the target itself is reused by a midnight refresh.
        val request = CalendarRequest(target, today)
        requestedCalendar = request
        calendarNavigationJob = viewModelScope.launch {
            try {
                val base = _uiState.value
                val result = withContext(dispatcher) {
                    val work = currentCoroutineContext()
                    calculateCalendarNavigation(base, request.target, request.today) { work.ensureActive() }
                }
                ensureActive()
                if (requestedCalendar === request) _uiState.update { result.applyTo(it) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                android.util.Log.w("TodUnoCalendar", "Calendar navigation failed", failure)
            } finally {
                if (requestedCalendar === request) requestedCalendar = null
            }
        }
    }

    fun selectDate(date: SimpleDate) = requestCalendar(calendarTarget().select(date))

    fun stepSelectedDay(deltaDays: Int) {
        val target = calendarTarget()
        requestCalendar(target.select(LunarAstronomer.addDays(target.date, deltaDays)))
    }

    fun jumpToToday() = selectDate(LunarAstronomer.today())

    fun jumpToYearMonth(year: Int, month: Int) =
        requestCalendar(calendarTarget().jump(year, month))

    fun changeMonth(deltaMonths: Int) = requestCalendar(calendarTarget().moveMonth(deltaMonths))

    // With a repository, the persisted settings flow publishes the new value.
    /** The caller awaits a successful persistence transaction before showing confirmation. */
    suspend fun resetGeneralPreferences() {
        val defaults = SeleniaPersistedSettings()
        val repo = repository
        if (repo != null) {
            repo.resetGeneralPreferences()
        } else {
            _uiState.update { current ->
                val preview = if (current.expression.isBlank()) "0" else
                    ScientificCalculatorEngine.evaluateFormatted(current.expression, defaults.isRadiansMode)
                        .getOrDefault(current.liveResultPreview)
                current.copy(
                    appearanceMode = defaults.appearanceMode,
                    animationsEnabled = defaults.animationsEnabled,
                    hapticsEnabled = defaults.hapticsEnabled,
                    isNorthernHemisphere = defaults.isNorthernHemisphere,
                    is24HourFormat = defaults.is24HourFormat,
                    isRadiansMode = defaults.isRadiansMode,
                    lunarAlertsEnabled = defaults.lunarAlertsEnabled,
                    liveResultPreview = preview
                )
            }
        }
        appContext?.let {
            SeleniaAlertManager.syncUpcomingLunarPhaseAlerts(it, defaults.lunarAlertsEnabled)
            SeleniaMoonWidgetProvider.refreshAllWidgets(
                context = it, isNorthernHemisphereOverride = defaults.isNorthernHemisphere
            )
        }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        val repo = repository
        if (repo == null) _uiState.update { it.copy(appearanceMode = mode) }
        else viewModelScope.launch { repo.setAppearanceMode(mode) }
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        val repo = repository
        if (repo == null) _uiState.update { it.copy(animationsEnabled = enabled) }
        else viewModelScope.launch { repo.setAnimationsEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        val repo = repository
        if (repo == null) _uiState.update { it.copy(hapticsEnabled = enabled) }
        else viewModelScope.launch { repo.setHapticsEnabled(enabled) }
    }

    fun toggleHemisphere() {
        val next = !_uiState.value.isNorthernHemisphere
        _uiState.update { it.copy(isNorthernHemisphere = next) }
        if (repository != null) {
            viewModelScope.launch { repository.setNorthernHemisphere(next) }
        }
        appContext?.let {
            SeleniaMoonWidgetProvider.refreshAllWidgets(
                context = it,
                isNorthernHemisphereOverride = next
            )
        }
    }

    fun setLunarAlertsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(lunarAlertsEnabled = enabled) }
        if (repository != null) {
            viewModelScope.launch { repository.setLunarAlertsEnabled(enabled) }
        }
        appContext?.let { SeleniaAlertManager.syncUpcomingLunarPhaseAlerts(it, enabled) }
    }

    /** Explicit date avoids a race with the asynchronous calendar navigation state. */
    internal suspend fun addVoiceReminder(date: SimpleDate, title: String, hour: Int, minute: Int): String {
        val context = appContext ?: return "El almacenamiento de recordatorios no está disponible."
        val repo = repository ?: return "El almacenamiento de recordatorios no está disponible."
        if (!com.example.domain.AgendaPolicy.validTitle(title) || hour !in 0..23 || minute !in 0..59)
            return "El recordatorio no es válido."
        val calendar = java.util.Calendar.getInstance().apply {
            clear()
            set(date.year, date.month - 1, date.day, hour, minute, 0)
        }
        if (calendar.timeInMillis <= System.currentTimeMillis()) return "La hora del recordatorio ya pasó."
        val id = repo.insertNote(date, title, "Recordatorio", true, hour, minute)
        if (id <= 0L) return "No se guardó el recordatorio; comprueba si ya existe."
        SeleniaAlertManager.scheduleNoteReminder(context, id, date, title, "Recordatorio",
            hour, minute, allowMissedToday = false)
        return "Recordatorio guardado. Comprueba el calendario para revisar el aviso."
    }

    fun addNoteForSelectedDate(
        title: String,
        category: String,
        reminderEnabled: Boolean = false,
        reminderHour: Int = 9,
        reminderMinute: Int = 0
    ) {
        val cleanTitle = title.trim().take(240)
        if (!com.example.domain.AgendaPolicy.validTitle(cleanTitle)) return
        val cleanCategory = category.trim().ifBlank { "Nota" }.take(48)
        val safeHour = reminderHour.coerceIn(0, 23)
        val safeMinute = reminderMinute.coerceIn(0, 59)
        val targetDate = _uiState.value.selectedDate
        val key = targetDate.toStorageKey()
        if (repository != null) {
            viewModelScope.launch {
                val insertedId = repository.insertNote(
                    date = targetDate,
                    title = cleanTitle,
                    category = cleanCategory,
                    reminderEnabled = reminderEnabled,
                    reminderHour = safeHour,
                    reminderMinute = safeMinute
                )
                if (insertedId > 0L && reminderEnabled && appContext != null) {
                    SeleniaAlertManager.scheduleNoteReminder(
                        context = appContext,
                        noteId = insertedId,
                        date = targetDate,
                        title = cleanTitle,
                        category = cleanCategory,
                        reminderHour = safeHour,
                        reminderMinute = safeMinute,
                        allowMissedToday = true
                    )
                }
            }
        } else {
            _uiState.update { current ->
                val existing = current.notesByDate[key].orEmpty()
                if (existing.any {
                        it.title.equals(cleanTitle, ignoreCase = true) &&
                            it.category.equals(cleanCategory, ignoreCase = true)
                    }
                ) {
                    return@update current
                }
                val newNote = CalendarNote(
                    id = idCounter.incrementAndGet(),
                    date = targetDate,
                    title = cleanTitle,
                    category = cleanCategory,
                    reminderEnabled = reminderEnabled,
                    reminderHour = safeHour,
                    reminderMinute = safeMinute
                )
                current.copy(
                    notesByDate = current.notesByDate + (key to (existing + newNote))
                )
            }
        }
    }

    fun updateNote(
        date: SimpleDate,
        noteId: Long,
        title: String,
        category: String,
        reminderEnabled: Boolean,
        reminderHour: Int = 9,
        reminderMinute: Int = 0
    ) {
        val cleanTitle = title.trim().take(240)
        if (!com.example.domain.AgendaPolicy.validTitle(cleanTitle)) return
        val cleanCategory = category.trim().ifBlank { "Nota" }.take(48)
        val safeHour = reminderHour.coerceIn(0, 23)
        val safeMinute = reminderMinute.coerceIn(0, 59)

        if (repository != null) {
            viewModelScope.launch {
                repository.updateNote(
                    noteId = noteId,
                    title = cleanTitle,
                    category = cleanCategory,
                    reminderEnabled = reminderEnabled,
                    reminderHour = safeHour,
                    reminderMinute = safeMinute
                )
                if (appContext != null) {
                    if (reminderEnabled) {
                        SeleniaAlertManager.scheduleNoteReminder(
                            context = appContext,
                            noteId = noteId,
                            date = date,
                            title = cleanTitle,
                            category = cleanCategory,
                            reminderHour = safeHour,
                            reminderMinute = safeMinute,
                            allowMissedToday = true
                        )
                    } else {
                        SeleniaAlertManager.cancelNoteReminder(appContext, noteId)
                    }
                }
            }
        } else {
            _uiState.update { current ->
                val key = date.toStorageKey()
                val updatedList = current.notesByDate[key].orEmpty().map { existing ->
                    if (existing.id == noteId) {
                        existing.copy(
                            title = cleanTitle,
                            category = cleanCategory,
                            reminderEnabled = reminderEnabled,
                            reminderHour = safeHour,
                            reminderMinute = safeMinute
                        )
                    } else {
                        existing
                    }
                }
                current.copy(notesByDate = current.notesByDate + (key to updatedList))
            }
        }
    }

    fun deleteNote(date: SimpleDate, noteId: Long) {
        if (repository != null) {
            viewModelScope.launch {
                repository.deleteNote(noteId)
                appContext?.let { SeleniaAlertManager.cancelNoteReminder(it, noteId) }
            }
        } else {
            appContext?.let { SeleniaAlertManager.cancelNoteReminder(it, noteId) }
            _uiState.update { current ->
                val key = date.toStorageKey()
                val updated = current.notesByDate[key].orEmpty().filterNot { it.id == noteId }
                current.copy(
                    notesByDate = current.notesByDate + (key to updated)
                )
            }
        }
    }

    fun dismissBackupStatusMessage() {
        _uiState.update { it.copy(backupStatusMessage = null) }
    }

    fun exportBackupJson(onReady: (String) -> Unit) {
        val repo = repository
        if (repo != null) {
            viewModelScope.launch {
                try {
                    val json = repo.exportBackupJson()
                    onReady(json)
                    _uiState.update {
                        it.copy(backupStatusMessage = "Respaldo JSON preparado. Selecciona dónde guardarlo.")
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: com.example.data.BackupRequiresPartsException) {
                    _uiState.update {
                        it.copy(backupStatusMessage = "Respaldo grande. Usa Ajustes > Exportar JSON por partes.")
                    }
                } catch (_: Exception) {
                    _uiState.update {
                        it.copy(backupStatusMessage = "No se pudo generar un respaldo JSON válido.")
                    }
                }
            }
        } else {
            _uiState.update {
                it.copy(backupStatusMessage = "Almacenamiento local no disponible en modo de prueba.")
            }
        }
    }

    suspend fun exportBackupJsonParts(onPart: suspend (Int, String) -> Unit): Int =
        requireNotNull(repository) { "Local storage unavailable" }.exportBackupJsonParts(onPart)

    fun changeAgendaSeries(seriesId: String, title: String?, onComplete: (String) -> Unit) {
        val repo = repository ?: return onComplete("Almacenamiento local no disponible.")
        viewModelScope.launch {
            try {
                val rows = withContext(Dispatchers.IO) {
                    val affected = repo.changeAgendaSeries(seriesId, title?.trim())
                    appContext?.let { ctx -> affected.filter { it.reminderEnabled }.forEach { row ->
                        SeleniaAlertManager.cancelNoteReminder(ctx, row.id)
                        if (title != null) SeleniaAlertManager.scheduleNoteReminder(ctx, row.id,
                            SimpleDate(row.year, row.month, row.day), title.trim(), row.category, row.reminderHour, row.reminderMinute)
                    } }
                    affected
                }
                onComplete("${rows.size} ocurrencias actualizadas.")
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { onComplete("No se pudo completar la operación; comprueba la agenda.") }
        }
    }

    fun createAgendaRepetitions(date: SimpleDate, title: String, frequency: com.example.domain.AgendaRecurrence.Frequency,
        count: Int, onComplete: (String) -> Unit) {
        val repo = repository
        if (repo == null) { onComplete("Almacenamiento local no disponible."); return }
        viewModelScope.launch {
            try {
                val added = withContext(Dispatchers.IO) {
                    val dates = com.example.domain.AgendaRecurrence.dates(date, frequency, count)
                    repo.createAgendaRepetitions(dates, title.trim(), "Personal")
                }
                onComplete("$added eventos guardados; ${count - added} duplicados omitidos.")
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { onComplete("No se pudo crear la repetición.") }
        }
    }

    fun importCalendarIcs(raw: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val parsed = com.example.domain.CalendarIcs.parse(raw)
                    val count = repo.importCalendarEvents(parsed.events)
                    "ICS: $count importados, ${parsed.events.size - count} duplicados, ${parsed.skipped} no compatibles."
                }
                _uiState.update { it.copy(backupStatusMessage = result) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(backupStatusMessage = "No se pudo importar el archivo ICS.") }
            }
        }
    }

    fun importBackupJson(rawJson: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            val message = completeBackupRestore(
                restore = { repo.importBackupJson(rawJson) },
                reconcile = {
                    val ctx = appContext
                    if (ctx == null) true
                    else withContext(Dispatchers.IO) {
                        reconcileBackupReminders(
                            restoreNotes = {
                                var complete = true
                                for (note in repo.getReminderNotes()) {
                                    ensureActive()
                                    try {
                                        SeleniaAlertManager.scheduleNoteReminder(
                                            context = ctx,
                                            noteId = note.id,
                                            date = note.date,
                                            title = note.title,
                                            category = note.category,
                                            reminderHour = note.reminderHour,
                                            reminderMinute = note.reminderMinute
                                        )
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        complete = false
                                    }
                                }
                                complete
                            },
                            restoreSettings = {
                                val settings = repo.getPersistedSettingsSnapshot()
                                SeleniaAlertManager.syncUpcomingLunarPhaseAlerts(ctx, settings.lunarAlertsEnabled)
                                SeleniaMoonWidgetProvider.refreshAllWidgets(
                                    context = ctx,
                                    isNorthernHemisphereOverride = settings.isNorthernHemisphere
                                )
                            }
                        )
                    }
                }
            )
            _uiState.update { state -> state.copy(backupStatusMessage = message) }
        }
    }

    // --- Scientific Calculator Actions ---

    fun toggleRadiansMode() {
        val nextRad = !_uiState.value.isRadiansMode
        _uiState.update { current ->
            val preview = if (current.expression.isBlank()) {
                "0"
            } else {
                ScientificCalculatorEngine.evaluateFormatted(current.expression, nextRad)
                    .getOrDefault(current.liveResultPreview)
            }
            current.copy(
                isRadiansMode = nextRad,
                liveResultPreview = preview
            )
        }
        if (repository != null) {
            viewModelScope.launch { repository.setRadiansMode(nextRad) }
        }
    }

    fun toggleInverseTrigMode() {
        _uiState.update { it.copy(isInverseTrigMode = !it.isInverseTrigMode) }
    }

    fun onCalculatorInput(token: String) {
        if (token.isEmpty()) return
        _uiState.update { current ->
            val base = if (current.expression == "Error") "" else current.expression
            if (base.length + token.length > ScientificCalculatorEngine.MAX_EXPRESSION_LENGTH) {
                return@update current
            }

            val isBinaryOp = token in BINARY_OPERATORS
            val newExpr = when {
                base.isEmpty() && (token == "×" || token == "÷" || token == "^" || token == "!") ->
                    "${current.lastAnswer.takeIf { it != "Error" } ?: "0"}$token"
                isBinaryOp && base.isNotEmpty() && base.last().toString() in BINARY_OPERATORS ->
                    base.dropLast(1) + token
                else -> base + token
            }

            val preview = ScientificCalculatorEngine.evaluateFormatted(newExpr, current.isRadiansMode)
                .getOrDefault(current.liveResultPreview)
            current.copy(
                expression = newExpr,
                liveResultPreview = preview
            )
        }
    }

    /** Keyboard editing shares the same bounded parser as the scientific keypad. */
    fun changeScientificMemory(delta: Double?) {
        if (delta != null && !delta.isFinite()) return
        val repo = repository
        if (repo == null) _uiState.update { current ->
            val next = if (delta == null) 0.0 else current.scientificMemory + delta
            if (next.isFinite()) current.copy(scientificMemory = next) else current
        } else viewModelScope.launch {
            try { repo.changeScientificMemory(delta) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { _uiState.update { it.copy(backupStatusMessage = "No se pudo guardar la memoria científica.") } }
        }
    }

    fun onCalculatorExpressionChanged(expression: String) {
        if (expression.length > ScientificCalculatorEngine.MAX_EXPRESSION_LENGTH) return
        _uiState.update { current ->
            val preview = if (expression.isBlank()) "0" else ScientificCalculatorEngine.evaluateFormatted(expression, current.isRadiansMode).getOrDefault("Error")
            current.copy(expression = expression, liveResultPreview = preview)
        }
    }

    fun onInsertLastAnswer() {
        val ans = _uiState.value.lastAnswer.takeIf { it.isNotBlank() && it != "Error" } ?: return
        onCalculatorInput(ans)
    }

    fun onCalculatorClear() {
        _uiState.update {
            it.copy(expression = "", liveResultPreview = "0")
        }
    }

    fun onCalculatorBackspace() {
        _uiState.update { current ->
            val newExpr = ScientificCalculatorEngine.smartBackspace(current.expression)
            val preview = if (newExpr.isEmpty()) {
                "0"
            } else {
                ScientificCalculatorEngine.evaluateFormatted(newExpr, current.isRadiansMode)
                    .getOrDefault(current.liveResultPreview)
            }
            current.copy(
                expression = newExpr,
                liveResultPreview = preview
            )
        }
    }

    fun onCalculatorEvaluate(customBadge: String? = null) {
        var recordToPersist: Triple<String, String, String?>? = null
        _uiState.update { current ->
            val trimmedExpr = current.expression.trim()
            if (trimmedExpr.isEmpty()) return@update current
            val evalResult = ScientificCalculatorEngine.evaluateFormatted(trimmedExpr, current.isRadiansMode)
            evalResult.fold(
                onSuccess = { formatted ->
                    val topRecord = current.calculationHistory.firstOrNull()
                    val isTrivialIdentity = customBadge == null && trimmedExpr == formatted
                    val isConsecutiveDuplicate = topRecord != null &&
                        topRecord.expression == trimmedExpr &&
                        topRecord.result == formatted

                    if (isTrivialIdentity || isConsecutiveDuplicate) {
                        current.copy(
                            expression = formatted,
                            liveResultPreview = formatted,
                            lastAnswer = formatted
                        )
                    } else {
                        val hasTrig = trimmedExpr.contains("sin") ||
                            trimmedExpr.contains("cos") ||
                            trimmedExpr.contains("tan")
                        val modeTag = customBadge ?: if (current.isRadiansMode && hasTrig) {
                            "Modo RAD"
                        } else {
                            null
                        }
                        recordToPersist = Triple(trimmedExpr, formatted, modeTag)
                        val record = CalculationRecord(
                            id = idCounter.incrementAndGet(),
                            expression = trimmedExpr,
                            result = formatted,
                            badgeLabel = modeTag
                        )
                        current.copy(
                            expression = formatted,
                            liveResultPreview = formatted,
                            lastAnswer = formatted,
                            calculationHistory = listOf(record) + current.calculationHistory.take(29)
                        )
                    }
                },
                onFailure = {
                    current.copy(liveResultPreview = "Error")
                }
            )
        }
        val persisted = recordToPersist
        if (repository != null && persisted != null) {
            viewModelScope.launch {
                repository.insertCalculation(persisted.first, persisted.second, persisted.third)
            }
        }
    }

    fun clearHistory() {
        _uiState.update { it.copy(calculationHistory = emptyList()) }
        if (repository != null) {
            viewModelScope.launch { repository.clearCalculations() }
        }
    }

    fun useHistoryItem(record: CalculationRecord) {
        _uiState.update {
            it.copy(
                expression = record.result,
                liveResultPreview = record.result
            )
        }
    }

    companion object {
        private val BINARY_OPERATORS = setOf("+", "-", "−", "×", "÷", "^")

        fun provideFactory(
            repository: SeleniaRepository,
            appContext: Context
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SeleniaViewModel(repository = repository, appContext = appContext) as T
            }
        }
    }
}
