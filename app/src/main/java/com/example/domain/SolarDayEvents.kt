package com.example.domain

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Approximate rise/set events for a civil day. UTC approximates UT1.
 * Solar coordinates: https://aa.usno.navy.mil/faq/sun_approx
 * Standard apparent-horizon convention: https://gml.noaa.gov/grad/solcalc/glossary.html
 * Accuracy is limited by the solar model (1800–2200), atmospheric conditions and terrain.
 */
object SolarDayEvents {
    private const val MINUTE_MS = 60_000L
    private const val UNIX_JULIAN_DAY = 2440587.5
    private const val DAY_MS = 86_400_000.0

    data class CivilDay(val date: SimpleDate, val startMillis: Long, val endMillis: Long)
    data class Events(val sunriseMillis: Long?, val sunsetMillis: Long?)

    fun civilDay(epochMillis: Long, zone: TimeZone): CivilDay {
        val calendar = Calendar.getInstance(zone).apply { timeInMillis = epochMillis }
        val date = SimpleDate(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH))
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val start = calendar.timeInMillis
        // Start from the original civil date, not a normalized midnight after a DST gap.
        calendar.timeInMillis = epochMillis
        calendar.add(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return CivilDay(date, start, calendar.timeInMillis)
    }

    private fun sineOfAltitude(epochMillis: Long, latitudeRadians: Double, longitudeDegrees: Double): Double {
        val jd = UNIX_JULIAN_DAY + epochMillis / DAY_MS
        val days = jd - 2451545.0
        val anomaly = Math.toRadians((357.529 + 0.98560028 * days) % 360.0)
        val longitude = Math.toRadians((280.459 + 0.98564736 * days +
            1.915 * sin(anomaly) + 0.020 * sin(2.0 * anomaly)) % 360.0)
        val obliquity = Math.toRadians(23.439 - 0.00000036 * days)
        val ra = Math.toDegrees(atan2(cos(obliquity) * sin(longitude), cos(longitude)))
        val dec = asin(sin(obliquity) * sin(longitude))
        val hourAngle = Math.toRadians((ObserverGeometry.greenwichSiderealDegrees(jd) +
            longitudeDegrees - ra) % 360.0)
        return sin(latitudeRadians) * sin(dec) +
            cos(latitudeRadians) * cos(dec) * cos(hourAngle)
    }

    /** Search actual instants, not a fixed 24h UTC interval. Only crossings within the
     * civil day are returned. Extremely brief grazing events (< one minute) can be missed.
     */
    fun calculate(day: CivilDay, latitude: Double, longitude: Double, altitudeDegrees: Double = -0.833): Events? {
        if (day.date.year !in 1800..2200 || latitude !in -90.0..90.0 ||
            longitude !in -180.0..180.0 || altitudeDegrees !in -90.0..90.0 || day.endMillis <= day.startMillis ||
            day.endMillis - day.startMillis > 172_800_000L) return null
        val lat = Math.toRadians(latitude)
        val horizonSine = sin(Math.toRadians(altitudeDegrees))
        fun above(at: Long) = sineOfAltitude(at, lat, longitude) >= horizonSine
        var sunrise: Long? = null
        var sunset: Long? = null
        var left = day.startMillis - 1
        var previous = above(left)
        while (left < day.endMillis) {
            val right = minOf(day.endMillis, left + MINUTE_MS)
            val next = above(right)
            if (next != previous) {
                var low = left
                var high = right
                while (high - low > 1000L) {
                    val mid = low + (high - low) / 2
                    if (above(mid) == previous) low = mid else high = mid
                }
                if (high >= day.startMillis && high < day.endMillis) {
                    if (next && sunrise == null) sunrise = high
                    if (!next && sunset == null) sunset = high
                }
            }
            if (sunrise != null && sunset != null) break
            left = right
            previous = next
        }
        return Events(sunrise, sunset)
    }
}
