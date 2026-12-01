package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.example.domain.ConversionQuantity
import com.example.domain.LunarAstronomer
import com.example.domain.ObserverGeometry
import com.example.domain.ReferenceTools
import com.example.domain.ReferenceUnit
import com.example.domain.ScientificCalculatorEngine
import com.example.ui.SeleniaUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReferenceConverter() {
    var quantityName by rememberSaveable { mutableStateOf(ConversionQuantity.LENGTH.name) }
    var fromName by rememberSaveable { mutableStateOf(ReferenceUnit.KILOMETRE.name) }
    var toName by rememberSaveable { mutableStateOf(ReferenceUnit.METRE.name) }
    var raw by rememberSaveable { mutableStateOf("1") }
    val quantity = ConversionQuantity.entries.first { it.name == quantityName }
    val units = ReferenceUnit.entries.filter { it.quantity == quantity }
    val from = units.firstOrNull { it.name == fromName } ?: units.first()
    val to = units.firstOrNull { it.name == toName } ?: units.last()
    val result = ReferenceTools.parseNumber(raw)?.let { ReferenceTools.convert(it, from, to) }
    val context = LocalContext.current
    CosmicReferenceCard(Modifier.fillMaxWidth().testTag("reference_converter")) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Conversor de unidades", style = MaterialTheme.typography.titleLarge)
            ReferenceTabs(ConversionQuantity.entries.map { it.label }, quantity.ordinal,
                "converter_quantity") { index ->
                val next = ConversionQuantity.entries[index]
                val nextUnits = ReferenceUnit.entries.filter { it.quantity == next }
                quantityName = next.name
                fromName = nextUnits.first().name
                toName = nextUnits[1].name
            }
            OutlinedTextField(value = raw, onValueChange = { if (it.length <= 64) raw = it },
                label = { Text("Valor") }, singleLine = true, isError = raw.isNotBlank() && result == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth().testTag("converter_value"))
            Text("Desde", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                units.forEach { unit -> FilterChip(selected = from == unit,
                    onClick = { fromName = unit.name }, label = { Text(unit.symbol) },
                    modifier = Modifier.testTag("converter_from_" + unit.name)) }
            }
            Text("Hacia", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                units.forEach { unit -> FilterChip(selected = to == unit,
                    onClick = { toName = unit.name }, label = { Text(unit.symbol) },
                    modifier = Modifier.testTag("converter_to_" + unit.name)) }
            }
            TextButton(onClick = { fromName = to.name; toName = from.name }) { Text("Intercambiar unidades") }
            if (result == null) {
                Text("Introduce un valor finito y válido para estas unidades.", color = MaterialTheme.colorScheme.error)
            } else {
                val formatted = ScientificCalculatorEngine.formatNumber(result)
                Text("$formatted ${to.symbol}", style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.testTag("converter_result"))
                TextButton(onClick = { copyReference(context, formatted) }) { Text("Copiar resultado") }
            }
        }
    }
}

@Composable
internal fun ReferenceAstronomyTools(state: SeleniaUiState) {
    val info = state.selectedDayLunarInfo
    val equatorial = ReferenceTools.equatorial(info.eclipticLongitudeDeg, info.eclipticLatitudeDeg,
        LunarAstronomer.toJulianDay(info.date.year, info.date.month, info.date.day))
    val context = LocalContext.current
    val metrics = listOf(
        "Ascensión recta aproximada" to "%.4f h".format(Locale.US, equatorial.rightAscensionHours),
        "Declinación aproximada" to "%+.4f°".format(Locale.US, equatorial.declinationDegrees),
        "Tiempo de luz Tierra–Luna" to "%.4f s".format(Locale.US, info.distanceKm / ReferenceTools.LIGHT_KM_PER_SECOND),
        "Distancia en unidades astronómicas" to "%.8f au".format(Locale.US, info.distanceKm / ReferenceTools.AU_KM),
        "Diámetro angular" to "%.4f°".format(Locale.US, info.angularDiameterArcmin / 60.0),
        "Mes sinódico medio" to "%.8f d".format(Locale.US, LunarAstronomer.SYNODIC_MONTH_DAYS)
    )
    CosmicReferenceCard(Modifier.fillMaxWidth().testTag("reference_astronomy_tools_panel")) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Herramientas astronómicas", style = MaterialTheme.typography.titleLarge)
            Text(info.date.formatSpanishLong(), color = MaterialTheme.colorScheme.secondary)
            Text("Datos geocéntricos de la fecha seleccionada; no indican visibilidad local.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            metrics.forEach { (label, value) ->
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                    Column(Modifier.fillMaxWidth().padding(10.dp)) {
                        Text(label, style = MaterialTheme.typography.bodySmall)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(value, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary)
                            TextButton(onClick = { copyReference(context, value) }) { Text("Copiar") }
                        }
                    }
                }
            }
        }
    }
}

private fun copyReference(context: Context, value: String) {
    (context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)
        ?.setPrimaryClip(ClipData.newPlainText("TodUno", value))
}

/** Manual observer coordinates are not sent to a service or added to persisted preferences. */
@Composable
internal fun ReferenceObserverPosition(state: SeleniaUiState) {
    val fallback = rememberObserverCoordinates()
    val coordinates = LocalObserverCoordinates.current ?: fallback
    var latitudeRaw by coordinates.latitude
    var longitudeRaw by coordinates.longitude
    val latitude = ReferenceTools.parseNumber(latitudeRaw)?.takeIf { it in -90.0..90.0 }
    val longitude = ReferenceTools.parseNumber(longitudeRaw)?.takeIf { it in -180.0..180.0 }
    val info = state.selectedDayLunarInfo
    var hour by rememberSaveable { mutableStateOf("12") }
    val utcHour = hour.toIntOrNull()?.takeIf { it in 0..23 }
    val dateSupported = info.date.year in 1801..2199
    val julianDay = LunarAstronomer.toJulianDay(info.date.year, info.date.month, info.date.day)
    val epoch = utcHour?.let { ((julianDay + (it - 12) / 24.0 - 2440587.5) * 86400000.0).toLong() }
    val position = if (dateSupported && epoch != null && latitude != null && longitude != null)
        com.example.domain.LunarLocalEvents.horizontalAt(epoch, latitude, longitude) else null
    val events by androidx.compose.runtime.key(info.date, latitude, longitude) {
        androidx.compose.runtime.produceState<com.example.domain.LunarLocalEvents.Events?>(null) {
            value = if (dateSupported && latitude != null && longitude != null) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                val utcNoon = ((julianDay - 2440587.5) * 86400000.0).toLong()
                val day = com.example.domain.SolarDayEvents.civilDay(utcNoon, java.util.TimeZone.getTimeZone("UTC"))
                com.example.domain.LunarLocalEvents.calculate(day, latitude, longitude)
            } else null
        }
    }
    CosmicReferenceCard(Modifier.fillMaxWidth().testTag("reference_observer_position")) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Posición lunar local", style = MaterialTheme.typography.titleLarge)
            Text(info.date.formatSpanishLong() + " · UTC", color = MaterialTheme.colorScheme.secondary)
            OutlinedTextField(hour, { if (it.length <= 2) hour = it }, singleLine = true,
                label = { Text("Hora UTC (0–23)") }, isError = utcHour == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().testTag("observer_hour_utc"))
            Text("Introduce tus coordenadas en grados decimales. Norte y este positivos; sur y oeste negativos.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(value = latitudeRaw,
                onValueChange = { if (it.length <= 64) latitudeRaw = it },
                label = { Text("Latitud (−90° a 90°)") }, singleLine = true,
                isError = latitudeRaw.isNotBlank() && latitude == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth().testTag("observer_latitude"))
            OutlinedTextField(value = longitudeRaw,
                onValueChange = { if (it.length <= 64) longitudeRaw = it },
                label = { Text("Longitud (−180° a 180°)") }, singleLine = true,
                isError = longitudeRaw.isNotBlank() && longitude == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth().testTag("observer_longitude"))
            if (position != null) {
                Text("Altura: %+.2f°".format(Locale.US, position.altitudeDegrees),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("observer_altitude"))
                Text(position.azimuthDegrees?.let { "Azimut: %.2f°".format(Locale.US, it) }
                    ?: "Azimut: indeterminado (dirección vertical)",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("observer_azimuth"))
                Text(if (position.altitudeDegrees > 0.0) "Centro lunar sobre el horizonte geométrico"
                    else if (position.altitudeDegrees < 0.0) "Centro lunar bajo el horizonte geométrico"
                    else "Centro lunar en el horizonte geométrico")
            } else {
                Text("Introduce coordenadas válidas para calcular la posición.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            events?.let { crossings ->
                val fmt = java.text.SimpleDateFormat("HH:mm 'UTC'", Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }
                Text("Salida geométrica: " + (crossings.riseMillis?.let { fmt.format(java.util.Date(it)) } ?: "Sin cruce detectado"))
                Text("Puesta geométrica: " + (crossings.setMillis?.let { fmt.format(java.util.Date(it)) } ?: "Sin cruce detectado"))
            }
            if (!dateSupported) Text("Efemérides por hora: intervalo 1801–2199.", color = MaterialTheme.colorScheme.error)
            Text("Estimación topocéntrica a altura cero. Azimut desde el norte verdadero. Sin refracción, relieve ni predicción de visibilidad real.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { latitudeRaw = ""; longitudeRaw = "" }) { Text("Borrar coordenadas") }
        }
    }
}
