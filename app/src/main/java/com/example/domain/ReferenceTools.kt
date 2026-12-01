package com.example.domain

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

enum class ConversionQuantity(val label: String) {
    LENGTH("Distancia"), ANGLE("Ángulo"), TIME("Tiempo"), TEMPERATURE("Temperatura"),
    MASS("Masa"), ENERGY("Energía"), PRESSURE("Presión"), POWER("Potencia"),
    STORAGE("Datos"), VOLTAGE("Tensión"), CURRENT("Corriente"), RESISTANCE("Resistencia"), SPEED("Velocidad")
}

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
    KELVIN(ConversionQuantity.TEMPERATURE, "K", 1.0),
    KILOGRAM(ConversionQuantity.MASS, "kg", 1.0),
    GRAM(ConversionQuantity.MASS, "g", 0.001),
    POUND(ConversionQuantity.MASS, "lb", 0.45359237),
    JOULE(ConversionQuantity.ENERGY, "J", 1.0),
    KILOJOULE(ConversionQuantity.ENERGY, "kJ", 1000.0),
    WATT_HOUR(ConversionQuantity.ENERGY, "Wh", 3600.0),
    KILOWATT_HOUR(ConversionQuantity.ENERGY, "kWh", 3600000.0),
    PASCAL(ConversionQuantity.PRESSURE, "Pa", 1.0),
    KILOPASCAL(ConversionQuantity.PRESSURE, "kPa", 1000.0),
    BAR(ConversionQuantity.PRESSURE, "bar", 100000.0),
    ATMOSPHERE(ConversionQuantity.PRESSURE, "atm", 101325.0),
    WATT(ConversionQuantity.POWER, "W", 1.0),
    KILOWATT(ConversionQuantity.POWER, "kW", 1000.0),
    MEGAWATT(ConversionQuantity.POWER, "MW", 1000000.0),
    BYTE(ConversionQuantity.STORAGE, "B", 1.0),
    BIT(ConversionQuantity.STORAGE, "bit", 0.125),
    KILOBYTE(ConversionQuantity.STORAGE, "kB", 1000.0),
    MEGABYTE(ConversionQuantity.STORAGE, "MB", 1000000.0),
    GIGABYTE(ConversionQuantity.STORAGE, "GB", 1000000000.0),
    KIBIBYTE(ConversionQuantity.STORAGE, "KiB", 1024.0),
    MEBIBYTE(ConversionQuantity.STORAGE, "MiB", 1048576.0),
    GIBIBYTE(ConversionQuantity.STORAGE, "GiB", 1073741824.0),
    VOLT(ConversionQuantity.VOLTAGE, "V", 1.0),
    MILLIVOLT(ConversionQuantity.VOLTAGE, "mV", 0.001),
    KILOVOLT(ConversionQuantity.VOLTAGE, "kV", 1000.0),
    AMPERE(ConversionQuantity.CURRENT, "A", 1.0),
    MILLIAMPERE(ConversionQuantity.CURRENT, "mA", 0.001),
    MICROAMPERE(ConversionQuantity.CURRENT, "µA", 0.000001),
    OHM(ConversionQuantity.RESISTANCE, "Ω", 1.0),
    KILOOHM(ConversionQuantity.RESISTANCE, "kΩ", 1000.0),
    MEGAOHM(ConversionQuantity.RESISTANCE, "MΩ", 1000000.0),
    METRE_PER_SECOND(ConversionQuantity.SPEED, "m/s", 1.0),
    KILOMETRE_PER_HOUR(ConversionQuantity.SPEED, "km/h", 1.0 / 3.6),
    MILE_PER_HOUR(ConversionQuantity.SPEED, "mph", 0.44704),
    KNOT(ConversionQuantity.SPEED, "kn", 1852.0 / 3600.0)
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
