package com.example

import com.example.domain.AgendaPolicy
import com.example.domain.SimpleDate
import com.example.ui.CalendarNote
import com.example.ui.components.CalendarViewMode
import com.example.ui.components.annualMonthRows
import com.example.ui.components.calendarAgendaOrder
import com.example.ui.components.calendarStep
import com.example.ui.components.calendarWeekDates
import com.example.ui.components.calendarWeekdayIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarViewModesTest {
    @Test fun preferenceHasStableNamesAndCompatibleDefault() {
        assertEquals(6, CalendarViewMode.entries.size)
        assertEquals(CalendarViewMode.MONTH_AND_DAY, CalendarViewMode.fromStored(null))
        assertEquals(CalendarViewMode.MONTH_AND_DAY, CalendarViewMode.fromStored("invalid"))
        CalendarViewMode.entries.forEach { assertEquals(it, CalendarViewMode.fromStored(it.name)) }
    }

    @Test fun mondayWeekCrossesMonthAndYearWithoutDuplicatingDays() {
        val week = calendarWeekDates(SimpleDate(2026, 1, 1))
        assertEquals(SimpleDate(2025, 12, 29), week.first())
        assertEquals(SimpleDate(2026, 1, 4), week.last())
        assertEquals(7, week.distinct().size)
        assertEquals(3, calendarWeekdayIndex(SimpleDate(2026, 12, 3)))
    }

    @Test fun dateNavigationAndWeekStayWithinSupportedRange() {
        val min = SimpleDate(AgendaPolicy.MIN_YEAR, 1, 1)
        val max = SimpleDate(AgendaPolicy.MAX_YEAR, 12, 31)
        assertEquals(min, calendarStep(min, -7))
        assertEquals(max, calendarStep(max, 7))
        assertTrue(calendarWeekDates(min).all { it >= min })
        assertTrue(calendarWeekDates(max).all { it <= max })
    }

    @Test fun yearlyOverviewUsesCivilDatesIncludingLeapYear() {
        for (year in listOf(1800, 1900, 2000, 2024, 2026, 2200)) {
            for (month in 1..12) {
                val rows = annualMonthRows(year, month)
                assertEquals(6, rows.size)
                assertTrue(rows.all { it.size == 7 })
                val days = rows.flatten().filterNotNull()
                assertEquals((1..com.example.domain.LunarAstronomer.daysInMonth(year, month)).toList(), days)
                assertEquals(calendarWeekdayIndex(SimpleDate(year, month, 1)), rows.flatten().indexOf(1))
            }
        }
        assertEquals(29, annualMonthRows(2024, 2).flatten().filterNotNull().size)
        assertEquals(28, annualMonthRows(1900, 2).flatten().filterNotNull().size)
    }

    @Test fun agendaUsesEventTimeNotReminderTime() {
        val date = SimpleDate(2026, 12, 3)
        val note = CalendarNote(1L, date, "All day", "Personal", reminderEnabled = true, reminderHour = 23)
        val morning = note.copy(id = 2L, eventStart = "080000", reminderHour = 20)
        val evening = note.copy(id = 3L, eventStart = "200000", reminderHour = 1)
        assertEquals(listOf(1L, 2L, 3L), calendarAgendaOrder(listOf(evening, note, morning)).map { it.id })
    }
}
