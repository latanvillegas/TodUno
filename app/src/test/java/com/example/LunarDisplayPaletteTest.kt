package com.example

import com.example.ui.components.lunarDisplayRgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarDisplayPaletteTest {
    @Test fun goldAndBlueAreVisualOnlyAndRemainWithinRgb() {
        val sample = 0xB0B0B0
        val day = lunarDisplayRgb(sample, 1.0, 1.0)
        val night = lunarDisplayRgb(sample, .035, -1.0)
        fun red(x: Int) = (x ushr 16) and 255
        fun green(x: Int) = (x ushr 8) and 255
        fun blue(x: Int) = x and 255
        assertTrue(red(day) > green(day) && green(day) > blue(day))
        assertTrue(blue(night) > green(night) && green(night) > red(night))
        assertTrue(red(day)+green(day)+blue(day) > red(night)+green(night)+blue(night))
        assertEquals(0, day ushr 24)
        assertEquals(0, night ushr 24)
        assertTrue(red(lunarDisplayRgb(0xFFFFFF,1.0,1.0)) <= 255)
    }
}
