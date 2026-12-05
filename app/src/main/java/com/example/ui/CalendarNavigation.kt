package com.example.ui

import com.example.domain.AgendaPolicy
import com.example.domain.CalendarDayCell
import com.example.domain.CelestialEvent
import com.example.domain.LunarAstronomer
import com.example.domain.LunarDayInfo
import com.example.domain.MajorPhaseMilestone
import com.example.domain.SimpleDate

/** The requested date and visible month are distinct: month browsing does not select a day. */
internal data class CalendarNavigationTarget(
    val date: SimpleDate,
    val year: Int,
    val month: Int
) {
    fun select(requested: SimpleDate): CalendarNavigationTarget {
        val next = when {
            requested.year < AgendaPolicy.MIN_YEAR -> SimpleDate(AgendaPolicy.MIN_YEAR, 1, 1)
            requested.year > AgendaPolicy.MAX_YEAR -> SimpleDate(AgendaPolicy.MAX_YEAR, 12, 31)
            else -> {
                val m = requested.month.coerceIn(1, 12)
                SimpleDate(requested.year, m,
                    requested.day.coerceIn(1, LunarAstronomer.daysInMonth(requested.year, m)))
            }
        }
        return CalendarNavigationTarget(next, next.year, next.month)
    }

    fun jump(year: Int, month: Int): CalendarNavigationTarget = select(
        SimpleDate(year.coerceIn(AgendaPolicy.MIN_YEAR, AgendaPolicy.MAX_YEAR),
            month.coerceIn(1, 12), date.day))

    fun moveMonth(delta: Int): CalendarNavigationTarget {
        val min = AgendaPolicy.MIN_YEAR * 12L
        val max = AgendaPolicy.MAX_YEAR * 12L + 11L
        val index = (year * 12L + month - 1L + delta.toLong()).coerceIn(min, max)
        return copy(year = (index / 12).toInt(), month = (index % 12 + 1).toInt())
    }

    companion object {
        fun from(state: SeleniaUiState) = CalendarNavigationTarget(
            state.selectedDate, state.displayYear, state.displayMonth)
    }
}

internal data class CalendarNavigationResult(
    val target: CalendarNavigationTarget,
    val today: SimpleDate,
    val cells: List<CalendarDayCell>,
    val milestones: List<MajorPhaseMilestone>,
    val info: LunarDayInfo,
    val phases: List<MajorPhaseMilestone>,
    val events: List<CelestialEvent>
) {
    /** Merge only calendar fields into the latest state; never overwrite concurrent edits. */
    fun applyTo(state: SeleniaUiState) = state.copy(
        today = today,
        selectedDate = target.date,
        displayYear = target.year,
        displayMonth = target.month,
        calendarCells = cells,
        monthMilestones = milestones,
        selectedDayLunarInfo = info,
        upcomingMajorPhases = phases,
        upcomingCelestialEvents = events
    )
}

internal fun calculateCalendarNavigation(
    base: SeleniaUiState,
    target: CalendarNavigationTarget,
    today: SimpleDate = base.today,
    checkCancelled: () -> Unit = {}
): CalendarNavigationResult {
    val refreshMonth = target.year != base.displayYear || target.month != base.displayMonth
    val refreshDate = target.date != base.selectedDate
    checkCancelled()
    val cells = if (refreshMonth || today != base.today)
        LunarAstronomer.getMonthGrid(target.year, target.month, today)
        else base.calendarCells
    checkCancelled()
    val milestones = if (refreshMonth) LunarAstronomer.getMonthMajorMilestones(target.year, target.month)
        else base.monthMilestones
    checkCancelled()
    val info = if (refreshDate) LunarAstronomer.getLunarInfo(target.date) else base.selectedDayLunarInfo
    val phases = if (refreshDate) LunarAstronomer.getUpcomingMajorPhases(target.date, count = 4)
        else base.upcomingMajorPhases
    checkCancelled()
    val firstEvent = base.upcomingCelestialEvents.firstOrNull()?.date
    val events = if (!refreshDate ||
        (!refreshMonth && firstEvent != null && target.date <= firstEvent && target.date >= base.selectedDate)) {
        base.upcomingCelestialEvents
    } else {
        LunarAstronomer.getUpcomingCelestialEvents(target.date, count = 6)
    }
    checkCancelled()
    return CalendarNavigationResult(target, today, cells, milestones, info, phases, events)
}
