package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.domain.CalendarFestivity
import com.example.domain.CountryHolidayCatalog
import com.example.domain.FestivityKind
import com.example.domain.FestivityOptions
import com.example.domain.LunarAstronomer
import org.json.JSONObject
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

private val spanish = Locale.forLanguageTag("es")
private val isoCountries = Locale.getISOCountries().toSet()
internal fun normalizeCalendarCountry(code: String): String {
    val upper = code.trim().uppercase(Locale.ROOT)
    return if (upper in isoCountries) upper else ""
}

internal fun calendarCountryName(code: String): String =
    if (code.isEmpty()) "Sin calendario nacional"
    else Locale("", code).getDisplayCountry(spanish).ifBlank { code }

private fun searchable(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)

internal fun calendarCatalogStatus(options: FestivityOptions, year: Int): String = when {
    options.countryCode.isEmpty() -> "Solo celebraciones generales"
    options.peru && year == 2026 -> "Feriados 2026"
    options.peru && year > 2026 -> "Feriados previstos"
    options.peru -> "Sin catálogo histórico"
    options.countryCatalog == null -> "Cargando catálogo…"
    year !in options.countryCatalog.coveredYears -> "Sin catálogo para $year"
    year == 2026 -> "Catálogo nacional 2026"
    else -> "Catálogo previsto $year"
}

@Composable
internal fun CalendarCountrySelector(selected: String, onSelect: (String) -> Unit) {
    var show by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { show = true },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("calendar_country_selector")) {
        Text("País: " + calendarCountryName(selected) + " ▾")
    }
    if (show) {
        var query by rememberSaveable { mutableStateOf("") }
        val countries = remember {
            val collator = Collator.getInstance(spanish)
            isoCountries.sortedWith { a, b -> collator.compare(calendarCountryName(a), calendarCountryName(b)) }
        }
        val visible = remember(query, countries) {
            val q = searchable(query.trim())
            (listOf("") + countries).filter {
                q.isBlank() || searchable(calendarCountryName(it)).contains(q) ||
                    searchable(it) == q
            }
        }
        AlertDialog(onDismissRequest = { show = false },
            title = { Text("País del calendario") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(query, { query = it.take(80) }, singleLine = true,
                        label = { Text("Buscar país") },
                        modifier = Modifier.fillMaxWidth().testTag("calendar_country_search"))
                    val system = normalizeCalendarCountry(Locale.getDefault().country)
                    if (system.isNotEmpty()) TextButton(onClick = {
                        onSelect(system)
                        show = false
                    }) { Text("Usar región del sistema: " + calendarCountryName(system)) }
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp).selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        items(visible, key = { it }) { code ->
                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .selectable(selected = selected == code, role = Role.RadioButton, onClick = {
                                    onSelect(code)
                                    show = false
                                }).padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("calendar_country_" + code.ifEmpty { "NONE" }),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RadioButton(selected = selected == code, onClick = null)
                                Text(calendarCountryName(code), modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                    if (visible.isEmpty()) Text("Sin coincidencias")
                }
            }, confirmButton = { TextButton(onClick = { show = false }) { Text("Cerrar") } })
    }
}

/** The APK contains bounded, read-only per-country JSON files generated before assembly.
 * Invalid/missing assets are unavailable, never silently substituted with Peru's dates. */
internal fun loadCountryHolidayCatalog(context: Context, code: String): CountryHolidayCatalog {
    val unavailable = CountryHolidayCatalog(code, emptySet(), emptyMap())
    if (normalizeCalendarCountry(code) != code || code.isEmpty()) return unavailable
    return try {
        context.assets.open("toduno_holidays/$code.json").use { stream ->
            val limit = 512 * 1024
            val data = java.io.ByteArrayOutputStream(8192)
            val chunk = ByteArray(8192)
            while (true) {
                val read = stream.read(chunk)
                if (read < 0) break
                require(data.size() + read <= limit)
                data.write(chunk, 0, read)
            }
            parseCountryHolidayCatalog(data.toByteArray().toString(Charsets.UTF_8), code)
        }
    } catch (_: Exception) {
        unavailable
    }
}

internal fun parseCountryHolidayCatalog(raw: String, code: String): CountryHolidayCatalog {
    require(raw.length <= 512 * 1024 && code in isoCountries)
    val doc = JSONObject(raw)
    require(doc.getInt("version") == 1 && doc.getString("country") == code)
    val yearArray = doc.getJSONArray("years")
    require(yearArray.length() in 1..5)
    val years = (0 until yearArray.length()).map { yearArray.getInt(it) }.toSet()
    require(years.all { it in 2026..2030 })
    val dates = doc.getJSONObject("dates")
    require(dates.length() <= 1830)
    val entries = buildMap {
        dates.keys().forEach { date ->
            require(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(date))
            val year = date.substring(0, 4).toInt()
            val month = date.substring(5, 7).toInt()
            val day = date.substring(8, 10).toInt()
            require(year in years && month in 1..12 && day in 1..LunarAstronomer.daysInMonth(year, month))
            val events = dates.getJSONArray(date)
            require(events.length() in 1..32)
            put(date, (0 until events.length()).map { index ->
                val item = events.getJSONObject(index)
                val title = item.getString("title")
                val icon = item.getString("icon")
                require(title.isNotBlank() && title.length <= 512 && icon.isNotBlank() && icon.length <= 16)
                val kind = when (item.getString("kind")) {
                    "H" -> if (year == 2026) FestivityKind.CATALOG_HOLIDAY else FestivityKind.PROJECTED_HOLIDAY
                    "C" -> FestivityKind.CULTURAL
                    else -> error("Unsupported event kind")
                }
                CalendarFestivity(title, icon, kind)
            })
        }
    }
    return CountryHolidayCatalog(code, years, entries)
}
