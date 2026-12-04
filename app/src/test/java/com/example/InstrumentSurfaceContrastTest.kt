package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.ui.components.instrumentSurfaceStops
import com.example.ui.theme.InstrumentDarkColorScheme
import com.example.ui.theme.CosmicActionCobalt
import com.example.ui.theme.CosmicActionViolet
import com.example.ui.theme.InstrumentLightColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InstrumentSurfaceContrastTest {
    private fun ratio(a: Color, b: Color): Double {
        val x = a.luminance().toDouble()
        val y = b.luminance().toDouble()
        return (maxOf(x, y) + .05) / (minOf(x, y) + .05)
    }

    @Test fun panelStopsAreOpaqueAndTextRemainsReadable() {
        for ((scheme, dark) in listOf(InstrumentDarkColorScheme to true, InstrumentLightColorScheme to false)) {
            for (accent in listOf(scheme.primary, scheme.secondary, scheme.tertiary)) {
                for (emphasis in listOf(false, true)) {
                    val stops = instrumentSurfaceStops(scheme.surface, accent, dark, emphasis)
                    assertEquals(3, stops.size)
                    for (background in stops) {
                        assertEquals(1f, background.alpha, .001f)
                        for (foreground in listOf(scheme.onSurface, scheme.onSurfaceVariant, scheme.primary, scheme.secondary, scheme.tertiary)) {
                            assertTrue("Contrast ${ratio(foreground, background)} for dark=$dark", ratio(foreground, background) >= 4.5)
                        }
                    }
                }
            }
        }
    }

    @Test fun warmAndAmoledThemesHaveReadableCoreRoles() {
        assertEquals(Color(0xFFF8F2E6), InstrumentLightColorScheme.background)
        assertEquals(Color.Black, InstrumentDarkColorScheme.background)
        for (scheme in listOf(InstrumentLightColorScheme, InstrumentDarkColorScheme)) {
            for ((foreground, background) in listOf(
                scheme.onBackground to scheme.background, scheme.onPrimary to scheme.primary,
                scheme.onSecondaryContainer to scheme.secondaryContainer,
                scheme.onSurfaceVariant to scheme.surfaceVariant,
                scheme.onPrimaryContainer to scheme.primaryContainer)) {
                assertTrue("Contrast ${ratio(foreground, background)}", ratio(foreground, background) >= 4.5)
            }
        }
        assertTrue(ratio(Color.White, Color(0xFF1646C6)) >= 4.5)
    }
    @Test fun amoledActionColorsHaveReadableWhiteLabels() {
        assertTrue(ratio(Color.White, CosmicActionCobalt) >= 4.5)
        assertTrue(ratio(Color.White, CosmicActionViolet) >= 4.5)
    }

    @Test fun selectedPrimarySurfaceKeepsItsSemanticTextContrast() {
        for ((scheme, dark) in listOf(InstrumentDarkColorScheme to true, InstrumentLightColorScheme to false)) {
            for (background in instrumentSurfaceStops(scheme.primaryContainer, scheme.primary, dark, true)) {
                assertTrue(ratio(scheme.onPrimaryContainer, background) >= 4.5)
            }
        }
    }
}
