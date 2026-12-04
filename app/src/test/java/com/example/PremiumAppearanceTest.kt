package com.example

import com.example.domain.AppearanceMode
import org.junit.Assert.*
import org.junit.Test

class PremiumAppearanceTest {
    @Test fun resolvesExplicitAndSystemThemes() {
        assertTrue(AppearanceMode.DARK.isDark(false))
        assertTrue(AppearanceMode.DARK.isDark(true))
        assertFalse(AppearanceMode.LIGHT.isDark(true))
        assertFalse(AppearanceMode.LIGHT.isDark(false))
        assertTrue(AppearanceMode.SYSTEM.isDark(true))
        assertFalse(AppearanceMode.SYSTEM.isDark(false))
    }

    @Test fun stableNamesAndLegacyFallback() {
        assertEquals(AppearanceMode.SYSTEM, AppearanceMode.fromStored(null))
        assertEquals(AppearanceMode.SYSTEM, AppearanceMode.fromStored("unknown"))
        for (mode in AppearanceMode.entries) assertEquals(mode, AppearanceMode.fromStored(mode.name))
    }
}
