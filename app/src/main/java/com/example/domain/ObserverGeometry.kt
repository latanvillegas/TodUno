package com.example.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/** Approximate geometric topocentric position, using WGS84 at zero ellipsoidal height.
 * UTC approximates UT1; no refraction, terrain, light-time or apparent sidereal correction.
 */
object ObserverGeometry {
    private const val EQUATORIAL_RADIUS_KM = 6378.137
    private const val FLATTENING = 1.0 / 298.257223563
    private const val ECCENTRICITY_SQUARED = FLATTENING * (2.0 - FLATTENING)

    data class Horizontal(val altitudeDegrees: Double, val azimuthDegrees: Double?)

    private fun wrapDegrees(degrees: Double): Double = ((degrees % 360.0) + 360.0) % 360.0

    fun greenwichSiderealDegrees(julianDayUtc: Double): Double {
        require(julianDayUtc.isFinite())
        val days = julianDayUtc - 2451545.0
        val t = days / 36525.0
        return wrapDegrees(280.46061837 + 360.98564736629 * days +
            0.000387933 * t * t - t * t * t / 38710000.0)
    }

    /** Longitude positive east, latitude positive north, azimuth clockwise from true north.
     * The equatorial position and distance must describe the same instant as julianDayUtc.
     */
    fun horizontal(
        equatorial: ReferenceTools.Equatorial,
        distanceKm: Double,
        julianDayUtc: Double,
        latitudeDegrees: Double,
        longitudeDegrees: Double
    ): Horizontal? {
        if (latitudeDegrees !in -90.0..90.0 || longitudeDegrees !in -180.0..180.0 ||
            !distanceKm.isFinite() || distanceKm <= EQUATORIAL_RADIUS_KM ||
            !julianDayUtc.isFinite() || equatorial.rightAscensionHours < 0.0 ||
            equatorial.rightAscensionHours >= 24.0 || !equatorial.rightAscensionHours.isFinite() ||
            equatorial.declinationDegrees !in -90.0..90.0) return null

        val latitude = Math.toRadians(latitudeDegrees)
        val declination = Math.toRadians(equatorial.declinationDegrees)
        val sidereal = greenwichSiderealDegrees(julianDayUtc)
        if (!sidereal.isFinite()) return null
        val hourAngle = Math.toRadians(wrapDegrees(sidereal + longitudeDegrees -
            15.0 * equatorial.rightAscensionHours))
        val sinLat = sin(latitude)
        val cosLat = cos(latitude)
        val radius = EQUATORIAL_RADIUS_KM / sqrt(1.0 - ECCENTRICITY_SQUARED * sinLat * sinLat)

        // Earth-centered vector in the observer's meridian frame, then subtract observer position.
        val x = distanceKm * cos(declination) * cos(hourAngle) - radius * cosLat
        val y = -distanceKm * cos(declination) * sin(hourAngle)
        val z = distanceKm * sin(declination) - radius * (1.0 - ECCENTRICITY_SQUARED) * sinLat
        val east = y
        val north = -sinLat * x + cosLat * z
        val up = cosLat * x + sinLat * z
        val horizontal = hypot(east, north)
        val altitude = Math.toDegrees(atan2(up, horizontal))
        if (!altitude.isFinite()) return null
        val azimuth = if (horizontal <= distanceKm * 1e-12) null
            else wrapDegrees(Math.toDegrees(atan2(east, north)))
        return Horizontal(altitude, azimuth)
    }
}
