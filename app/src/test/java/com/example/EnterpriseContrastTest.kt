package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.CosmicDarkColorScheme
import com.example.ui.theme.CosmicLightColorScheme
import com.example.ui.theme.InstrumentDarkColorScheme
import com.example.ui.theme.InstrumentLightColorScheme
import androidx.compose.ui.graphics.lerp
import org.junit.Assert.assertTrue
import org.junit.Test

class EnterpriseContrastTest {
    private fun contrast(a: Color, b: Color): Float {
        val x = a.luminance()
        val y = b.luminance()
        return (maxOf(x, y) + .05f) / (minOf(x, y) + .05f)
    }

    @Test fun instrumentPanelKeepsReadableTextAtBrightestPoint() {
        for (s in listOf(InstrumentDarkColorScheme, InstrumentLightColorScheme)) {
            val top = lerp(s.surface, s.primary, .12f)
            for (text in listOf(s.onSurface, s.onSurfaceVariant, s.primary)) {
                assertTrue("Insufficient panel contrast: ${contrast(text, top)}", contrast(text, top) >= 4.5f)
            }
        }
    }

    @Test fun brandedTextRolesMeetNormalTextContrast() {
        for (s in listOf(CosmicDarkColorScheme, CosmicLightColorScheme,
            InstrumentDarkColorScheme, InstrumentLightColorScheme)) {
            for ((foreground, background) in listOf(
                s.onPrimary to s.primary, s.onPrimaryContainer to s.primaryContainer,
                s.onSecondary to s.secondary, s.onSecondaryContainer to s.secondaryContainer,
                s.onTertiary to s.tertiary, s.onTertiaryContainer to s.tertiaryContainer,
                s.onSurface to s.surface, s.onSurfaceVariant to s.surfaceVariant,
                s.onBackground to s.background, s.onError to s.error,
                s.onErrorContainer to s.errorContainer
            )) assertTrue("Insufficient contrast: ${contrast(foreground, background)}",
                contrast(foreground, background) >= 4.5f)
        }
    }
}
