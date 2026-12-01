package com.example

import com.example.domain.ReferenceTools
import com.example.domain.ReferenceUnit
import org.junit.Assert.*
import org.junit.Test

class ReferenceToolsTest {
    @Test fun exactUnitAnchors() {
        assertEquals(1000.0, ReferenceTools.convert(1.0, ReferenceUnit.KILOMETRE, ReferenceUnit.METRE)!!, 0.0)
        assertEquals(149597870.7, ReferenceTools.convert(1.0, ReferenceUnit.AU, ReferenceUnit.KILOMETRE)!!, 1e-8)
        assertEquals(Math.PI, ReferenceTools.convert(180.0, ReferenceUnit.DEGREE, ReferenceUnit.RADIAN)!!, 1e-12)
        assertEquals(86400.0, ReferenceTools.convert(1.0, ReferenceUnit.DAY, ReferenceUnit.SECOND)!!, 0.0)
    }
    @Test fun engineeringUnitAnchors() {
        assertEquals(3600000.0, ReferenceTools.convert(1.0, ReferenceUnit.KILOWATT_HOUR, ReferenceUnit.JOULE)!!, 0.0)
        assertEquals(101.325, ReferenceTools.convert(1.0, ReferenceUnit.ATMOSPHERE, ReferenceUnit.KILOPASCAL)!!, 1e-12)
        assertEquals(1024.0, ReferenceTools.convert(1.0, ReferenceUnit.KIBIBYTE, ReferenceUnit.BYTE)!!, 0.0)
        assertEquals(1000.0, ReferenceTools.convert(1.0, ReferenceUnit.KILOBYTE, ReferenceUnit.BYTE)!!, 0.0)
        assertEquals(1.0, ReferenceTools.convert(1000.0, ReferenceUnit.MILLIAMPERE, ReferenceUnit.AMPERE)!!, 1e-12)
        assertEquals(10.0, ReferenceTools.convert(36.0, ReferenceUnit.KILOMETRE_PER_HOUR, ReferenceUnit.METRE_PER_SECOND)!!, 1e-12)
        assertNull(ReferenceTools.convert(1.0, ReferenceUnit.VOLT, ReferenceUnit.AMPERE))
    }

    @Test fun affineTemperatures() {
        assertEquals(32.0, ReferenceTools.convert(0.0, ReferenceUnit.CELSIUS, ReferenceUnit.FAHRENHEIT)!!, 1e-10)
        assertEquals(100.0, ReferenceTools.convert(212.0, ReferenceUnit.FAHRENHEIT, ReferenceUnit.CELSIUS)!!, 1e-10)
        assertNull(ReferenceTools.convert(-1.0, ReferenceUnit.KELVIN, ReferenceUnit.CELSIUS))
    }
    @Test fun invalidValuesFailClosed() {
        assertEquals(1.5, ReferenceTools.parseNumber("1,5")!!, 0.0)
        for (bad in listOf("NaN", "Infinity", "1e999", "1,2.3", "", "0x1p2")) assertNull(ReferenceTools.parseNumber(bad))
        assertNull(ReferenceTools.convert(Double.MAX_VALUE, ReferenceUnit.AU, ReferenceUnit.METRE))
        assertNull(ReferenceTools.convert(1.0, ReferenceUnit.KILOMETRE, ReferenceUnit.HOUR))
    }
    @Test fun equatorialRotationAtJ2000() {
        val vernal = ReferenceTools.equatorial(0.0, 0.0, 2451545.0)
        assertEquals(0.0, vernal.rightAscensionHours, 1e-10)
        assertEquals(0.0, vernal.declinationDegrees, 1e-10)
        val solstice = ReferenceTools.equatorial(90.0, 0.0, 2451545.0)
        assertEquals(6.0, solstice.rightAscensionHours, 1e-10)
        assertEquals(23.439291111, solstice.declinationDegrees, 1e-9)
    }
}
