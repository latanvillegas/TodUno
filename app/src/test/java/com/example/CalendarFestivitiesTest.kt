package com.example

import com.example.domain.CalendarFestivities
import com.example.domain.FestivityKind
import com.example.domain.FestivityOptions
import com.example.domain.SimpleDate
import com.example.ui.components.formatLunarAge
import org.junit.Assert.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.ui.components.calendarDateColor
import org.junit.Test

class CalendarFestivitiesTest {
    @Test fun peru2026HasSixteenNationalHolidays() {
        val dates = (1..12).flatMap { month -> (1..com.example.domain.LunarAstronomer.daysInMonth(2026,month)).map { SimpleDate(2026,month,it) } }
        assertEquals(16, dates.count { CalendarFestivities.on(it).any { event -> event.kind == FestivityKind.HOLIDAY } })
        assertEquals("Día del Trabajo", CalendarFestivities.on(SimpleDate(2026,5,1)).single().title)
        assertEquals("👷", CalendarFestivities.on(SimpleDate(2026,5,1)).single().icon)
    }
    @Test fun holyWeekFollowsGregorianEaster() {
        assertEquals(SimpleDate(2026,4,5),CalendarFestivities.easter(2026))
        assertEquals(SimpleDate(2027,3,28),CalendarFestivities.easter(2027))
        assertEquals(FestivityKind.HOLIDAY,CalendarFestivities.on(SimpleDate(2026,4,2)).single().kind)
        assertEquals(FestivityKind.PROJECTED_HOLIDAY,CalendarFestivities.on(SimpleDate(2027,3,26)).single().kind)
    }
    @Test fun culturalOverlapAndNationalToggleDoNotInventHolidays() {
        val halloween = SimpleDate(2026,10,31)
        assertEquals(2,CalendarFestivities.on(halloween).size)
        assertTrue(CalendarFestivities.on(halloween).all { it.kind == FestivityKind.CULTURAL })
        assertEquals(1,CalendarFestivities.on(halloween,FestivityOptions(countryCode="")).size)
        assertTrue(CalendarFestivities.on(SimpleDate(2026,5,1),FestivityOptions(holidays=false)).isEmpty())
        assertTrue(CalendarFestivities.on(SimpleDate(2025,5,1)).isEmpty())
        assertEquals(FestivityKind.INTERNATIONAL,CalendarFestivities.on(SimpleDate(2026,3,8)).single().kind)
        assertEquals("Día de la Madre",CalendarFestivities.on(SimpleDate(2026,5,10)).single().title)
    }
    @Test fun countryCatalogCannotLeakBetweenCountriesOrYears() {
        val date = SimpleDate(2026, 7, 4)
        val holiday = com.example.domain.CalendarFestivity("Independence Day", "🇺🇸", FestivityKind.CATALOG_HOLIDAY)
        val catalog = com.example.domain.CountryHolidayCatalog("US", setOf(2026), mapOf(date.storageKey to listOf(holiday)))
        val us = FestivityOptions(countryCode = "US", countryCatalog = catalog)
        assertEquals(listOf(holiday), CalendarFestivities.on(date, us))
        assertTrue(CalendarFestivities.on(date, us.copy(countryCode = "MX")).isEmpty())
        assertTrue(CalendarFestivities.on(date, us.copy(holidays = false)).isEmpty())
        assertTrue(CalendarFestivities.on(date, us.copy(countryCode = "")).isEmpty())
        assertTrue(CalendarFestivities.on(SimpleDate(2027, 7, 4), us).isEmpty())
        assertTrue(CalendarFestivities.on(SimpleDate(2026, 7, 28), us).isEmpty())
        assertTrue(CalendarFestivities.on(SimpleDate(2026, 7, 28)).any { it.kind.isHoliday })
    }

    @Test fun dateColorsRemainDistinctAndReadableInBothThemes() {
        for (dark in listOf(true, false)) {
            val scheme = if (dark) com.example.ui.theme.InstrumentDarkColorScheme else com.example.ui.theme.InstrumentLightColorScheme
            val backgrounds = listOf(scheme.surface, scheme.primaryContainer, scheme.surfaceVariant)
            val colors = listOf(calendarDateColor(dark,false,false), calendarDateColor(dark,true,false),
                calendarDateColor(dark,false,true))
            assertEquals(3, colors.distinct().size)
            assertEquals(colors[1], calendarDateColor(dark,true,true))
            assertEquals(colors[1], calendarDateColor(dark,false,false,sunday=true))
            assertEquals(colors[2], calendarDateColor(dark,false,true,sunday=true))
            for (foreground in colors) for (background in backgrounds) {
                val a = foreground.luminance().toDouble()
                val b = background.luminance().toDouble()
                assertTrue("Insufficient date contrast", (maxOf(a,b)+.05)/(minOf(a,b)+.05) >= 4.5)
            }
        }
    }
    @Test fun lunarAgeHasNormalizedMinutesAndHours() {
        assertEquals("24 d 5 h 18 min de edad lunar",formatLunarAge(24.0+318.0/1440))
        assertEquals("1 d 0 h 0 min de edad lunar",formatLunarAge(0.99999))
        assertEquals("Edad lunar no disponible",formatLunarAge(Double.NaN))
    }
}
