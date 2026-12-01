package com.example

import com.example.ui.components.generateLunarRelief
import org.junit.Assert.*
import org.junit.Test

class LunarReliefRegressionTest {
    @Test fun deterministicBoundedMultiscaleRelief() {
        val marks = generateLunarRelief()
        assertEquals(96, marks.size)
        assertEquals(marks, generateLunarRelief())
        assertTrue(marks.all {
            it.x * it.x + it.y * it.y <= 0.811f &&
                it.radius in 0.011f..0.068f &&
                it.compression in 0.38f..1f &&
                it.angleDegrees in 0f..360f
        })
        assertTrue(marks.any { it.radius > 0.04f })
        assertTrue(marks.any { it.radius < 0.015f })
    }
}
