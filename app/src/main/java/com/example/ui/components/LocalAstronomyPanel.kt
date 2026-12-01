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
    val lat = ReferenceTools.parseNumber(latitudeRaw)?.takeIf { it in -90.0..90.0 }
    val lon = ReferenceTools.parseNumber(longitudeRaw)?.takeIf { it in -180.0..180.0 }
    val hour = hourRaw.toIntOrNull()?.takeIf { it in 0..23 }
    val date = state.selectedDate
    val supported = date.year in 1800..2200
    val planets by key(date, hour, lat, lon) {
        produceState<Result<List<LocalAstronomy.Planet>>?>(null) {
            if (supported && hour != null && lat != null && lon != null) value = withContext(Dispatchers.Default) {
                runCatching { LocalAstronomy.planets(date, hour, lat, lon) }
            }
        }
    }
    val apsides by key(date) {
        produceState<Result<List<LocalAstronomy.Apsis>>?>(null) {
            if (supported) value = withContext(Dispatchers.Default) { runCatching { LocalAstronomy.apsides(date) } }
        }
    }
    val eclipses by key(date, lat, lon, request) {
        produceState<Result<LocalAstronomy.EclipseResults>?>(null) {
            if (request > 0 && supported && lat != null && lon != null) {
                value = withContext(Dispatchers.Default) { runCatching { LocalAstronomy.eclipses(date, lat, lon) } }
            }
        }
    }
    CosmicReferenceCard(Modifier.fillMaxWidth().testTag("local_astronomy_panel")) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Efemérides y eclipses locales", style = MaterialTheme.typography.titleLarge)
            Text(date.formatSpanishLong() + " · UTC")
            Text("Astronomy Engine v2.1.19 · estimaciones sin relieve ni meteorología; coordenadas manuales a nivel del mar.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(latitudeRaw, { if (it.length <= 64) { latitudeRaw = it; request = 0 } },
                label = { Text("Latitud") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(longitudeRaw, { if (it.length <= 64) { longitudeRaw = it; request = 0 } },
                label = { Text("Longitud") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(hourRaw, { if (it.length <= 2) hourRaw = it }, label = { Text("Hora UTC (0–23)") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            if (!supported) Text("Fecha fuera del intervalo admitido (1800–2200).", color = MaterialTheme.colorScheme.error)
            else if (lat == null || lon == null || hour == null) Text("Introduce coordenadas y hora válidas.")
            else {
                Text("Planetas · altura / azimut / distancia", style = MaterialTheme.typography.titleMedium)
                planets?.getOrNull()?.forEach { planet ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(planet.name, modifier = Modifier.weight(1f))
                        Text("%+.1f° / %.1f° / %.3f au".format(Locale.US, planet.altitude, planet.azimuth, planet.distanceAu),
                            style = MaterialTheme.typography.bodySmall)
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
