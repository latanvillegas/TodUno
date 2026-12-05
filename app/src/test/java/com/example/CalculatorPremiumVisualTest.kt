package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.ui.screens.CalculatorKeyKind
import com.example.ui.screens.calculatorKeyMaterial
import com.example.ui.screens.calculatorResultColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorPremiumVisualTest {
    private fun contrast(a: Color, b: Color): Double {
        val x = a.luminance().toDouble()
        val y = b.luminance().toDouble()
        return (maxOf(x, y) + .05) / (minOf(x, y) + .05)
    }

    @Test fun allKeyMaterialsKeepReadableLabels() {
        for (dark in listOf(false, true)) for (kind in CalculatorKeyKind.entries) {
            val material = calculatorKeyMaterial(kind, dark)
            for (stop in listOf(material.top, material.middle, material.bottom)) {
                assertEquals(1f, stop.alpha, .001f)
                assertTrue("$kind dark=$dark contrast=${contrast(material.text, stop)}",
                    contrast(material.text, stop) >= 4.5)
            }
        }
    }

    @Test fun resultReadoutKeepsContrastOnBothThemes() {
        assertTrue(contrast(calculatorResultColors(true).first(), Color.Black) >= 4.5)
        assertTrue(contrast(calculatorResultColors(false).first(), Color(0xFFFFFAF2)) >= 4.5)
    }
}
