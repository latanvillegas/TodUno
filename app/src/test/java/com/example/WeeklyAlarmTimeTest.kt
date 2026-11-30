package com.example

import com.example.domain.WeeklyAlarmTime
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.*
import org.junit.Test

class WeeklyAlarmTimeTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private fun at(zone: TimeZone, year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(zone).apply { clear(); set(year, month - 1, day, hour, minute, 0) }.timeInMillis

    @Test fun nextWeekdayAfterFridayAndExactTime() {
        val friday = at(utc, 2026, 11, 27, 6, 30)
        assertEquals(at(utc, 2026, 11, 30, 6, 30),
            WeeklyAlarmTime.next(friday, utc, 6, 30, WeeklyAlarmTime.WEEKDAYS)!!)
        assertEquals(at(utc, 2026, 11, 27, 6, 30),
            WeeklyAlarmTime.next(friday - 1, utc, 6, 30, WeeklyAlarmTime.WEEKDAYS)!!)
    }

    @Test fun singleDayAndWeekend() {
        val sunday = at(utc, 2026, 11, 29, 9, 0)
        assertEquals(at(utc, 2026, 12, 6, 9, 0), WeeklyAlarmTime.next(sunday, utc, 9, 0, 1)!!)
        assertEquals(at(utc, 2026, 12, 5, 9, 0),
            WeeklyAlarmTime.next(sunday, utc, 9, 0, WeeklyAlarmTime.WEEKEND)!!)
    }

    @Test fun handlesDstGapAndOverlapOnce() {
        val ny = TimeZone.getTimeZone("America/New_York")
        val spring = at(ny, 2026, 3, 8, 0, 0)
        assertEquals(at(ny, 2026, 3, 8, 3, 30), WeeklyAlarmTime.next(spring, ny, 2, 30, 1)!!)
        val autumn = at(ny, 2026, 11, 1, 0, 0)
        val occurrence = WeeklyAlarmTime.next(autumn, ny, 1, 30, 1)!!
        assertEquals(at(utc, 2026, 11, 1, 6, 30), occurrence)
        assertEquals(at(ny, 2026, 11, 8, 1, 30), WeeklyAlarmTime.next(occurrence, ny, 1, 30, 1)!!)
    }

    @Test fun rejectsInvalidValues() {
        assertNull(WeeklyAlarmTime.next(0, utc, 24, 0, 1))
        assertNull(WeeklyAlarmTime.next(0, utc, 0, 60, 1))
        assertNull(WeeklyAlarmTime.next(0, utc, 0, 0, 0))
        assertNull(WeeklyAlarmTime.next(0, utc, 0, 0, 128))
    }
}
