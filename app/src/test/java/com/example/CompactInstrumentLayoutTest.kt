package com.example

import com.example.ui.components.compactInstrument
import com.example.ui.components.monthGridLayout
import org.junit.Assert.*
import org.junit.Test

class CompactInstrumentLayoutTest {
    @Test fun narrowPhonesFitSevenColumnsWithoutOverflow() {
        for (width in listOf(286f, 292f, 320f, 344f, 360f, 384f)) {
            val layout = monthGridLayout(width, 1f)
            assertFalse("width=$width", layout.scroll)
            assertTrue(layout.cell >= 40f)
            assertEquals(width, 7 * layout.cell + 6 * layout.gap, .01f)
        }
    }
    @Test fun accessibleFallbackKeepsFullSizeCells() {
        for ((width, scale) in listOf(260f to 1f, 300f to 1.3f, 360f to 2f)) {
            val layout = monthGridLayout(width, scale)
            assertTrue(layout.scroll)
            assertTrue(layout.cell >= 48f)
        }
    }
    @Test fun tabletAndEnlargedFontsKeepExistingProfiles() {
        assertTrue(compactInstrument(344f, 1f))
        assertFalse(compactInstrument(344f, 1.3f))
        assertFalse(compactInstrument(700f, 1f))
        assertFalse(monthGridLayout(700f, 1f).scroll)
        assertEquals(4f, monthGridLayout(700f, 1f).gap, 0f)
    }
}
