package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.renderLunarTexture
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class LunarTextureResourceRegressionTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun brightness(pixel: Int): Int =
        Color.red(pixel) + Color.green(pixel) + Color.blue(pixel)

    @Test fun packagedMapsRenderAtBothInstrumentSizes() = runBlocking {
        for (compact in listOf(true, false)) {
            val state = renderLunarTexture(context, .5, 100.0, true, compact)
            assertTrue(state.finished)
            assertTrue(state.reliefApplied)
            assertNotNull(state.image)
            val bitmap = checkNotNull(state.image).asAndroidBitmap()
            val size = if (compact) 128 else 512
            assertEquals(size, bitmap.width)
            assertEquals(size, bitmap.height)
            assertEquals(0, Color.alpha(bitmap.getPixel(0, 0)))
            assertEquals(255, Color.alpha(bitmap.getPixel(size / 2, size / 2)))
            assertTrue(brightness(bitmap.getPixel(size / 2, size / 2)) > 0)
        }
    }

    @Test fun sameSurfaceIsDarkerAtNewMoonAndWaxingSideIsIlluminated() = runBlocking {
        suspend fun disk(phase: Double, percent: Double): Bitmap =
            checkNotNull(renderLunarTexture(context, phase, percent, true, compact = true).image)
                .asAndroidBitmap()
        val full = disk(.5, 100.0)
        val newMoon = disk(0.0, 0.0)
        assertTrue(brightness(full.getPixel(64, 64)) > brightness(newMoon.getPixel(64, 64)))
        val quarter = disk(.25, 50.0)
        assertTrue(brightness(quarter.getPixel(96, 64)) > brightness(quarter.getPixel(32, 64)))
    }

    @Test fun southRotatesTheSamePhaseAndTerrainByHalfTurn() = runBlocking {
        val north = checkNotNull(renderLunarTexture(context, .25, 50.0, true, compact = true).image)
            .asAndroidBitmap()
        val south = checkNotNull(renderLunarTexture(context, .25, 50.0, false, compact = true).image)
            .asAndroidBitmap()
        for (x in listOf(40, 64, 90)) for (y in listOf(40, 64, 90)) {
            val a = north.getPixel(x, y)
            val b = south.getPixel(127 - x, 127 - y)
            assertEquals(Color.alpha(a), Color.alpha(b))
            assertTrue(abs(Color.red(a) - Color.red(b)) <= 2)
            assertTrue(abs(Color.green(a) - Color.green(b)) <= 2)
            assertTrue(abs(Color.blue(a) - Color.blue(b)) <= 2)
        }
    }
}
