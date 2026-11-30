package com.example

import com.example.domain.LunarAstronomer
import com.example.domain.MoonPhaseType
import com.example.domain.ScientificCalculatorEngine
import com.example.domain.SimpleDate
import org.junit.Assert.*
import org.junit.Test

class ScientificAccuracyRegressionTest {
    private fun evaluate(expression: String, radians: Boolean = false) =
        ScientificCalculatorEngine.evaluate(expression, radians).getOrThrow()

    @Test
    fun functionPowersAndPostfixApplyToTheResult() {
        assertEquals(0.25, evaluate("sin(30)^2"), 1e-14)
        assertEquals(9.0, evaluate("log(1000)^2"), 1e-14)
        assertEquals(6.0, evaluate("sqrt(9)!"), 1e-14)
        assertEquals(2.0, evaluate("4sin(30)"), 1e-14)
        assertEquals(512.0, evaluate("2^3^2"), 1e-14)
    }

    @Test
    fun tinyNonzeroValuesSurviveScientificFormattingAndTrig() {
        for (x in listOf(1e-20, -1e-20, 1e-100, Double.MIN_VALUE)) {
            val text = ScientificCalculatorEngine.formatNumber(x)
            assertNotEquals("0", text)
            assertEquals(x, evaluate(text), kotlin.math.abs(x) * 1e-14)
        }
        assertEquals(Math.sin(Math.toRadians(1e-10)), evaluate("sin(1E-10)"), 1e-24)
        assertEquals(-Math.sin(Math.toRadians(1e-10)), evaluate("sin(-1E-10)"), 1e-24)
        assertTrue(ScientificCalculatorEngine.evaluate("tan(90)").isFailure)
        assertTrue(ScientificCalculatorEngine.evaluate("tan(π/2)", true).isFailure)
        assertTrue(evaluate("tan(89.99999999)") > 1e8)
    }

    @Test
    fun historicalDeltaTMatchesPublishedPolynomialAnchors() {
        for ((year, expected) in listOf(
            1900.0 to -2.79, 1920.0 to 21.20, 1950.0 to 29.07,
            1975.0 to 45.45, 2000.0 to 63.86, 2050.0 to 93.0, 2100.0 to 202.74
        )) {
            assertEquals("year=$year", expected, LunarAstronomer.estimateDeltaTSeconds(year), 0.1)
        }
    }

    @Test
    fun majorPhaseInstantsComparedWithIndependentUsnoReference() {
        // https://aa.usno.navy.mil/calculated/moon/phases?year=2026
        data class Reference(val date: SimpleDate, val phase: MoonPhaseType, val hour: Int, val minute: Int)
        val references = listOf(
            Reference(SimpleDate(2026, 1, 3), MoonPhaseType.FULL_MOON, 10, 3),
            Reference(SimpleDate(2026, 1, 10), MoonPhaseType.LAST_QUARTER, 15, 48),
            Reference(SimpleDate(2026, 8, 12), MoonPhaseType.NEW_MOON, 17, 37),
            Reference(SimpleDate(2026, 8, 20), MoonPhaseType.FIRST_QUARTER, 2, 46),
            Reference(SimpleDate(2026, 8, 28), MoonPhaseType.FULL_MOON, 4, 18)
        )
        for (ref in references) {
            val info = LunarAstronomer.getLunarInfo(ref.date)
            assertEquals(ref.phase, info.phaseType)
            assertTrue(info.isExactMajorPhaseDay)
            val expected = LunarAstronomer.toJulianDay(ref.date.year, ref.date.month, ref.date.day) -
                0.5 + (ref.hour * 60 + ref.minute) / 1440.0
            val actual = requireNotNull(info.majorPhaseJulianDayUt)
            assertEquals(ref.date.storageKey, expected, actual, 10.0 / 1440.0)
        }
    }

    @Test
    fun globalEventDoesNotClaimLocalVisibility() {
        val event = LunarAstronomer.getUpcomingCelestialEvents(SimpleDate(2026, 8, 12))
            .first { it.date == SimpleDate(2026, 8, 12) }
        assertTrue(event.visibilityRegion.contains("Visibilidad local no calculada"))
    }
}
