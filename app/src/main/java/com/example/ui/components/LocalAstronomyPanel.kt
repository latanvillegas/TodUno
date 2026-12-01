package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.LocalAstronomy
import com.example.domain.ReferenceTools
import com.example.ui.SeleniaUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
internal fun LocalAstronomyPanel(state: SeleniaUiState) {
    val fallback = rememberObserverCoordinates()
    val coordinates = LocalObserverCoordinates.current ?: fallback
    var latitudeRaw by coordinates.latitude
    var longitudeRaw by coordinates.longitude
    var hourRaw by rememberSaveable { mutableStateOf("12") }
    var request by rememberSaveable { mutableStateOf(0) }
    var elevationRaw by rememberSaveable { mutableStateOf("0") }
    var north by rememberSaveable { mutableStateOf("0") }
    var east by rememberSaveable { mutableStateOf("0") }
    var south by rememberSaveable { mutableStateOf("0") }
    var west by rememberSaveable { mutableStateOf("0") }
    var showConditions by rememberSaveable { mutableStateOf(false) }
    val elevation = ReferenceTools.parseNumber(elevationRaw)?.takeIf { it in -500.0..9000.0 }
    val heights = listOf(north, east, south, west).map { ReferenceTools.parseNumber(it)?.takeIf { value -> value in -10.0..90.0 } }
    val horizonProfile = if (heights.all { it != null }) com.example.domain.ObservationHorizon(
        heights[0]!!, heights[1]!!, heights[2]!!, heights[3]!!) else null
    val lat = ReferenceTools.parseNumber(latitudeRaw)?.takeIf { it in -90.0..90.0 }
    val lon = ReferenceTools.parseNumber(longitudeRaw)?.takeIf { it in -180.0..180.0 }
    val hour = hourRaw.toIntOrNull()?.takeIf { it in 0..23 }
    val date = state.selectedDate
    val supported = date.year in 1800..2200
    val planets by key(date, hour, lat, lon, elevation) {
        produceState<Result<List<LocalAstronomy.Planet>>?>(null) {
            if (supported && hour != null && lat != null && lon != null && elevation != null) value = withContext(Dispatchers.Default) {
                runCatching { LocalAstronomy.planets(date, hour, lat, lon, elevation) }
            }
        }
    }
    val apsides by key(date) {
        produceState<Result<List<LocalAstronomy.Apsis>>?>(null) {
            if (supported) value = withContext(Dispatchers.Default) { runCatching { LocalAstronomy.apsides(date) } }
        }
    }
    val eclipses by key(date, lat, lon, elevation, request) {
        produceState<Result<LocalAstronomy.EclipseResults>?>(null) {
            if (request > 0 && supported && lat != null && lon != null && elevation != null) {
                value = withContext(Dispatchers.Default) { runCatching { LocalAstronomy.eclipses(date, lat, lon, elevation) } }
            }
        }
    }
    CosmicReferenceCard(Modifier.fillMaxWidth().testTag("local_astronomy_panel")) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Efemérides y eclipses locales", style = MaterialTheme.typography.titleLarge)
            Text(date.formatSpanishLong() + " · UTC")
            Text("Astronomy Engine v2.1.19 · coordenadas y altura manuales. El perfil del horizonte y el pronóstico son independientes de la efeméride.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(latitudeRaw, { if (it.length <= 64) { latitudeRaw = it; request = 0 } },
                label = { Text("Latitud") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(longitudeRaw, { if (it.length <= 64) { longitudeRaw = it; request = 0 } },
                label = { Text("Longitud") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(hourRaw, { if (it.length <= 2) hourRaw = it }, label = { Text("Hora UTC (0–23)") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            TextButton(onClick = { showConditions = !showConditions }) { Text(if (showConditions) "Ocultar condiciones" else "Altitud, obstáculos y meteorología") }
            if (showConditions) {
                OutlinedTextField(elevationRaw, { if (it.length <= 12) { elevationRaw = it; request = 0 } },
                    label = { Text("Elevación del observador (m)") }, singleLine = true,
                    isError = elevation == null, modifier = Modifier.fillMaxWidth())
                Text("Altura angular del horizonte por dirección, medida o estimada por ti (°). Interpolación entre cuatro puntos.",
                    style = MaterialTheme.typography.bodySmall)
                listOf(Triple("Norte", north, { v: String -> north = v }), Triple("Este", east, { v: String -> east = v }),
                    Triple("Sur", south, { v: String -> south = v }), Triple("Oeste", west, { v: String -> west = v })).forEach { (label, value, setter) ->
                    OutlinedTextField(value, { if (it.length <= 12) setter(it) }, label = { Text(label) },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        isError = ReferenceTools.parseNumber(value)?.let { it in -10.0..90.0 } != true)
                }
                if (supported && lat != null && lon != null && hour != null)
                    ObservationWeatherPanel(date, hour, lat, lon)
            }
            if (!supported) Text("Fecha fuera del intervalo admitido (1800–2200).", color = MaterialTheme.colorScheme.error)
            else if (lat == null || lon == null || hour == null || elevation == null) Text("Introduce coordenadas y hora válidas.")
            else {
                Text("Planetas · altura / azimut / distancia", style = MaterialTheme.typography.titleMedium)
                planets?.getOrNull()?.forEach { planet ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(planet.name, modifier = Modifier.weight(1f))
                        Text("%+.1f° / %.1f° / %.3f au".format(Locale.US, planet.altitude, planet.azimuth, planet.distanceAu),
                            style = MaterialTheme.typography.bodySmall)
                    }
                    if (showConditions) horizonProfile?.let { profile ->
                        val clearance = profile.clearance(planet.altitude, planet.azimuth)
                        Text(if (clearance > 0.0) "Sobre el perfil del horizonte: %+.1f°".format(Locale.US, clearance)
                            else "Obstruido según perfil: %.1f°".format(Locale.US, clearance),
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (planets == null) Text("Calculando posiciones…")
                if (planets?.isFailure == true) Text("No se pudieron calcular las posiciones.", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { request++ }) { Text("Buscar próximos eclipses locales") }
                if (request > 0 && eclipses == null) Text("Calculando eclipses…")
                if (eclipses?.isFailure == true) Text("No se pudo calcular el eclipse.", color = MaterialTheme.colorScheme.error)
                eclipses?.getOrNull()?.let { result ->
                    Text("Próximo solar local · " + result.solar.kind, style = MaterialTheme.typography.titleMedium)
                    Text(result.solar.peak)
                    Text(result.solar.detail, style = MaterialTheme.typography.bodySmall)
                    Text("Próximo lunar global · " + result.lunar.kind, style = MaterialTheme.typography.titleMedium)
                    Text(result.lunar.peak)
                    Text(result.lunar.detail, style = MaterialTheme.typography.bodySmall)
                    if (showConditions) horizonProfile?.let { profile ->
                        Text("Despeje al máximo solar: %+.1f° · lunar: %+.1f°".format(Locale.US,
                            profile.clearance(result.solar.peakAltitude, result.solar.peakAzimuth),
                            profile.clearance(result.lunar.peakAltitude, result.lunar.peakAzimuth)),
                            style = MaterialTheme.typography.bodySmall)
                    }
                    Text("La altura geométrica no garantiza observación real. Nunca observes el Sol sin protección solar certificada.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            apsides?.getOrNull()?.forEach {
                Text(it.kind + " · " + "%.0f km".format(Locale.US, it.distanceKm))
                Text(it.time, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
