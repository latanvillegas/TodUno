package com.example

import com.example.ui.screens.ResultMotionEvent
import com.example.ui.screens.ResultMotionFrame
import com.example.ui.screens.ResultMotionKind
import com.example.ui.screens.resultMotionFor
import com.example.ui.screens.resultMotionFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CalculatorResultMotionTest {
    @Test fun resultUpdatesAndConfirmationAreDifferentEvents() {
        val initial = ResultMotionEvent("0", 0)
        val changed = ResultMotionEvent("5", 0)
        val confirmed = ResultMotionEvent("5", 1)
        assertNull(resultMotionFor(initial, initial, true))
        assertEquals(ResultMotionKind.UPDATE, resultMotionFor(initial, changed, true))
        assertEquals(ResultMotionKind.CONFIRM, resultMotionFor(changed, confirmed, true))
        assertEquals(ResultMotionKind.CONFIRM,
            resultMotionFor(confirmed, confirmed.copy(confirmation = 2), true))
        assertEquals(ResultMotionKind.ERROR,
            resultMotionFor(confirmed, ResultMotionEvent("Error", 2), true))
        assertNull(resultMotionFor(initial, confirmed, false))
    }

    @Test fun motionHasVisibleIntermediateFramesAndReturnsToRest() {
        val rest = ResultMotionFrame()
        for (kind in ResultMotionKind.entries) {
            assertEquals(rest, resultMotionFrame(kind, 1f))
            assertEquals(rest, resultMotionFrame(kind, 2f))
            assertEquals(rest, resultMotionFrame(kind, Float.NaN))
            assertTrue(resultMotionFrame(kind, .2f) != rest)
            for (step in 0..100) {
                val f = resultMotionFrame(kind, step / 100f)
                assertTrue(f.scale in .85f..1.04f)
                assertTrue(abs(f.xDp) <= 4f && abs(f.yDp) <= 5f)
                assertTrue(abs(f.rotationX) <= 12f)
                assertTrue(f.depthFactor in 1f..1.65f)
            }
        }
        assertTrue(ResultMotionKind.CONFIRM.durationMs > ResultMotionKind.UPDATE.durationMs)
        assertTrue(resultMotionFrame(ResultMotionKind.CONFIRM, .2f).depthFactor >
            resultMotionFrame(ResultMotionKind.UPDATE, .2f).depthFactor)
    }
}
