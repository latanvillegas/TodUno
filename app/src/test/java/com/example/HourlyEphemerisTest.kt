package com.example

import com.example.domain.*
import org.junit.Assert.*
import org.junit.Test
import java.util.TimeZone

class HourlyEphemerisTest {
    @Test fun noonMatchesDailyModel() {
        val date = SimpleDate(2026, 12, 1)
        val daily = LunarAstronomer.getLunarInfo(date)
        val jd = LunarAstronomer.toJulianDay(date.year, date.month, date.day)
        val noon = LunarAstronomer.ephemerisAt(jd)
        assertEquals(daily.eclipticLongitudeDeg, noon.longitudeDeg, 1e-9)
        assertEquals(daily.illuminationPercent, noon.illuminationPercent, 1e-9)
        val later = LunarAstronomer.ephemerisAt(jd + 1.0 / 24)
        assertTrue(kotlin.math.abs(later.longitudeDeg - noon.longitudeDeg) > 0.1)
    }
    @Test fun twilightBracketsSunriseAndSunsetAtEquator() {
        val jd = LunarAstronomer.toJulianDay(2026, 3, 20)
        val day = SolarDayEvents.civilDay(((jd - 2440587.5) * 86400000).toLong(), TimeZone.getTimeZone("UTC"))
        val solar = SolarDayEvents.calculate(day, 0.0, 0.0)!!
        val astronomical = SolarDayEvents.calculate(day, 0.0, 0.0, -18.0)!!
        assertTrue(astronomical.sunriseMillis!! < solar.sunriseMillis!!)
        assertTrue(astronomical.sunsetMillis!! > solar.sunsetMillis!!)
        val lunar = LunarLocalEvents.calculate(day, 0.0, 0.0)!!
        assertNotNull(lunar.riseMillis)
        assertNotNull(lunar.setMillis)
        assertTrue(kotlin.math.abs(LunarLocalEvents.horizontalAt(lunar.riseMillis!!, 0.0, 0.0).altitudeDegrees) < 0.02)
    }
}
