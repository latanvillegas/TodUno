package com.example

import com.example.domain.BoundedMemoCache
import com.example.domain.LunarAstronomer
import com.example.domain.SimpleDate
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class PerformanceCacheRegressionTest {
    @Test
    fun nullIsCachedAndCapacityUsesLeastRecentlyUsedEviction() {
        val cache = BoundedMemoCache<Int, String?>(2)
        val calls = AtomicInteger()
        fun get(key: Int): String? = cache.getOrCompute(key) {
            calls.incrementAndGet()
            if (key == 1) null else key.toString()
        }
        assertNull(get(1))
        assertEquals("2", get(2))
        assertNull(get(1))
        assertEquals(2, calls.get())
        assertEquals("3", get(3))
        assertEquals(2, cache.size())
        assertNull(get(1))
        assertEquals("2", get(2))
        assertEquals(4, calls.get())
        assertEquals(2, cache.size())
    }

    @Test
    fun failedComputationCanBeRetried() {
        val cache = BoundedMemoCache<Int, String>(1)
        assertTrue(runCatching { cache.getOrCompute(1) { error("synthetic failure") } }.isFailure)
        assertEquals(0, cache.size())
        assertEquals("ok", cache.getOrCompute(1) { "ok" })
    }

    @Test
    fun concurrentRequestsShareOneComputation() {
        val pool = Executors.newFixedThreadPool(8)
        try {
            val cache = BoundedMemoCache<Int, Any>(8)
            val calls = AtomicInteger()
            val futures = List(32) {
                pool.submit(Callable {
                    cache.getOrCompute(7) {
                        calls.incrementAndGet()
                        Any()
                    }
                })
            }
            val result = futures.first().get(5, TimeUnit.SECONDS)
            futures.forEach { assertSame(result, it.get(5, TimeUnit.SECONDS)) }
            assertEquals(1, calls.get())
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun cachedEphemeridesAndEventResultsRemainConsistent() {
        val date = SimpleDate(2026, 8, 12)
        val first = LunarAstronomer.getLunarInfo(date)
        val phases = LunarAstronomer.getUpcomingMajorPhases(date)
        val events = LunarAstronomer.getUpcomingCelestialEvents(date)
        LunarAstronomer.getMonthGrid(2026, 8, date)
        assertSame(first, LunarAstronomer.getLunarInfo(date))
        assertEquals(phases, LunarAstronomer.getUpcomingMajorPhases(date))
        assertEquals(events, LunarAstronomer.getUpcomingCelestialEvents(date))
        assertTrue(phases.isNotEmpty())
        assertTrue(events.isNotEmpty())
    }
}
