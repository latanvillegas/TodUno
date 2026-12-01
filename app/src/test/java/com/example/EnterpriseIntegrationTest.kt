package com.example

import com.example.domain.AppearanceMode
import com.example.ui.components.calendarGridMinWidth
import com.example.ui.theme.enterpriseRgbEnabled
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnterpriseIntegrationTest {
    @Test fun calendarKeepsSevenAccessibleDayTargets() {
        assertEquals(360f, calendarGridMinWidth(1f), 0.001f)
        assertEquals(360f, calendarGridMinWidth(1.5f), 0.001f)
        assertEquals(472f, calendarGridMinWidth(2f), 0.001f)
    }

    @Test fun rgbIsOnlyEnabledInBrandedDarkAppearance() {
        for (sdk in listOf(24, 30, 31, 36)) {
            assertTrue(enterpriseRgbEnabled(AppearanceMode.DARK, true, sdk))
            assertFalse(enterpriseRgbEnabled(AppearanceMode.LIGHT, false, sdk))
            assertFalse(enterpriseRgbEnabled(AppearanceMode.SYSTEM, false, sdk))
            assertEquals(sdk < 31, enterpriseRgbEnabled(AppearanceMode.SYSTEM, true, sdk))
        }
    }
}
