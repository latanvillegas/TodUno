package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.BackupImportValidator
import com.example.domain.ObservationWeather
import com.example.domain.SimpleDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
internal fun ObservationWeatherPanel(date: SimpleDate, hour: Int, lat: Double, lon: Double) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var forecast by remember(date, hour, lat, lon) { mutableStateOf<ObservationWeather.Forecast?>(null) }
    var error by remember(date, hour, lat, lon) { mutableStateOf("") }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val raw = BackupImportValidator.readBounded(context.contentResolver.openInputStream(uri) ?: error("Archivo inaccesible"))
                    ObservationWeather.parse(raw, date, hour, lat, lon)
                }
                forecast = result; error = ""
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { forecast = null; error = "Pronóstico inválido o no disponible para esa fecha, hora y coordenadas." }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Meteorología de observación", style = MaterialTheme.typography.titleMedium)
        Text("Consulta opcional: al abrir el navegador se enviarán las coordenadas seleccionadas a Open-Meteo. API gratuita solo para uso no comercial; sin tráfico de red desde TodUno.",
            style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = {
            val uri = Uri.parse("https://api.open-meteo.com/v1/forecast").buildUpon()
                .appendQueryParameter("latitude", lat.toString())
                .appendQueryParameter("longitude", lon.toString())
                .appendQueryParameter("hourly", "cloud_cover,visibility,precipitation")
                .appendQueryParameter("timezone", "GMT")
                .appendQueryParameter("start_date", date.storageKey)
                .appendQueryParameter("end_date", date.storageKey)
                .build()
            error = if (runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }.isSuccess) ""
                else "No se pudo abrir el navegador."
        }) { Text("Consultar pronóstico JSON") }
        TextButton(onClick = { open.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) {
            Text("Importar JSON del pronóstico")
        }
        forecast?.let {
            Text("Pronóstico " + it.utcHour + " UTC · Open-Meteo")
            Text("Nubosidad: %.0f%% · Visibilidad: %.1f km · Precipitación: %.1f mm".format(
                Locale.US, it.conditions.cloudPercent, it.conditions.visibilityMeters / 1000.0, it.conditions.precipitationMm))
            Text("Modelo meteorológico; no es una medición local ni garantiza cielo despejado.", style = MaterialTheme.typography.bodySmall)
        }
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
    }
}
