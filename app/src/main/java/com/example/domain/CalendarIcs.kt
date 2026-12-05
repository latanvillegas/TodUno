package com.example.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/** Bounded RFC 5545 subset; unsupported events are reported, never silently shifted. */
object CalendarIcs {
    data class Event(val date: SimpleDate, val title: String, val startTime: String? = null,
        val endTime: String? = null, val zone: String? = null, val seriesId: String? = null,
        val externalUid: String? = null)
    data class Import(val events: List<Event>, val skipped: Int)
    private const val MAX_CHARS = 2 * 1024 * 1024
    private const val MAX_EVENTS = 2000

    private fun encode(s: String): String = s.replace("\\", "\\\\").replace("\r\n", "\\n")
        .replace("\r", "\\n").replace("\n", "\\n").replace(";", "\\;").replace(",", "\\,")
    private fun decode(s: String): String = buildString {
        var i = 0
        while (i < s.length) {
            val c = s[i++]
            if (c == '\\' && i < s.length) {
                val next = s[i++]
                append(if (next == 'n' || next == 'N') '\n' else next)
            } else append(c)
        }
    }
    private fun validDate(s: String): SimpleDate? {
        if (!Regex("[0-9]{8}").matches(s)) return null
        val y = s.substring(0, 4).toInt()
        val m = s.substring(4, 6).toInt()
        val d = s.substring(6, 8).toInt()
        if (y !in AgendaPolicy.MIN_YEAR..AgendaPolicy.MAX_YEAR || m !in 1..12 || d !in 1..LunarAstronomer.daysInMonth(y, m)) return null
        return SimpleDate(y, m, d)
    }
    private val zones = TimeZone.getAvailableIDs().toHashSet()
    private val generatedUid = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}@toduno\\.local")

    fun validExternalUid(uid: String): Boolean =
        uid.length in 1..512 && uid.isNotBlank() && uid.none(Char::isISOControl)
    fun validClock(clock: String): Boolean = Regex("[0-9]{6}").matches(clock) &&
        clock.substring(0,2).toInt() in 0..23 && clock.substring(2,4).toInt() in 0..59 &&
        clock.substring(4,6).toInt() in 0..59
    fun validMetadata(start: String?, end: String?, zone: String?, series: String?): Boolean {
        if (series != null && runCatching { UUID.fromString(series).toString() == series }.getOrDefault(false).not()) return false
        if (start == null) return end == null && zone == null
        return validClock(start) && (end == null || (validClock(end) && end > start)) &&
            (zone == null || zone == "UTC" || zone in zones)
    }
    private data class Stamp(val date: SimpleDate, val clock: String?, val zone: String?)
    private fun stamp(key: String, value: String): Stamp? {
        val day = validDate(value.take(8)) ?: return null
        if (value.length == 8 && (key.endsWith(";VALUE=DATE") || ';' !in key)) return Stamp(day, null, null)
        if (!Regex("[0-9]{8}T[0-9]{6}Z?").matches(value)) return null
        val clock = value.substring(9,15)
        if (!validClock(clock)) return null
        val zone = when {
            value.endsWith("Z") && (';' !in key || key.endsWith(";VALUE=DATE-TIME")) -> "UTC"
            value.endsWith("Z") -> return null
            ";TZID=" in key -> key.substringAfter(";TZID=").takeIf { it in zones } ?: return null
            ';' !in key || key.endsWith(";VALUE=DATE-TIME") -> null
            else -> return null
        }
        return Stamp(day, clock, zone)
    }
    private fun instant(date: SimpleDate, clock: String, zone: String): Long {
        val local = dateString(date) + "T" + clock
        val tz = TimeZone.getTimeZone(zone)
        val fmt = SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.US).apply {
            isLenient = false; timeZone = TimeZone.getTimeZone("UTC")
        }
        val naive = requireNotNull(fmt.parse(local)).time
        fmt.timeZone = tz
        // RFC 5545 selects the first occurrence of a repeated wall time.
        val offsets = listOf(-86400000L, 0L, 86400000L).map { tz.getOffset(naive + it) }.distinct()
        return offsets.map { naive - it }.filter { fmt.format(Date(it)) == local }.minOrNull()
            ?: error("Hora local inexistente")
    }
    private fun stampLine(property: String, date: SimpleDate, clock: String?, zone: String?): String {
        if (clock == null) return "$property;VALUE=DATE:" + dateString(date)
        if (zone == null) return "$property:" + dateString(date) + "T" + clock
        val fmt = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        return "$property:" + fmt.format(Date(instant(date, clock, zone)))
    }
    private fun recurrence(rule: String, start: SimpleDate): List<SimpleDate>? {
        val pairs = rule.uppercase(Locale.ROOT).split(';').map { it.split('=', limit = 2) }
        if (pairs.any { it.size != 2 } || pairs.map { it[0] }.distinct().size != pairs.size) return null
        val fields = pairs.associate { it[0] to it[1] }
        if (fields.keys.any { it !in setOf("FREQ", "COUNT", "INTERVAL") }) return null
        val frequency = runCatching { AgendaRecurrence.Frequency.valueOf(fields["FREQ"].orEmpty()) }.getOrNull() ?: return null
        val count = fields["COUNT"]?.toIntOrNull()?.takeIf { it in 1..366 } ?: return null
        val interval = (fields["INTERVAL"] ?: "1").toIntOrNull()?.takeIf { it in 1..366 } ?: return null
        return runCatching { AgendaRecurrence.dates(start, frequency, count, interval) }.getOrNull()
            ?.takeIf { dates -> dates.all { it.year in AgendaPolicy.MIN_YEAR..AgendaPolicy.MAX_YEAR } }
    }
    private fun dateString(date: SimpleDate) = date.storageKey.replace("-", "")
    /** Fold without splitting a UTF-8 code point. */
    private fun fold(line: String): String = buildString {
        var bytes = 0
        var i = 0
        while (i < line.length) {
            val cp = line.codePointAt(i)
            val value = String(Character.toChars(cp))
            val n = value.toByteArray(Charsets.UTF_8).size
            if (bytes + n > 75) { append("\r\n "); bytes = 1 }
            append(value)
            bytes += n
            i += Character.charCount(cp)
        }
    }
    private fun inferredRule(rows: List<Event>): String? {
        if (rows.size !in 2..366) return null
        val sorted = rows.sortedBy { it.date.storageKey }
        val first = sorted.first()
        if (first.zone != null && first.zone != "UTC") return null
        if (sorted.any { it.copy(date = first.date) != first }) return null
        val dates = sorted.map { it.date }
        val second = dates[1]
        val days = LunarAstronomer.daysBetween(first.date, second)
        val months = (second.year - first.date.year) * 12 + second.month - first.date.month
        val candidates = buildList {
            if (days > 0 && days % 7 == 0) add(AgendaRecurrence.Frequency.WEEKLY to days / 7)
            if (months > 0) {
                // Monthly skipped dates may make the first interval appear larger than the rule.
                for (i in 1..minOf(months, 366)) add(AgendaRecurrence.Frequency.MONTHLY to i)
            }
            if (days > 0) add(AgendaRecurrence.Frequency.DAILY to days)
        }
        for ((frequency, interval) in candidates) {
            if (interval !in 1..366) continue
            val expanded = runCatching { AgendaRecurrence.dates(first.date, frequency, rows.size, interval) }.getOrNull()
            if (expanded == dates) return "FREQ=$frequency;COUNT=${rows.size};INTERVAL=$interval"
        }
        return null
    }
    fun export(events: List<Event>, now: Long = System.currentTimeMillis()): String {
        require(events.size <= MAX_EVENTS)
        val stamp = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(now))
        val lines = mutableListOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//TodUno//Local Agenda//ES", "CALSCALE:GREGORIAN")
        val grouped = events.filter { it.seriesId != null }.groupBy { it.seriesId }
        val rules = grouped.mapValues { (_, rows) -> inferredRule(rows) }
        val emitted = HashSet<String>()
        val uidCounts = events.mapNotNull { it.externalUid }.groupingBy { it }.eachCount()
        events.forEach { original ->
            val rows = original.seriesId?.let { grouped[it] }.orEmpty()
            val rule = original.seriesId?.let { rules[it] }
            if (rule != null && !emitted.add(requireNotNull(original.seriesId))) return@forEach
            val event = if (rule == null) original else rows.minBy { it.date.storageKey }
            require(validDate(dateString(event.date)) != null && AgendaPolicy.validTitle(event.title))
            require(validMetadata(event.startTime, event.endTime, event.zone, event.seriesId))
            val external = event.externalUid
            require(external == null || validExternalUid(external))
            val uid = UUID.nameUUIDFromBytes((event.date.storageKey + "\u0000" + event.title + "\u0000" +
                event.startTime.orEmpty() + "\u0000" + event.endTime.orEmpty() + "\u0000" +
                event.zone.orEmpty() + "\u0000" + event.seriesId.orEmpty() +
                (external?.let { "\u0000" + it } ?: "")).toByteArray(Charsets.UTF_8))
            // Preserve foreign UIDs for a single VEVENT or one complete compressed series.
            // Materialized variants get separate interoperable IDs, with the source UID
            // retained in the TodUno extension for lossless reimport.
            val sourceCount = external?.let { uidCounts[it] } ?: 0
            val useExternal = external != null && (sourceCount == 1 ||
                (rule != null && sourceCount == rows.size))
            val wireUid = if (useExternal) requireNotNull(external) else "$uid@toduno.local"
            lines += listOf("BEGIN:VEVENT", "UID:" + encode(wireUid), "DTSTAMP:$stamp",
                stampLine("DTSTART", event.date, event.startTime, event.zone), "SUMMARY:" + encode(event.title))
            external?.let { lines += "X-TODUNO-EXTERNAL-UID:" + encode(it) }
            event.endTime?.let { lines += stampLine("DTEND", event.date, it, event.zone) }
            event.seriesId?.let { lines += "X-TODUNO-SERIES:$it" }
            if (rule != null) lines += "RRULE:$rule"
            if (event.zone != null && event.zone != "UTC" && event.startTime != null) {
                // Export interoperable UTC instants plus verified TodUno round-trip metadata.
                lines += "X-TODUNO-ZONE:" + event.zone
                lines += "X-TODUNO-START:" + dateString(event.date) + "T" + event.startTime
                event.endTime?.let { lines += "X-TODUNO-END:" + dateString(event.date) + "T" + it }
            }
            lines += "END:VEVENT"
        }
        lines += "END:VCALENDAR"
        return lines.joinToString("\r\n", postfix = "\r\n", transform = ::fold)
    }
    fun parse(raw: String): Import {
        require(raw.length <= MAX_CHARS) { "Archivo ICS demasiado grande" }
        val lines = mutableListOf<String>()
        var logical: StringBuilder? = null
        for (line in raw.removePrefix("\uFEFF").lineSequence()) {
            if (line.startsWith(" ") || line.startsWith("\t")) {
                requireNotNull(logical).append(line, 1, line.length)
            } else {
                logical?.let { lines += it.toString() }
                logical = StringBuilder(line)
            }
        }
        logical?.let { lines += it.toString() }
        val nonblank = lines.filter { it.isNotBlank() }
        require(nonblank.firstOrNull()?.equals("BEGIN:VCALENDAR", true) == true &&
            nonblank.lastOrNull()?.equals("END:VCALENDAR", true) == true) { "Calendario ICS inválido" }
        val events = mutableListOf<Event>()
        var skipped = 0
        var inEvent = false
        var nested = 0
        var unsupported = false
        var start: Stamp? = null
        var end: Stamp? = null
        var rule: String? = null
        var uid: String? = null
        var sourceUid: String? = null
        var series: String? = null
        var originalZone: String? = null
        var originalStart: String? = null
        var originalEnd: String? = null
        var title: String? = null
        for (line in nonblank) {
            val split = line.indexOf(':')
            if (split < 0) continue
            val rawKey = line.substring(0, split)
            val key = rawKey.substringBefore(";").uppercase(Locale.ROOT) + rawKey.substringAfter(";", "").let { if (it.isEmpty()) "" else ";" + it }
            val value = line.substring(split + 1)
            val property = key.substringBefore(';')
            if (key == "BEGIN" && value.equals("VEVENT", true)) {
                require(!inEvent)
                inEvent = true; nested = 0; unsupported = false; start = null; end = null; title = null; rule = null; uid = null; sourceUid = null; series = null; originalZone = null; originalStart = null; originalEnd = null
                continue
            }
            if (!inEvent) continue
            if (key == "END" && value.equals("VEVENT", true)) {
                require(nested == 0)
                val zone = originalZone
                if (zone != null && zone in zones && rule == null) {
                    val localStart = originalStart?.let { stamp("DTSTART;TZID=$zone", it) }
                    val localEnd = originalEnd?.let { stamp("DTEND;TZID=$zone", it) }
                    fun matches(local: Stamp?, utc: Stamp?): Boolean {
                        if (local == null || utc == null) return local == null && utc == null
                        val lc = local.clock ?: return false
                        val uc = utc.clock ?: return false
                        return utc.zone == "UTC" && runCatching {
                            instant(local.date, lc, zone) == instant(utc.date, uc, "UTC")
                        }.getOrDefault(false)
                    }
                    if (localStart != null && matches(localStart, start) && matches(localEnd, end)) {
                        start = localStart; end = localEnd
                    }
                }
                val first = start
                val summary = title?.trim()
                val finish = end
                val dates = first?.let { if (rule == null) listOf(it.date) else recurrence(rule!!, it.date) }
                val timingOk = first != null && (finish == null ||
                    if (first.clock == null) finish.clock == null && finish.date == LunarAstronomer.addDays(first.date,1)
                    else finish.date == first.date && finish.clock != null && finish.zone == first.zone && finish.clock > first.clock)
                val externalUid = sourceUid ?: uid?.takeUnless { generatedUid.matches(it) }
                val seriesId = series ?: if (rule != null && !uid.isNullOrBlank())
                    UUID.nameUUIDFromBytes(uid!!.toByteArray(Charsets.UTF_8)).toString() else null
                if (!unsupported && timingOk && first != null && summary != null && AgendaPolicy.validTitle(summary) && dates != null && (rule == null || seriesId != null) &&
                    validMetadata(first.clock, finish?.clock, first.zone, seriesId) &&
                    dates.all { day -> first.zone == null || first.clock == null ||
                        runCatching {
                            val begin = instant(day, first.clock, first.zone)
                            finish?.clock?.let { require(instant(day, it, first.zone) > begin) }
                        }.isSuccess }) {
                    require(events.size + dates.size <= MAX_EVENTS) { "Demasiadas ocurrencias" }
                    events += dates.map { Event(it, summary, first.clock, finish?.clock, first.zone, seriesId, externalUid) }
                } else skipped++
                require(events.size + skipped <= MAX_EVENTS) { "Demasiados eventos" }
                inEvent = false
                continue
            }
            if (key == "BEGIN") { nested++; continue }
            if (key == "END") { require(nested > 0); nested--; continue }
            if (nested > 0) continue
            when (property) {
                "DTSTART" -> { start = stamp(key, value); if (start == null) unsupported = true }
                "DTEND" -> { end = stamp(key, value); if (end == null) unsupported = true }
                "SUMMARY" -> title = decode(value)
                "RRULE" -> { if (rule != null) unsupported = true; rule = value }
                "UID" -> {
                    val decoded = decode(value)
                    if (uid != null || !validExternalUid(decoded)) unsupported = true
                    else uid = decoded
                }
                "X-TODUNO-EXTERNAL-UID" -> {
                    val decoded = decode(value)
                    if (sourceUid != null || !validExternalUid(decoded)) unsupported = true
                    else sourceUid = decoded
                }
                "X-TODUNO-SERIES" -> series = value
                "X-TODUNO-ZONE" -> originalZone = value
                "X-TODUNO-START" -> originalStart = value
                "X-TODUNO-END" -> originalEnd = value
                "RDATE", "EXDATE", "RECURRENCE-ID", "DURATION" -> unsupported = true
            }
        }
        require(!inEvent)
        return Import(events, skipped)
    }
}
