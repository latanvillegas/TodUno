package com.example.domain

/** Topocentric geometric centre crossings, no refraction or terrain. */
object LunarLocalEvents {
    data class Events(val riseMillis: Long?, val setMillis: Long?)
    fun horizontalAt(epochMillis: Long, latitude: Double, longitude: Double): ObserverGeometry.Horizontal {
        val jd = 2440587.5 + epochMillis / 86400000.0
        val ephemeris = LunarAstronomer.ephemerisAt(jd)
        val eq = ReferenceTools.equatorial(ephemeris.longitudeDeg, ephemeris.latitudeDeg, jd)
        return requireNotNull(ObserverGeometry.horizontal(eq, ephemeris.distanceKm, jd, latitude, longitude))
    }
    fun calculate(day: SolarDayEvents.CivilDay, latitude: Double, longitude: Double): Events? {
        // Leave one day at each end for the boundary sample.
        if (day.date.year !in 1801..2199 || latitude !in -90.0..90.0 ||
            longitude !in -180.0..180.0 || day.endMillis <= day.startMillis ||
            day.endMillis - day.startMillis > 172800000L) return null
        fun above(at: Long) = horizontalAt(at, latitude, longitude).altitudeDegrees >= 0.0
        var rise: Long? = null
        var set: Long? = null
        var left = day.startMillis - 1L
        var previous = above(left)
        while (left < day.endMillis) {
            val right = minOf(day.endMillis, left + 60000L)
            val next = above(right)
            if (next != previous) {
                var low = left
                var high = right
                while (high - low > 1000L) {
                    val mid = low + (high - low) / 2
                    if (above(mid) == previous) low = mid else high = mid
                }
                if (high in day.startMillis until day.endMillis) {
                    if (next && rise == null) rise = high
                    if (!next && set == null) set = high
                }
            }
            if (rise != null && set != null) break
            left = right
            previous = next
        }
        return Events(rise, set)
    }
}
