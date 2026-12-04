package com.example.voice

import com.example.domain.LunarAstronomer
import com.example.domain.MoonPhaseType
import com.example.domain.ScientificCalculatorEngine
import com.example.domain.SimpleDate
import com.example.ui.SeleniaUiState
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Read-only local intent router. It neither executes arbitrary code nor changes alarms or agenda. */
internal object VoiceQueryRouter {
    private val es = Locale.forLanguageTag("es-PE")
    private val accents = Regex("\\p{M}+")
    private val whitespace = Regex("\\s+")
    private val numbers = mapOf(
        "cero" to "0", "un" to "1", "uno" to "1", "una" to "1", "dos" to "2",
        "tres" to "3", "cuatro" to "4", "cinco" to "5", "seis" to "6", "siete" to "7",
        "ocho" to "8", "nueve" to "9", "diez" to "10", "once" to "11", "doce" to "12",
        "trece" to "13", "catorce" to "14", "quince" to "15", "dieciseis" to "16",
        "diecisiete" to "17", "dieciocho" to "18", "diecinueve" to "19", "veinte" to "20"
    )
    private fun normalized(text: String): String =
        Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(accents, "").replace(whitespace, " ").trim().trim('¿', '?', '¡', '!', '.').trim()

    fun answer(raw: String, state: SeleniaUiState, now: Long = System.currentTimeMillis(),
        zone: TimeZone = TimeZone.getDefault()): String {
        if (raw.isBlank() || raw.length > 256) return "Escribe una consulta de hasta 256 caracteres."
        val q = normalized(raw)
        val calendar = Calendar.getInstance(zone).apply { timeInMillis = now }
        val date = SimpleDate(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH))
        fun formatTime(): String = SimpleDateFormat(if (state.is24HourFormat) "HH:mm" else "h:mm a", es)
            .apply { timeZone = zone }.format(Date(now))
        // Avoid interpreting a request to mutate the user's data as a read-only query.
        if (Regex("^(pon|crea|programa|elimina|borra|inicia|deten|cancela|recuerdame|agrega|activa|desactiva)\\b").containsMatchIn(q))
            return "Por ahora solo puedo realizar consultas. Usa los controles de TodUno para modificar alarmas, eventos o temporizadores."
        if (q == "lee el resultado" || q == "resultado" || q == "ultimo resultado")
            return "El resultado de la calculadora es ${state.liveResultPreview}."
        if (q.startsWith("cuanto es ") || q.startsWith("calcula ") || q.startsWith("raiz cuadrada de ")) {
            val expression = mathExpression(q)
                ?: return "No pude interpretar la operación. Escribe los números y operadores, por ejemplo: calcula 12 por 5."
            return ScientificCalculatorEngine.evaluateFormatted(expression, state.isRadiansMode).fold(
                onSuccess = { "El resultado es $it." }, onFailure = { "No se pudo calcular esa expresión." })
        }
        if (q == "hora" || q == "hora actual" || q == "que hora es" || q == "dime la hora" || q == "dime que hora es")
            return "La hora local es ${formatTime()}."
        if (q == "fecha" || q == "fecha actual" || q == "que fecha es hoy" || q == "que dia es hoy" ||
            q == "que fecha estamos" || q == "en que fecha estamos" || q == "dime la fecha" || q == "hoy")
            return "Hoy es ${date.formatSpanishLong()}."
        if (q == "manana" || q == "que dia sera manana" || q == "que fecha es manana")
            return "Mañana será ${LunarAstronomer.addDays(date, 1).formatSpanishLong()}."
        if (q.contains("luna llena") || q.contains("luna nueva")) {
            if (q.contains("cuando") || q.contains("proxima")) {
                val phase = if (q.contains("luna llena")) MoonPhaseType.FULL_MOON else MoonPhaseType.NEW_MOON
                val event = LunarAstronomer.getUpcomingMajorPhases(date, 8).firstOrNull { it.phaseType == phase && it.date > date }
                return event?.let { "La próxima ${phase.spanishName.lowercase(es)} será el ${it.date.formatSpanishLong()}." }
                    ?: "No encontré la próxima fase en el intervalo calculado."
            }
        }
        if (q.contains("luna") || q.contains("lunar") || q == "cuanto esta iluminada") {
            val moon = LunarAstronomer.getLunarInfo(date)
            if (q.contains("distancia") || q.contains("lejos")) return "La distancia geocéntrica estimada de la Luna hoy es ${moon.distanceKm} kilómetros."
            if (q.contains("ilumina")) return "La iluminación lunar calculada para hoy es ${String.format(es, "%.1f", moon.illuminationPercent)} por ciento."
            if (q.contains("fase") || q == "luna" || q == "luna hoy") return "La fase lunar calculada para hoy es ${moon.phaseType.spanishName}, con ${String.format(es, "%.1f", moon.illuminationPercent)} por ciento de iluminación."
        }
        return "Puedo consultar la hora local, fecha, mañana, fase lunar, iluminación, distancia, próximas lunas nueva y llena, y cálculos sencillos. Prueba: ¿qué hora es?"
    }

    internal fun mathExpression(q: String): String? {
        var expr = q.removePrefix("cuanto es ").removePrefix("calcula ")
        val root = expr.startsWith("raiz cuadrada de ")
        if (root) expr = expr.removePrefix("raiz cuadrada de ")
        expr = expr.replace("multiplicado por", "*").replace("dividido entre", "/")
            .replace("dividido por", "/").replace("por ciento de", "%*")
        expr = Regex("\\b[\\p{L}]+\\b").replace(expr) { match ->
            when (match.value) {
                "mas" -> "+"; "menos" -> "-"; "por" -> "*"; "entre" -> "/"
                "coma", "punto" -> "."; "porcentaje" -> "%"
                else -> numbers[match.value] ?: match.value
            }
        }
        // Never concatenate separate spoken number tokens into a different number.
        if (Regex("[0-9]\\s+[0-9]").containsMatchIn(expr)) return null
        expr = expr.replace(whitespace, "")
        if (expr.isBlank() || !expr.matches(Regex("[0-9+*/×÷−^().,%!-]+"))) return null
        expr = expr.replace(',', '.')
        return if (root) "sqrt($expr)" else expr
    }
}
