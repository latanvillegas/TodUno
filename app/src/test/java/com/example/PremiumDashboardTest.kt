package com.example

import com.example.ui.components.dashboardColumnCount
import org.junit.Assert.assertEquals
import org.junit.Test

class PremiumDashboardTest {
    @Test fun compactAndMediumContentRemainSingleColumn() {
        for (width in listOf(320f, 400f, 600f, 839f, 899f)) {
            assertEquals(1, dashboardColumnCount(width, 1f))
        }
    }
    @Test fun expandedContentUsesTwoColumns() {
        for (width in listOf(900f, 1000f, 1320f, 1600f)) {
            assertEquals(2, dashboardColumnCount(width, 1f))
        }
    }
    @Test fun largeFontAndExplicitOptOutRemainSingleColumn() {
        assertEquals(1, dashboardColumnCount(1200f, 1.3f))
        assertEquals(1, dashboardColumnCount(1200f, 1f, false))
    }
}
