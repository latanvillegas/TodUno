package com.example

import com.example.widget.SeleniaMoonWidgetProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class WidgetBitmapCacheRegressionTest {
    @Test
    fun compactWidgetRespectsReportedDimensions() {
        assertTrue(SeleniaMoonWidgetProvider.isCompactWidget(250, 120))
        assertTrue(SeleniaMoonWidgetProvider.isCompactWidget(320, 84))
        assertFalse(SeleniaMoonWidgetProvider.isCompactWidget(320, 120))
        assertFalse(SeleniaMoonWidgetProvider.isCompactWidget(0, 0))
    }

    @Test
    fun bitmapReuseRespectsAllVisualInputsAndDoesNotRecycleEvictedBitmaps() {
        val first = SeleniaMoonWidgetProvider.getWidgetBitmap(0.25, true, false)
        assertSame(first, SeleniaMoonWidgetProvider.getWidgetBitmap(0.25, true, false))
        assertEquals(160, first.width)
        assertEquals(160, first.height)
        val south = SeleniaMoonWidgetProvider.getWidgetBitmap(0.25, false, false)
        assertNotSame(first, south)
        val eclipse = SeleniaMoonWidgetProvider.getWidgetBitmap(0.25, false, true)
        assertNotSame(south, eclipse)
        val nextPhase = SeleniaMoonWidgetProvider.getWidgetBitmap(0.5, false, true)
        assertNotSame(eclipse, nextPhase)
        assertFalse(first.isRecycled)
        assertFalse(south.isRecycled)
        assertFalse(eclipse.isRecycled)
    }
    @Test
    fun widgetUpdatesRejectUnregisteredAndRepeatedIds() {
        assertArrayEquals(intArrayOf(2, 7), com.example.widget.ownedWidgetIds(
            intArrayOf(2, 999, 2, 7), intArrayOf(7, 2, 4)))
        assertArrayEquals(intArrayOf(), com.example.widget.ownedWidgetIds(intArrayOf(7), intArrayOf()))
    }

    @Test
    fun widgetProvidersAreNotExported() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        for (provider in listOf(SeleniaMoonWidgetProvider::class.java,
            com.example.widget.TodUnoClockWidgetProvider::class.java)) {
            val info = context.packageManager.getReceiverInfo(android.content.ComponentName(context, provider), 0)
            assertFalse(info.exported)
        }
    }
}
