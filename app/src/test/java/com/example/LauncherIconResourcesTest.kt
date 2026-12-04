package com.example

import android.content.Context
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class LauncherIconResourcesTest {
    @Test
    @Config(sdk = [24], qualifiers = "mdpi")
    fun legacyIconsRetainSizeAndSpectralPalette() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (id in listOf(R.mipmap.ic_launcher, R.mipmap.ic_launcher_round)) {
            val bitmap = (context.getDrawable(id) as BitmapDrawable).bitmap
            assertEquals(48, bitmap.width)
            assertEquals(48, bitmap.height)
            var cyan = 0
            var gold = 0
            var pureBlack = 0
            val spectralDots = mutableSetOf<Int>()
            val dotColors = listOf(0xFF3AA0FF.toInt(), 0xFF00FFD0.toInt(), 0xFFB388FF.toInt())
            for (y in 0 until bitmap.height) for (x in 0 until bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                if (android.graphics.Color.alpha(pixel) < 240) continue
                val r = android.graphics.Color.red(pixel)
                val g = android.graphics.Color.green(pixel)
                val b = android.graphics.Color.blue(pixel)
                if (r == 0 && g == 0 && b == 0) pureBlack++
                if (y >= bitmap.height * 0.65f && y <= bitmap.height * 0.76f &&
                    x >= bitmap.width * 0.55f && x <= bitmap.width * 0.80f &&
                    pixel in dotColors) spectralDots.add(pixel)
                if (r < 160 && g > 160 && b > 190) cyan++
                if (r > 220 && g > 165 && b < 130) gold++
            }
            assertTrue("Cyan must dominate the small gold accent", cyan > gold && gold > 0)
            assertTrue("Opaque pure black background", pureBlack > bitmap.width * bitmap.height / 4)
            assertEquals("All three vivid accents present", dotColors.toSet(), spectralDots)
            assertEquals(android.graphics.Color.BLACK, bitmap.getPixel(bitmap.width / 2, 2))
        }
    }

    @Test
    @Config(sdk = [36])
    fun adaptiveIconKeepsBothLayersAndThemedSilhouette() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (id in listOf(R.mipmap.ic_launcher, R.mipmap.ic_launcher_round)) {
            val icon = context.getDrawable(id) as AdaptiveIconDrawable
            assertTrue(icon.background != null)
            assertTrue(icon.foreground != null)
            assertTrue(icon.monochrome != null)
        }
    }
}
