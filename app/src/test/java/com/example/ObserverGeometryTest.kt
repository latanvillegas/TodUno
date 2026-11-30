package com.example

import com.example.domain.ObserverGeometry
import com.example.domain.ReferenceTools
import org.junit.Assert.*
import org.junit.Test

class ObserverGeometryTest {
    private val jd = 2451545.0
    private val siderealRa = 280.46061837 / 15.0
    private val distance = 384400.0

    @Test fun j2000SiderealAnchor() {
        assertEquals(280.46061837, ObserverGeometry.greenwichSiderealDegrees(jd), 1e-9)
    }

    @Test fun zenithHasNoUniqueAzimuth() {
        val p = ObserverGeometry.horizontal(ReferenceTools.Equatorial(siderealRa, 0.0), distance, jd, 0.0, 0.0)!!
        assertEquals(90.0, p.altitudeDegrees, 1e-9)
        assertNull(p.azimuthDegrees)
    }

    @Test fun parallaxLowersGeometricHorizonAndPreservesEastWest() {
        val east = ObserverGeometry.horizontal(ReferenceTools.Equatorial(siderealRa + 6.0 - 24.0, 0.0), distance, jd, 0.0, 0.0)!!
        val west = ObserverGeometry.horizontal(ReferenceTools.Equatorial(siderealRa - 6.0, 0.0), distance, jd, 0.0, 0.0)!!
        val expected = -Math.toDegrees(kotlin.math.atan2(6378.137, distance))
        assertEquals(expected, east.altitudeDegrees, 1e-8)
        assertEquals(expected, west.altitudeDegrees, 1e-8)
        assertEquals(90.0, east.azimuthDegrees!!, 1e-8)
        assertEquals(270.0, west.azimuthDegrees!!, 1e-8)
    }

    @Test fun eastLongitudeAndPoles() {
        val target = ReferenceTools.Equatorial((siderealRa + 2.0) % 24.0, 0.0)
        assertEquals(90.0, ObserverGeometry.horizontal(target, distance, jd, 0.0, 30.0)!!.altitudeDegrees, 1e-9)
        val polar = ObserverGeometry.horizontal(ReferenceTools.Equatorial(0.0, 90.0), distance, jd, 90.0, 0.0)!!
        assertEquals(90.0, polar.altitudeDegrees, 1e-9)
        assertNull(polar.azimuthDegrees)
    }

    @Test fun invalidInputRejected() {
        val equatorial = ReferenceTools.Equatorial(0.0, 0.0)
        assertNull(ObserverGeometry.horizontal(equatorial, distance, jd, 91.0, 0.0))
        assertNull(ObserverGeometry.horizontal(equatorial, distance, jd, 0.0, -181.0))
        assertNull(ObserverGeometry.horizontal(equatorial, distance, Double.NaN, 0.0, 0.0))
        assertNull(ObserverGeometry.horizontal(equatorial, 1000.0, jd, 0.0, 0.0))
        assertNull(ObserverGeometry.horizontal(ReferenceTools.Equatorial(0.0, 91.0), distance, jd, 0.0, 0.0))
    }
}
