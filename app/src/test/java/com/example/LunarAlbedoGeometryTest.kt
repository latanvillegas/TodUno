package com.example

import com.example.ui.components.lunarMapCoordinates
import com.example.ui.components.lunarTextureBrightness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarAlbedoGeometryTest {
    @Test fun nearSideCenterAndPoles() {
        assertEquals(.5, lunarMapCoordinates(0.0, 0.0, 1.0).first, 1e-9)
        assertEquals(.5, lunarMapCoordinates(0.0, 0.0, 1.0).second, 1e-9)
        assertEquals(.75, lunarMapCoordinates(1.0, 0.0, 0.0).first, 1e-9)
        assertEquals(.25, lunarMapCoordinates(-1.0, 0.0, 0.0).first, 1e-9)
        assertEquals(0.0, lunarMapCoordinates(0.0, 1.0, 0.0).second, 1e-9)
    }

    @Test fun neutralLightingIsBounded() {
        assertEquals(.035, lunarTextureBrightness(-1.0, 1.0), 1e-9)
        assertEquals(1.0, lunarTextureBrightness(1.0, 1.0), 1e-9)
        assertTrue(lunarTextureBrightness(.2, 1.0) in .035..1.0)
    }
}
