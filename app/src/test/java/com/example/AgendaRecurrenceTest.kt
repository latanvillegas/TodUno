package com.example

import com.example.domain.AgendaRecurrence
import com.example.domain.SimpleDate
import org.junit.Assert.assertEquals
import org.junit.Test

class AgendaRecurrenceTest {
    @Test fun skipsMissingMonthDays() {
        assertEquals(listOf(SimpleDate(2026, 1, 31), SimpleDate(2026, 3, 31), SimpleDate(2026, 5, 31)),
            AgendaRecurrence.dates(SimpleDate(2026, 1, 31), AgendaRecurrence.Frequency.MONTHLY, 3))
    }
    @Test fun weeklyCrossesYearBoundary() {
        assertEquals(listOf(SimpleDate(2026, 12, 29), SimpleDate(2027, 1, 5)),
            AgendaRecurrence.dates(SimpleDate(2026, 12, 29), AgendaRecurrence.Frequency.WEEKLY, 2))
    }
}
