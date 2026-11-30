package com.example

import com.example.domain.AppearanceMode
import org.junit.Assert.*
import org.junit.Test

class PremiumAppearanceTest {
    @Test fun resolvesExplicitAndSystemThemes() {
        assertTrue(AppearanceMode.DARK.isDark(false))
        assertFalse(AppearanceMode.LIGHT.isDark(true))
        assertTrue(AppearanceMode.SYSTEM.isDark(true))
        assertFalse(AppearanceMode.SYSTEM.isDark(false))
    }

    @Test fun stableNamesAndLegacyFallback() {
        assertEquals(AppearanceMode.DARK, AppearanceMode.fromStored(null))
        assertEquals(AppearanceMode.DARK, AppearanceMode.fromStored("unknown"))
        for (mode in AppearanceMode.entries) assertEquals(mode, AppearanceMode.fromStored(mode.name))
    }
}
