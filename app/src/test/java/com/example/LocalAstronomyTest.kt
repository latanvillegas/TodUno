package com.example

import com.example.domain.LocalAstronomy
import com.example.domain.SimpleDate
import org.junit.Assert.*
import org.junit.Test

class LocalAstronomyTest {
    @Test fun planetCoordinatesWithinPhysicalRanges() {
        val planets = LocalAstronomy.planets(SimpleDate(2026, 12, 1), 12, -8.1, -79.0)
        assertEquals(7, planets.size)
        planets.forEach {
            assertTrue(it.altitude in -90.0..90.0)
            assertTrue(it.azimuth in 0.0..360.0)
            assertTrue(it.distanceAu > 0.0 && it.distanceAu.isFinite())
        }
        val apsides = LocalAstronomy.apsides(SimpleDate(2026, 12, 1))
        assertEquals(setOf("Perigeo", "Apogeo"), apsides.map { it.kind }.toSet())
        assertTrue(apsides.first { it.kind == "Perigeo" }.distanceKm < apsides.first { it.kind == "Apogeo" }.distanceKm)
    }
}
