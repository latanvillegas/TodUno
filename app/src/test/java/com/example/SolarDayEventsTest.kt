package com.example

import com.example.domain.SolarDayEvents
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

class SolarDayEventsTest {
    private fun noon(zone: TimeZone, year: Int, month: Int, day: Int): Long =
        Calendar.getInstance(zone).apply {
            clear()
            set(year, month - 1, day, 12, 0, 0)
        }.timeInMillis

    private fun localMinute(epoch: Long, zone: TimeZone): Int =
        Calendar.getInstance(zone).apply { timeInMillis = epoch }.let {
            it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE)
        }

    @Test fun equinoxAtGreenwich() {
        val zone = TimeZone.getTimeZone("UTC")
        val day = SolarDayEvents.civilDay(noon(zone, 2026, 3, 20), zone)
        val result = SolarDayEvents.calculate(day, 0.0, 0.0)!!
        assertTrue(abs(localMinute(result.sunriseMillis!!, zone) - 364) <= 5)
        assertTrue(abs(localMinute(result.sunsetMillis!!, zone) - 1091) <= 5)
    }

    @Test fun dateLineAndDaylightSavingUseCivilDay() {
        val kiribati = TimeZone.getTimeZone("Pacific/Kiritimati")
        val day = SolarDayEvents.civilDay(noon(kiribati, 2026, 3, 20), kiribati)
        val result = SolarDayEvents.calculate(day, 1.87, -157.4)!!
        assertTrue(result.sunriseMillis!! in day.startMillis until day.endMillis)
        assertTrue(result.sunsetMillis!! in day.startMillis until day.endMillis)
        val ny = TimeZone.getTimeZone("America/New_York")
        val spring = SolarDayEvents.civilDay(noon(ny, 2026, 3, 8), ny)
        val autumn = SolarDayEvents.civilDay(noon(ny, 2026, 11, 1), ny)
        assertEquals(23L * 3600000L, spring.endMillis - spring.startMillis)
        assertEquals(25L * 3600000L, autumn.endMillis - autumn.startMillis)
        val springEvents = SolarDayEvents.calculate(spring, 40.71, -74.0)!!
        assertTrue(localMinute(springEvents.sunriseMillis!!, ny) in 420..450)
    }

    @Test fun polarDaysDoNotInventCrossings() {
        val zone = TimeZone.getTimeZone("UTC")
        for (month in listOf(6, 12)) {
            val day = SolarDayEvents.civilDay(noon(zone, 2026, month, 21), zone)
            val result = SolarDayEvents.calculate(day, 89.0, 0.0)!!
            assertNull(result.sunriseMillis)
            assertNull(result.sunsetMillis)
        }
    }

    @Test fun rejectsInvalidCoordinatesAndDates() {
        val zone = TimeZone.getTimeZone("UTC")
        val day = SolarDayEvents.civilDay(noon(zone, 2026, 1, 1), zone)
        assertNull(SolarDayEvents.calculate(day, Double.NaN, 0.0))
        assertNull(SolarDayEvents.calculate(day, 0.0, 181.0))
        assertNull(SolarDayEvents.calculate(day.copy(endMillis = day.startMillis), 0.0, 0.0))
    }
}
