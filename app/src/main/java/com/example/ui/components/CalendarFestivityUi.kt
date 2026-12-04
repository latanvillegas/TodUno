package com.example.ui.components

import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.example.domain.CountryHolidayCatalog
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CalendarDayCell
import com.example.domain.CalendarFestivities
import com.example.domain.FestivityKind
import com.example.domain.FestivityOptions
import com.example.domain.SimpleDate
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

private fun SharedPreferences.festivities() = FestivityOptions(
    countryCode = normalizeCalendarCountry(getString("fest_country", null)
        ?: if (getBoolean("fest_peru", true)) "PE" else ""),
    holidays = getBoolean("fest_holidays", true),
    cultural = getBoolean("fest_cultural", true), international = getBoolean("fest_international", true),
    religious = getBoolean("fest_religious", true), personal = getBoolean("fest_personal", true)
)

@Composable
internal fun rememberFestivityOptions(): Pair<FestivityOptions, (FestivityOptions) -> Unit> {
    val context = LocalContext.current.applicationContext
    val prefs = remember(context) { context.getSharedPreferences("toduno_calendar_ui", Context.MODE_PRIVATE) }
    var options by remember(prefs) { mutableStateOf(prefs.festivities()) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, name ->
            if (name == null || name.startsWith("fest_")) options = prefs.festivities()
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val catalog = key(context, options.countryCode) {
        val loaded by produceState<CountryHolidayCatalog?>(null) {
            val code = options.countryCode
            if (code.isNotEmpty() && code != "PE") {
                value = withContext(Dispatchers.IO) { loadCountryHolidayCatalog(context, code) }
            }
        }
        loaded
    }
    return options.copy(countryCatalog = catalog) to { next ->
        options = next.copy(countryCatalog = null)
        prefs.edit().putString("fest_country",next.countryCode).putBoolean("fest_holidays",next.holidays)
            .putBoolean("fest_cultural",next.cultural).putBoolean("fest_international",next.international)
            .putBoolean("fest_religious",next.religious).putBoolean("fest_personal",next.personal).apply()
    }
}

@Composable
internal fun CalendarFestivityDetails(date: SimpleDate, options: FestivityOptions) {
    val events = remember(date, options) { CalendarFestivities.on(date, options) }
    if (events.isNotEmpty()) {
        Column(Modifier.fillMaxWidth().testTag("calendar_festivity_details"),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Celebraciones y feriados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            events.forEach { event ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(event.icon, style = MaterialTheme.typography.headlineSmall)
                    Column(Modifier.weight(1f)) {
                        Text(event.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Text(event.kind.label, style = MaterialTheme.typography.bodySmall,
                            color = if (event.kind.isHoliday)
                                MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** At most 42 compact 128px images (~2.63 MiB). Sequential cancellable worker;
 * no simultaneous 42 projections and no stale month images. Procedural fallback immediately. */
@Composable
internal fun rememberCalendarMoonTextures(cells: List<CalendarDayCell>, northern: Boolean): Map<Int, ImageBitmap> {
    val context = LocalContext.current.applicationContext
    return key(context, cells, northern) {
        val images by produceState<Map<Int, ImageBitmap>>(emptyMap()) {
            val rendered = LinkedHashMap<Int, ImageBitmap>()
            for (cell in cells.distinctBy { it.date }.take(42)) {
                currentCoroutineContext().ensureActive()
                val info = cell.lunarInfo
                val image = renderLunarTexture(context, info.phaseFraction, info.illuminationPercent, northern, compact = true).image
                if (image != null) rendered[cell.date.toPackedKey()] = image
            }
            value = rendered.toMap()
        }
        images
    }
}

/** Holiday takes precedence if multiple categories coincide. */
internal fun calendarDateColor(dark: Boolean, holiday: Boolean, observance: Boolean, sunday: Boolean = false): Color = when {
    holiday -> if (dark) Color(0xFFFFA5B5) else Color(0xFF9D1532)
    observance -> if (dark) Color(0xFFD2BAFF) else Color(0xFF593E91)
    sunday -> if (dark) Color(0xFFFFA5B5) else Color(0xFF9D1532)
    else -> if (dark) Color(0xFFF5F3EC) else Color(0xFF171C26)
}
