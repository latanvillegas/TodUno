package com.example.domain

import kotlin.math.floor

/** Horizon obstruction is a user-supplied angular elevation, not a terrain database. */
data class ObservationHorizon(val north: Double, val east: Double, val south: Double, val west: Double) {
    init { require(listOf(north, east, south, west).all { it in -10.0..90.0 }) }
    fun obstructionAt(azimuth: Double): Double {
        require(azimuth.isFinite())
        val angle = ((azimuth % 360.0) + 360.0) % 360.0 / 90.0
        val index = floor(angle).toInt()
        val values = listOf(north, east, south, west)
        return values[index] + (values[(index + 1) % 4] - values[index]) * (angle - index)
    }
    fun clearance(altitude: Double, azimuth: Double): Double = altitude - obstructionAt(azimuth)
}

data class WeatherConditions(val cloudPercent: Double, val visibilityMeters: Double, val precipitationMm: Double) {
    init { require(cloudPercent in 0.0..100.0 && visibilityMeters in 0.0..200000.0 && precipitationMm in 0.0..1000.0) }
}

/** Parse actual provider forecast values for the exact selected UTC hour. No synthetic defaults. */
object ObservationWeather {
    data class Forecast(val utcHour: String, val latitude: Double, val longitude: Double, val conditions: WeatherConditions)
    fun parse(raw: String, date: SimpleDate, hour: Int, lat: Double, lon: Double): Forecast {
        require(raw.length <= 1024 * 1024 && hour in 0..23 && lat in -90.0..90.0 && lon in -180.0..180.0)
        val root = org.json.JSONObject(raw)
        require(root.opt("utc_offset_seconds") is Number && root.getInt("utc_offset_seconds") == 0)
        val gridLat = root.getDouble("latitude")
        val gridLon = root.getDouble("longitude")
        val deltaLon = kotlin.math.abs(((gridLon - lon + 540.0) % 360.0) - 180.0)
        require(gridLat in -90.0..90.0 && gridLon in -180.0..180.0 &&
            kotlin.math.abs(gridLat - lat) <= 0.5 && deltaLon <= 0.5) { "Pronóstico de otra ubicación" }
        val hourly = root.getJSONObject("hourly")
        val units = root.getJSONObject("hourly_units")
        require(units.getString("cloud_cover") == "%" && units.getString("visibility") == "m" &&
            units.getString("precipitation") == "mm")
        val times = hourly.getJSONArray("time")
        require(times.length() in 1..744)
        val target = date.storageKey + "T" + "%02d:00".format(java.util.Locale.US, hour)
        val i = (0 until times.length()).firstOrNull { times.getString(it) == target }
            ?: error("No hay pronóstico para la hora seleccionada")
        fun number(key: String): Double {
            val values = hourly.getJSONArray(key)
            require(values.length() == times.length())
            val value = values.opt(i)
            require(value is Number)
            return value.toDouble()
        }
        return Forecast(target, gridLat, gridLon,
            WeatherConditions(number("cloud_cover"), number("visibility"), number("precipitation")))
    }
}
