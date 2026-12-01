package com.example

import com.example.domain.ParallelTimer
import org.junit.Assert.*
import org.junit.Test

class ParallelTimerTest {
    @Test fun sameBootIgnoresWallChangesAndSupportsPause() {
        val timer = ParallelTimer("id", "Test", 60000, 60000).start(1000, 100000, 1)
        assertEquals(30000L, timer.remaining(31000, 999999, 1))
        val paused = timer.pause(31000, 999999, 1)
        assertFalse(paused.running)
        assertEquals(30000L, paused.remaining(999999, 1, 1))
    }
    @Test fun rebootRecoveryUsesBoundedWallTime() {
        val timer = ParallelTimer("id", "Test", 60000, 60000).start(1000, 100000, 1)
        val recovered = timer.recover(500, 145000, 2)
        assertEquals(15000L, recovered.remaining(500, 145000, 2))
        assertEquals(0L, recovered.remaining(16000, 160000, 2))
    }
}
