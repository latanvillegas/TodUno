package com.example.voice

import com.example.domain.LunarAstronomer
import com.example.domain.CalendarFestivities
import com.example.domain.FestivityKind
import com.example.domain.FestivityOptions
import com.example.domain.ReferenceTools
import com.example.domain.ReferenceUnit
import com.example.domain.SolarDayEvents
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
        zone: TimeZone = TimeZone.getDefault(),
        festivities: FestivityOptions? = null,
        latitude: Double? = null, longitude: Double? = null): String {
        if (raw.isBlank() || raw.length > 256) return "Escribe una consulta de hasta 256 caracteres."
        val q = normalized(raw)
        val calendar = Calendar.getInstance(zone).apply { timeInMillis = now }
        val date = SimpleDate(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH))
        fun formatTime(): String = SimpleDateFormat(if (state.is24HourFormat) "HH:mm" else "h:mm a", es)
            .apply { timeZone = zone }.format(Date(now))
        // Avoid interpreting a request to mutate the user's data as a read-only query.
        if (Regex("^(pon|crea|programa|elimina|borra|inicia|deten|cancela|recuerdame|agrega|activa|desactiva)\\b").containsMatchIn(q))
            return "Por ahora solo puedo realizar consultas para esa frase. Usa un horario de 24 horas, por ejemplo: pon una alarma diaria a las 07:30, o inicia un temporizador de cinco minutos. Las acciones requieren confirmación."
        if (q == "lee el resultado" || q == "resultado" || q == "ultimo resultado")
            return "El resultado de la calculadora es ${state.liveResultPreview}."
        if (q == "hora" || q == "hora actual" || q == "que hora es" || q == "dime la hora" || q == "dime que hora es")
            return "La hora local es ${formatTime()}."
        if (q == "fecha" || q == "fecha actual" || q == "que fecha es hoy" || q == "que dia es hoy" ||
            q == "que fecha estamos" || q == "en que fecha estamos" || q == "dime la fecha" || q == "hoy")
            return "Hoy es ${date.formatSpanishLong()}."
        if (q.startsWith("que hora es en ") || q.startsWith("hora en ")) {
            val city = q.removePrefix("que hora es en ").removePrefix("hora en ")
            val match = cityZone(city) ?: return "No encontré esa ciudad. Indica un nombre conocido o una zona horaria."
            val time = SimpleDateFormat(if (state.is24HourFormat) "HH:mm" else "h:mm a", es)
                .apply { timeZone = TimeZone.getTimeZone(match) }.format(Date(now))
            return "En $city son las $time."
        }
        if (q.contains("eventos") || q.contains("agenda") || q.contains("notas") || q.contains("recordatorios")) {
            if (q.contains("hoy") || q.contains("manana") || q == "agenda") {
                val target = if (q.contains("manana")) LunarAstronomer.addDays(date, 1) else date
                val notes = state.notesByDate[target.storageKey].orEmpty()
                return if (notes.isEmpty()) "No hay notas registradas para el ${target.formatSpanishLong()}."
                else "Para el ${target.formatSpanishLong()} hay ${notes.size} notas: " +
                    notes.take(5).joinToString("; ") { it.title.take(80) } +
                    if (notes.size > 5) ". Consulta el calendario para ver las restantes." else "."
            }
        }
        if (q.contains("feriado") && (q.contains("proximo") || q.contains("hoy"))) {
            val options = festivities ?: return "Configura el país y los feriados en Ajustes."
            if (options.countryCode.isBlank() || !options.holidays) return "Los feriados nacionales están desactivados."
            if (options.countryCode != "PE" && options.countryCatalog == null) return "El catálogo de ese país aún no está disponible. Vuelve a consultar cuando termine de cargar."
            val holidayKinds = setOf(FestivityKind.HOLIDAY, FestivityKind.CATALOG_HOLIDAY, FestivityKind.PROJECTED_HOLIDAY)
            for (offset in if (q.contains("hoy")) 0..0 else 1..366) {
                val target = LunarAstronomer.addDays(date, offset)
                val matches = CalendarFestivities.on(target, options).filter { it.kind in holidayKinds }
                if (matches.isNotEmpty()) return "${matches.joinToString(" y ") { it.title }}: ${target.formatSpanishLong()}." +
                    if (matches.any { it.kind == FestivityKind.PROJECTED_HOLIDAY }) " Fecha prevista; verifica la normativa." else ""
            }
            return "No encontré un feriado en el catálogo local para ese intervalo."
        }
        if (q.contains("sale el sol") || q.contains("puesta del sol") || q.contains("amanecer") || q.contains("atardecer") || q.contains("se pone el sol")) {
            if (latitude == null || longitude == null || latitude !in -90.0..90.0 || longitude !in -180.0..180.0)
                return "Configura primero las coordenadas manuales del observatorio o del reloj."
            val day = SolarDayEvents.civilDay(now, zone)
            val events = SolarDayEvents.calculate(day, latitude, longitude)
                ?: return "No se pudo calcular el evento solar para esas coordenadas."
            val sunset = q.contains("puesta") || q.contains("atardecer") || q.contains("se pone")
            val instant = if (sunset) events.sunsetMillis else events.sunriseMillis
            if (instant == null) return "No hay un evento solar de ese tipo en el día civil calculado."
            val clock = SimpleDateFormat(if (state.is24HourFormat) "HH:mm" else "h:mm a", es)
                .apply { timeZone = zone }.format(Date(instant))
            return "La ${if (sunset) "puesta" else "salida"} del Sol calculada para tus coordenadas es a las $clock."
        }
        if (q.startsWith("convierte ")) return convert(q)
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
        if (q.startsWith("cuanto es ") || q.startsWith("calcula ") || q.startsWith("raiz cuadrada de ")) {
            val expression = mathExpression(q)
                ?: return "No pude interpretar la operación. Escribe los números y operadores, por ejemplo: calcula 12 por 5."
            return ScientificCalculatorEngine.evaluateFormatted(expression, state.isRadiansMode).fold(
                onSuccess = { "El resultado es $it." }, onFailure = { "No se pudo calcular esa expresión." })
        }
        return "Puedo consultar hora local y mundial, fecha, agenda, feriados, Sol, Luna, cálculos y conversiones. También puedo preparar alarmas, temporizadores y recordatorios para confirmar."
    }

    private fun cityZone(city: String): String? {
        val aliases = mapOf("lima" to "America/Lima", "tokio" to "Asia/Tokyo", "madrid" to "Europe/Madrid",
            "mexico" to "America/Mexico_City", "ciudad de mexico" to "America/Mexico_City",
            "nueva york" to "America/New_York", "londres" to "Europe/London", "bogota" to "America/Bogota",
            "buenos aires" to "America/Argentina/Buenos_Aires", "paris" to "Europe/Paris")
        aliases[city]?.let { return it }
        val matches = TimeZone.getAvailableIDs().filter {
            normalized(it) == city || normalized(it.substringAfterLast('/').replace('_', ' ')) == city
        }
        return matches.singleOrNull()
    }

    private fun convert(q: String): String {
        val match = Regex("^convierte (.+?) (.+?) a (.+)$").matchEntire(q)
            ?: return "Indica cantidad, unidad de origen y destino."
        val raw = match.groupValues[1]
        val amount = ReferenceTools.parseNumber(numbers[raw] ?: raw)
            ?: return "No pude interpretar la cantidad."
        fun unit(rawUnit: String): ReferenceUnit? = when (rawUnit.trim()) {
            "km", "kilometro", "kilometros" -> ReferenceUnit.KILOMETRE
            "m", "metro", "metros" -> ReferenceUnit.METRE
            "mi", "milla", "millas" -> ReferenceUnit.MILE
            "kg", "kilogramo", "kilogramos", "kilos" -> ReferenceUnit.KILOGRAM
            "g", "gramo", "gramos" -> ReferenceUnit.GRAM
            "lb", "libra", "libras" -> ReferenceUnit.POUND
            "s", "segundo", "segundos" -> ReferenceUnit.SECOND
            "min", "minuto", "minutos" -> ReferenceUnit.MINUTE
            "h", "hora", "horas" -> ReferenceUnit.HOUR
            "celsius", "grados celsius" -> ReferenceUnit.CELSIUS
            "fahrenheit", "grados fahrenheit" -> ReferenceUnit.FAHRENHEIT
            "kelvin" -> ReferenceUnit.KELVIN
            else -> null
        }
        val from = unit(match.groupValues[2])
        val to = unit(match.groupValues[3])
        val result = if (from != null && to != null) ReferenceTools.convert(amount, from, to) else null
        return if (result == null || to == null) "Las unidades no son compatibles o no están reconocidas."
        else "El resultado es ${ScientificCalculatorEngine.formatNumber(result)} ${to.symbol}."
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
