package com.example

import androidx.compose.ui.graphics.toArgb
import com.example.domain.MoonPhaseType
import com.example.ui.components.enterpriseCalendarColor
import com.example.ui.components.calendarCode
import com.example.ui.components.calendarLegendFraction
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarPhaseVisualsTest {
    @Test fun eightPhasesHaveDistinctStableColorsAndCodes() {
        val phases = MoonPhaseType.entries
        assertEquals(8, phases.size)
        assertEquals(listOf(0xFF8293A8, 0xFF58C4F6, 0xFF7A8CFF, 0xFF9B83F6,
            0xFFF3D36A, 0xFFC38BFF, 0xFFFF9B73, 0xFF7ED6C1).map { it.toInt() },
            phases.map { it.enterpriseCalendarColor().toArgb() })
        assertEquals(8, phases.map { it.calendarCode() }.distinct().size)
        assertEquals(listOf(0.0, .125, .25, .375, .5, .625, .75, .875),
            phases.map { it.calendarLegendFraction() })
    }
}
