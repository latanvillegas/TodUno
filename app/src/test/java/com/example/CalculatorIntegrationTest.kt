package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.domain.CalculationRecord
import com.example.domain.ScientificCalculatorEngine
import com.example.ui.screens.CalculatorFinish
import com.example.ui.screens.CalculatorKeyKind
import com.example.ui.screens.calculatorKeyMaterial
import com.example.ui.screens.cosmicNumeralMaterial
import com.example.ui.screens.deleteCalculatorToken
import com.example.ui.screens.filterCalculatorHistory
import com.example.ui.screens.insertCalculatorToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorIntegrationTest {
    private fun contrast(a: Color, b: Color): Double {
        val x = a.luminance().toDouble()
        val y = b.luminance().toDouble()
        return (maxOf(x, y) + .05) / (minOf(x, y) + .05)
    }

    @Test fun allMaterialsPreserveContrastAndSemanticKeyCategories() {
        assertEquals(10, CalculatorFinish.entries.size)
        for (dark in listOf(false, true)) for (finish in CalculatorFinish.entries) {
            val background = if (dark) Color.Black else Color(0xFFFFFAF2)
            for (stop in cosmicNumeralMaterial(dark, finish).face) {
                assertEquals(1f, stop.alpha, .001f)
                assertTrue("$finish dark=$dark result contrast", contrast(stop, background) >= 4.5)
            }
            for (kind in CalculatorKeyKind.entries) {
                val key = calculatorKeyMaterial(kind, dark, finish)
                for (stop in listOf(key.top, key.middle, key.bottom)) {
                    assertEquals(1f, stop.alpha, .001f)
                    assertTrue("$finish $kind dark=$dark key contrast", contrast(stop, key.text) >= 4.5)
                }
                if (kind != CalculatorKeyKind.NUMERIC)
                    assertEquals(calculatorKeyMaterial(kind, dark), key)
            }
        }
    }

    @Test fun keypadEditorInsertsAtCursorAndReplacesSelection() {
        assertEquals(TextFieldValue("12+34", TextRange(3)),
            insertCalculatorToken(TextFieldValue("1234", TextRange(2)), "+"))
        assertEquals(TextFieldValue("19+4", TextRange(2)),
            insertCalculatorToken(TextFieldValue("123+4", TextRange(3, 1)), "9"))
        val full = TextFieldValue("1".repeat(256), TextRange(256))
        assertEquals(full, insertCalculatorToken(full, "0"))
    }

    @Test fun tokenAwareDeleteRetainsSuffixAndHandlesSelection() {
        assertEquals(TextFieldValue("2+30", TextRange(2)),
            deleteCalculatorToken(TextFieldValue("2+sin(30", TextRange(6))))
        assertEquals(TextFieldValue("1+4", TextRange(2)),
            deleteCalculatorToken(TextFieldValue("1+234", TextRange(2, 4))))
        val first = TextFieldValue("12", TextRange(0))
        assertEquals(first, deleteCalculatorToken(first))
    }

    @Test fun historySearchMatchesExpressionResultAndBadge() {
        val records = listOf(CalculationRecord(1, "2+3", "5"),
            CalculationRecord(2, "sin(1)", "0.84147098", "Modo RAD"))
        assertEquals(records, filterCalculatorHistory(records, " "))
        assertEquals(listOf(records[0]), filterCalculatorHistory(records, "2+"))
        assertEquals(listOf(records[1]), filterCalculatorHistory(records, "RAD"))
        assertEquals(listOf(records[1]), filterCalculatorHistory(records, "0.841"))
        assertTrue(filterCalculatorHistory(records, "inexistente").isEmpty())
    }

    @Test fun rationalArithmeticIsExactBeforeDisplayRounding() {
        val examples = mapOf(
            "0.1+0.2" to "0.3", "0.123456789123456789+0.000000000000000001" to "0.12345678912345679",
            "9007199254740993+1" to "9007199254740994",
            "(1/3)*3" to "1", "1/8" to "0.125",
            "1/3" to "0." + "3".repeat(34),
            "2(3+4)" to "14", "-2^2" to "-4", "2^3^2" to "512",
            "2^-3" to "0.125", "50%" to "0.5",
            "5!" to "120", "1E-3+0.002" to "0.003"
        )
        for ((expression, expected) in examples)
            assertEquals(expression, expected, ScientificCalculatorEngine.evaluateFormatted(expression).getOrThrow())
    }

    @Test fun unsupportedScientificOperationsKeepExistingEvaluator() {
        for (expression in listOf("sin(30)", "sqrt(2)", "π", "2^0.5", "ln(2)")) {
            val legacy = ScientificCalculatorEngine.evaluate(expression).map(ScientificCalculatorEngine::formatNumber)
            assertEquals(legacy.getOrThrow(), ScientificCalculatorEngine.evaluateFormatted(expression).getOrThrow())
        }
        assertTrue(ScientificCalculatorEngine.evaluateFormatted("1/0").isFailure)
        assertTrue(ScientificCalculatorEngine.evaluateFormatted("1".repeat(257)).isFailure)
        assertTrue(ScientificCalculatorEngine.evaluateFormatted("2+").isFailure)
        assertTrue(ScientificCalculatorEngine.evaluateFormatted("1E9999999").isFailure)
    }
}
