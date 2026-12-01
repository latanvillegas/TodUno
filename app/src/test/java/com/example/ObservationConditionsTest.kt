package com.example

import com.example.domain.ObservationHorizon
import org.junit.Assert.*
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [36])
class ObservationConditionsTest {
    @Test fun actualForecastHourAndGridAreValidated() {
        val raw = """{"latitude":-8.1,"longitude":-79.0,"utc_offset_seconds":0,"hourly_units":{"cloud_cover":"%","visibility":"m","precipitation":"mm"},"hourly":{"time":["2026-12-01T12:00"],"cloud_cover":[73],"visibility":[8000],"precipitation":[0.2]}}"""
        val date = com.example.domain.SimpleDate(2026,12,1)
        val forecast = com.example.domain.ObservationWeather.parse(raw, date, 12, -8.1, -79.0)
        assertEquals(73.0, forecast.conditions.cloudPercent, 0.0)
        assertEquals(8000.0, forecast.conditions.visibilityMeters, 0.0)
        assertTrue(runCatching { com.example.domain.ObservationWeather.parse(raw, date, 13, -8.1, -79.0) }.isFailure)
        assertTrue(runCatching { com.example.domain.ObservationWeather.parse(raw, date, 12, 0.0, 0.0) }.isFailure)
    }
    @Test fun interpolatesAndWrapsHorizon() {
        val h = ObservationHorizon(0.0, 20.0, 10.0, 30.0)
        assertEquals(10.0, h.obstructionAt(45.0), 1e-12)
        assertEquals(15.0, h.obstructionAt(315.0), 1e-12)
        assertEquals(0.0, h.obstructionAt(360.0), 1e-12)
        assertEquals(-5.0, h.clearance(5.0, 45.0), 1e-12)
    }
}
