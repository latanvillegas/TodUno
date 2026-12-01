package com.example.domain

import io.github.cosinekitty.astronomy.*

/** Astronomy Engine v2.1.19; no network, user-supplied elevation, model-based observations only. */
object LocalAstronomy {
    data class Planet(val name: String, val altitude: Double, val azimuth: Double, val distanceAu: Double)
    data class LocalEclipse(val kind: String, val peak: String, val detail: String, val peakAltitude: Double, val peakAzimuth: Double)
    data class EclipseResults(val solar: LocalEclipse, val lunar: LocalEclipse)
    data class Apsis(val kind: String, val time: String, val distanceKm: Double)
    private val planets = listOf("Mercurio" to Body.Mercury, "Venus" to Body.Venus,
        "Marte" to Body.Mars, "Júpiter" to Body.Jupiter, "Saturno" to Body.Saturn,
        "Urano" to Body.Uranus, "Neptuno" to Body.Neptune)
    private fun observer(lat: Double, lon: Double, elevation: Double): Observer {
        require(lat in -90.0..90.0 && lon in -180.0..180.0)
        require(elevation in -500.0..9000.0)
        return Observer(lat, lon, elevation)
    }
    private fun time(date: SimpleDate, hour: Int): Time {
        require(date.year in 1800..2200 && hour in 0..23 && date.month in 1..12 &&
            date.day in 1..LunarAstronomer.daysInMonth(date.year, date.month))
        return Time(date.year, date.month, date.day, hour, 0, 0.0)
    }
    private fun horizontal(body: Body, time: Time, observer: Observer): Topocentric {
        val eq = equator(body, time, observer, EquatorEpoch.OfDate, Aberration.Corrected)
        return horizon(time, observer, eq.ra, eq.dec, Refraction.None)
    }
    fun planets(date: SimpleDate, hour: Int, lat: Double, lon: Double, elevation: Double = 0.0): List<Planet> {
        val time = time(date, hour)
        val observer = observer(lat, lon, elevation)
        return planets.map { (name, body) ->
            val eq = equator(body, time, observer, EquatorEpoch.OfDate, Aberration.Corrected)
            val h = horizon(time, observer, eq.ra, eq.dec, Refraction.None)
            Planet(name, h.altitude, h.azimuth, eq.dist)
        }
    }
    private fun eclipseName(kind: EclipseKind) = when (kind) {
        EclipseKind.Penumbral -> "Penumbral"
        EclipseKind.Partial -> "Parcial"
        EclipseKind.Annular -> "Anular"
        EclipseKind.Total -> "Total"
    }
    fun eclipses(date: SimpleDate, lat: Double, lon: Double, elevation: Double = 0.0): EclipseResults {
        val start = time(date, 0)
        val observer = observer(lat, lon, elevation)
        val solar = searchLocalSolarEclipse(start, observer)
        val lunar = searchLunarEclipse(start)
        val begin = lunar.peak.addDays(-lunar.sdPenum / 1440.0)
        val duration = 2.0 * lunar.sdPenum / 1440.0
        val aboveAtStart = horizontal(Body.Moon, begin, observer).altitude > 0.0
        val riseDuring = searchAltitude(Body.Moon, observer, Direction.Rise, begin, duration, 0.0) != null
        val lunarPeak = horizontal(Body.Moon, lunar.peak, observer)
        val lunarPeakAltitude = lunarPeak.altitude
        val solarPeak = horizontal(Body.Sun, solar.peak.time, observer)
        val localLunar = if (aboveAtStart || riseDuring) "Alguna parte con centro lunar sobre el horizonte geométrico"
            else "Centro lunar bajo el horizonte durante el eclipse"
        return EclipseResults(
            LocalEclipse(eclipseName(solar.kind), solar.peak.time.toString(),
                "Inicio: " + solar.partialBegin.time + " · Fin: " + solar.partialEnd.time +
                    " · Área solar cubierta: %.1f%%".format(java.util.Locale.US, solar.obscuration * 100.0) +
                    " · Altura al máximo: %.1f°".format(java.util.Locale.US, solar.peak.altitude), solarPeak.altitude, solarPeak.azimuth),
            LocalEclipse(eclipseName(lunar.kind), lunar.peak.toString(),
                localLunar + " · Altura al máximo: %+.1f°".format(java.util.Locale.US, lunarPeakAltitude), lunarPeakAltitude, lunarPeak.azimuth)
        )
    }
    fun apsides(date: SimpleDate): List<Apsis> {
        val first = searchLunarApsis(time(date, 0))
        val second = nextLunarApsis(first)
        return listOf(first, second).map {
            Apsis(if (it.kind == ApsisKind.Pericenter) "Perigeo" else "Apogeo", it.time.toString(), it.distanceKm)
        }
    }
}
