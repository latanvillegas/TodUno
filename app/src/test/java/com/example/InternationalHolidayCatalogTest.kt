package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.CalendarFestivities
import com.example.domain.FestivityOptions
import com.example.domain.SimpleDate
import com.example.ui.components.loadCountryHolidayCatalog
import com.example.ui.components.parseCountryHolidayCatalog
import com.example.ui.components.normalizeCalendarCountry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InternationalHolidayCatalogTest {
    @Test fun packagedCatalogCoversDistinctCountries() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val files = context.assets.list("toduno_holidays").orEmpty()
        assertTrue(files.count { it.matches(Regex("[A-Z]{2}\\.json")) } >= 100)
        for ((code,date) in listOf("US" to SimpleDate(2026,7,4), "MX" to SimpleDate(2026,9,16),
            "ES" to SimpleDate(2026,10,12), "AR" to SimpleDate(2026,7,9), "BR" to SimpleDate(2026,9,7),
            "CL" to SimpleDate(2026,9,18), "CO" to SimpleDate(2026,7,20), "JP" to SimpleDate(2026,2,11),
            "GB" to SimpleDate(2026,12,25))) {
            val catalog = loadCountryHolidayCatalog(context,code)
            assertTrue("Missing $code", 2026 in catalog.coveredYears)
            assertTrue("Missing $code $date",CalendarFestivities.on(date,FestivityOptions(countryCode=code,countryCatalog=catalog)).any { it.kind.isHoliday })
        }
    }

    @Test fun everySelectablePackagedCountryHasValidData() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (file in context.assets.list("toduno_holidays").orEmpty()) {
            val code = file.removeSuffix(".json")
            if (file != "$code.json" || normalizeCalendarCountry(code) != code || code.length != 2) continue
            val catalog = loadCountryHolidayCatalog(context,code)
            assertTrue("Invalid packaged data: $code",catalog.coveredYears.isNotEmpty())
            assertTrue("Empty packaged data: $code",catalog.entries.isNotEmpty())
        }
    }
    @Test fun countrySearchMatchesAccentsIsoCodesAndNoCountry() {
        assertTrue("MX" in com.example.ui.components.searchCalendarCountries("Mexico"))
        assertTrue("ES" in com.example.ui.components.searchCalendarCountries("España"))
        assertTrue("ES" in com.example.ui.components.searchCalendarCountries("Espana"))
        assertTrue("JP" in com.example.ui.components.searchCalendarCountries(" jp "))
        assertTrue("" in com.example.ui.components.searchCalendarCountries("sin calendario nacional"))
        assertTrue(com.example.ui.components.searchCalendarCountries("no-such-country-123").isEmpty())
        assertEquals(com.example.ui.components.searchCalendarCountries("").distinct(),
            com.example.ui.components.searchCalendarCountries(""))
    }

    @Test fun parserRejectsWrongCountryAndMalformedDates() {
        assertEquals("MX", normalizeCalendarCountry("mx"))
        assertEquals("", normalizeCalendarCountry("../US"))
        val valid = """{"version":1,"country":"US","years":[2026],"dates":{"2026-07-04":[{"title":"Independence Day","icon":"🇺🇸","kind":"H"}]}}"""
        assertEquals("Independence Day",parseCountryHolidayCatalog(valid,"US").entries.getValue("2026-07-04").single().title)
        assertTrue(runCatching { parseCountryHolidayCatalog(valid,"MX") }.isFailure)
        assertTrue(runCatching { parseCountryHolidayCatalog(valid.replace("2026-07-04","2026-02-30"),"US") }.isFailure)
    }
}
