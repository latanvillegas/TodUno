package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.LunarAstronomer
import com.example.domain.ReferenceTools
import com.example.domain.SolarDayEvents
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private data class SolarCalculation(val complete: Boolean = false, val events: SolarDayEvents.Events? = null,
    val twilight: List<SolarDayEvents.Events?> = emptyList())

@Composable
internal fun ReferenceSolarCard(minuteEpochProvider: () -> Long, zoneId: String, is24Hour: Boolean) {
    val fallback = rememberObserverCoordinates()
    val coordinates = LocalObserverCoordinates.current ?: fallback
    var latitudeRaw by coordinates.latitude
    var longitudeRaw by coordinates.longitude
    val latitude = ReferenceTools.parseNumber(latitudeRaw)?.takeIf { it in -90.0..90.0 }
    val longitude = ReferenceTools.parseNumber(longitudeRaw)?.takeIf { it in -180.0..180.0 }
    val zone = remember(zoneId) { TimeZone.getTimeZone(zoneId) }
    val minute = minuteEpochProvider()
    val day = remember(minute, zone) { SolarDayEvents.civilDay(minute * 60_000L, zone) }
    val lunarInfo = remember(day.date) { LunarAstronomer.getLunarInfo(day.date) }
    val calculation by key(day, latitude, longitude) {
        produceState(initialValue = SolarCalculation()) {
            value = if (latitude != null && longitude != null) withContext(Dispatchers.Default) {
                SolarCalculation(true, SolarDayEvents.calculate(day, latitude, longitude),
                    listOf(-6.0, -12.0, -18.0).map { SolarDayEvents.calculate(day, latitude, longitude, it) })
            } else SolarCalculation(complete = true)
        }
    }
    val events = calculation.events
    val formatter = remember(is24Hour, zone) {
        SimpleDateFormat(if (is24Hour) "HH:mm" else "h:mm a", Locale("es", "PE")).apply {
            timeZone = zone
        }
    }
    fun format(at: Long?): String = when {
        at != null -> formatter.format(Date(at))
        events != null -> "Sin evento detectado"
        latitude != null && longitude != null && !calculation.complete -> "Calculando…"
        else -> "—"
    }
    CosmicReferenceCard(Modifier.fillMaxWidth().testTag("reference_solar_card")) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Información astronómica", style = MaterialTheme.typography.titleLarge)
            Text(day.date.formatSpanishLong() + " · " + zoneId, color = MaterialTheme.colorScheme.secondary)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Amanecer", style = MaterialTheme.typography.labelLarge)
                    Text(format(events?.sunriseMillis), style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary, modifier = Modifier.testTag("solar_sunrise"))
                }
                Column(Modifier.weight(1f)) {
                    Text("Atardecer", style = MaterialTheme.typography.labelLarge)
                    Text(format(events?.sunsetMillis), style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary, modifier = Modifier.testTag("solar_sunset"))
                }
            }
            if (events != null) {
                listOf("Civil (−6°)", "Náutico (−12°)", "Astronómico (−18°)").forEachIndexed { index, label ->
                    val crossing = calculation.twilight.getOrNull(index)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Text(format(crossing?.sunriseMillis) + " / " + format(crossing?.sunsetMillis),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text(lunarInfo.phaseType.spanishName + " · " +
                "%.1f %%".format(Locale.US, lunarInfo.illuminationPercent),
                style = MaterialTheme.typography.titleMedium)
            Text("Fase lunar a las 12:00 UTC. Para los horarios solares, introduce coordenadas de un lugar en la zona horaria indicada.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(latitudeRaw, { if (it.length <= 64) latitudeRaw = it },
                label = { Text("Latitud (−90° a 90°)") }, singleLine = true,
                isError = latitudeRaw.isNotBlank() && latitude == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth().testTag("solar_latitude"))
            OutlinedTextField(longitudeRaw, { if (it.length <= 64) longitudeRaw = it },
                label = { Text("Longitud (−180° a 180°)") }, singleLine = true,
                isError = longitudeRaw.isNotBlank() && longitude == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth().testTag("solar_longitude"))
            if (latitude != null && longitude != null && calculation.complete && events == null) {
                Text("Fecha fuera del intervalo de cálculo (1800–2200).",
                    color = MaterialTheme.colorScheme.error)
            }
            Text("Horarios estimados con horizonte estándar de −0,833°. No incluyen relieve, altitud ni condiciones meteorológicas reales. Sin GPS ni conexión.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { latitudeRaw = ""; longitudeRaw = "" }) { Text("Borrar coordenadas") }
        }
    }
}
