package com.example

import com.example.domain.ObservationHorizon
import org.junit.Assert.*
import org.junit.Test

class ObservationConditionsTest {
    @Test fun interpolatesAndWrapsHorizon() {
        val h = ObservationHorizon(0.0, 20.0, 10.0, 30.0)
        assertEquals(10.0, h.obstructionAt(45.0), 1e-12)
        assertEquals(15.0, h.obstructionAt(315.0), 1e-12)
        assertEquals(0.0, h.obstructionAt(360.0), 1e-12)
        assertEquals(-5.0, h.clearance(5.0, 45.0), 1e-12)
    }
}
