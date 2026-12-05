package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.ui.screens.EXTRUSION_STEPS
import com.example.ui.screens.cosmicNumeralMaterial
import com.example.ui.screens.fittedResultFontSp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CosmicExtrudedNumberTest {
    private fun contrast(a: Color, b: Color): Double {
        val x = a.luminance().toDouble()
        val y = b.luminance().toDouble()
        return (maxOf(x, y) + .05) / (minOf(x, y) + .05)
    }

    @Test fun metallicFaceStopsAreReadableInBothThemes() {
        for (dark in listOf(false, true)) {
            val bg = if (dark) Color.Black else Color(0xFFFFFAF2)
            val material = cosmicNumeralMaterial(dark)
            assertEquals(4, material.face.size)
            for (stop in material.face) {
                assertEquals(1f, stop.alpha, .001f)
                assertTrue(contrast(stop, bg) >= 4.5)
            }
        }
        assertEquals(6, EXTRUSION_STEPS)
    }

    @Test fun fitRespectsMinimumAndMaximum() {
        assertEquals(48f, fittedResultFontSp(400f, 200f), .001f)
        assertEquals(36f, fittedResultFontSp(150f, 200f), .001f)
        assertEquals(28f, fittedResultFontSp(10f, 200f), .001f)
        assertEquals(28f, fittedResultFontSp(-10f, 200f), .001f)
        assertEquals(48f, fittedResultFontSp(100f, 0f), .001f)
        assertEquals(48f, fittedResultFontSp(Float.NaN, 200f), .001f)
    }
}
