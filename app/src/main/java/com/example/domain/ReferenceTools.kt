package com.example.domain

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

enum class ConversionQuantity { LENGTH, ANGLE, TIME, TEMPERATURE }

/** Linear units use SI factors; temperatures are affine and checked against absolute zero. */
enum class ReferenceUnit(val quantity: ConversionQuantity, val symbol: String,
    val scale: Double, val offset: Double = 0.0) {
    METRE(ConversionQuantity.LENGTH, "m", 1.0),
    KILOMETRE(ConversionQuantity.LENGTH, "km", 1000.0),
    MILE(ConversionQuantity.LENGTH, "mi", 1609.344),
    AU(ConversionQuantity.LENGTH, "au", 149597870700.0),
    LIGHT_SECOND(ConversionQuantity.LENGTH, "s-luz", 299792458.0),
    DEGREE(ConversionQuantity.ANGLE, "°", PI / 180.0),
    RADIAN(ConversionQuantity.ANGLE, "rad", 1.0),
    ARCMINUTE(ConversionQuantity.ANGLE, "′", PI / 10800.0),
    ARCSECOND(ConversionQuantity.ANGLE, "″", PI / 648000.0),
    SECOND(ConversionQuantity.TIME, "s", 1.0),
    MINUTE(ConversionQuantity.TIME, "min", 60.0),
    HOUR(ConversionQuantity.TIME, "h", 3600.0),
    DAY(ConversionQuantity.TIME, "d", 86400.0),
    CELSIUS(ConversionQuantity.TEMPERATURE, "°C", 1.0, 273.15),
    FAHRENHEIT(ConversionQuantity.TEMPERATURE, "°F", 5.0 / 9.0, 273.15 - 32.0 * 5.0 / 9.0),
    KELVIN(ConversionQuantity.TEMPERATURE, "K", 1.0)
}

object ReferenceTools {
    const val AU_KM = 149597870.7
    const val LIGHT_KM_PER_SECOND = 299792.458

    fun parseNumber(text: String): Double? {
        val value = text.trim()
        if (value.length !in 1..64 || !Regex("[+-]?(?:[0-9]+(?:[.,][0-9]*)?|[.,][0-9]+)(?:[eE][+-]?[0-9]+)?").matches(value)) return null
        return value.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    fun convert(value: Double, from: ReferenceUnit, to: ReferenceUnit): Double? {
        if (!value.isFinite() || from.quantity != to.quantity) return null
        val base = value * from.scale + from.offset
        if (!base.isFinite() || (from.quantity == ConversionQuantity.TEMPERATURE && base < -1e-10)) return null
        val normalized = if (from.quantity == ConversionQuantity.TEMPERATURE) base.coerceAtLeast(0.0) else base
        return ((normalized - to.offset) / to.scale).takeIf { it.isFinite() }
    }

    data class Equatorial(val rightAscensionHours: Double, val declinationDegrees: Double)

    /** Mean-obliquity rotation, geocentric, approximate. No observer location or local visibility. */
    fun equatorial(longitudeDegrees: Double, latitudeDegrees: Double, julianDay: Double): Equatorial {
        require(longitudeDegrees.isFinite() && latitudeDegrees in -90.0..90.0 && julianDay.isFinite())
        val t = (julianDay - 2451545.0) / 36525.0
        val epsilon = Math.toRadians(23.439291111 - 0.013004167 * t - 0.000000164 * t * t + 0.000000504 * t * t * t)
        val lambda = Math.toRadians(longitudeDegrees)
        val beta = Math.toRadians(latitudeDegrees)
        val x = cos(beta) * cos(lambda)
        val y = cos(beta) * sin(lambda) * cos(epsilon) - sin(beta) * sin(epsilon)
        val z = cos(beta) * sin(lambda) * sin(epsilon) + sin(beta) * cos(epsilon)
        val ra = (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
        return Equatorial(ra / 15.0, Math.toDegrees(asin(z.coerceIn(-1.0, 1.0))))
    }
}
