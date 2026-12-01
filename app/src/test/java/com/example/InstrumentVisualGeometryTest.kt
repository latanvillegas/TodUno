package com.example

import androidx.compose.ui.graphics.Color
import com.example.ui.components.lunarIlluminatedFraction
import com.example.ui.components.lunarLimbSign
import com.example.ui.theme.CosmicDarkColorScheme
import org.junit.Assert.assertEquals
import org.junit.Test

class InstrumentVisualGeometryTest {
    @Test fun brandedDarkBackgroundIsOpaqueBlack() {
        assertEquals(Color.Black, CosmicDarkColorScheme.background)
    }

    @Test fun computedIlluminationTakesPriorityOverElongationApproximation() {
        assertEquals(.37, lunarIlluminatedFraction(.25, 37.0), 1e-9)
        assertEquals(0.0, lunarIlluminatedFraction(.5, -1.0), 1e-9)
        assertEquals(1.0, lunarIlluminatedFraction(.25, 101.0), 1e-9)
        assertEquals(.5, lunarIlluminatedFraction(.25, null), 1e-9)
        assertEquals(.5, lunarIlluminatedFraction(.75, Double.NaN), 1e-9)
        assertEquals(0.0, lunarIlluminatedFraction(Double.NaN, null), 1e-9)
    }

    @Test fun simplifiedHemisphereOrientationIsMirrored() {
        assertEquals(1f, lunarLimbSign(.25, true), 0f)
        assertEquals(-1f, lunarLimbSign(.25, false), 0f)
        assertEquals(-1f, lunarLimbSign(.75, true), 0f)
        assertEquals(1f, lunarLimbSign(.75, false), 0f)
        assertEquals(-1f, lunarLimbSign(-.25, true), 0f)
    }
}
