package com.example

import com.example.ui.components.lunarReliefIncidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarReliefLightingTest {
    @Test fun flatTerrainPreservesIncidence() {
        assertEquals(.55, lunarReliefIncidence(.55, .8, -.2, 0.0, 0.0, 1.0), 1e-9)
    }

    @Test fun oppositeSlopesReactToSunlight() {
        val toward = lunarReliefIncidence(.5, .8, 0.0, -20.0, 0.0, 1.0)
        val away = lunarReliefIncidence(.5, .8, 0.0, 20.0, 0.0, 1.0)
        assertTrue(toward > .5)
        assertTrue(away < .5)
    }

    @Test fun nightSideAndPolarFallbackAreStable() {
        assertEquals(-.1, lunarReliefIncidence(-.1, 1.0, 0.0, -255.0, 0.0, 1.0), 1e-9)
        assertEquals(.5, lunarReliefIncidence(.5, 1.0, 1.0, 255.0, 255.0, 0.0), 1e-9)
        for (difference in listOf(-255.0, 0.0, 255.0)) {
            assertTrue(lunarReliefIncidence(.02, 1.0, -1.0, difference, -difference, 1.0) in 0.0..1.0)
        }
    }
}
