package com.example.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/** RFC 5545 all-day single-day events only. Unsupported events are reported, never silently shifted. */
object CalendarIcs {
    data class Event(val date: SimpleDate, val title: String)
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
        if (y !in 1800..2200 || m !in 1..12 || d !in 1..LunarAstronomer.daysInMonth(y, m)) return null
        return SimpleDate(y, m, d)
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
    fun export(events: List<Event>, now: Long = System.currentTimeMillis()): String {
        require(events.size <= MAX_EVENTS)
        val stamp = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(now))
        val lines = mutableListOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//TodUno//Local Agenda//ES", "CALSCALE:GREGORIAN")
        events.forEach { event ->
            require(validDate(dateString(event.date)) != null && event.title.isNotBlank() && event.title.length <= 240)
            val uid = UUID.nameUUIDFromBytes((event.date.storageKey + "\u0000" + event.title).toByteArray(Charsets.UTF_8))
            lines += listOf("BEGIN:VEVENT", "UID:$uid@toduno.local", "DTSTAMP:$stamp",
                "DTSTART;VALUE=DATE:" + dateString(event.date), "SUMMARY:" + encode(event.title), "END:VEVENT")
        }
        lines += "END:VCALENDAR"
        return lines.joinToString("\r\n", postfix = "\r\n", transform = ::fold)
    }
    fun parse(raw: String): Import {
        require(raw.length <= MAX_CHARS) { "Archivo ICS demasiado grande" }
        val lines = mutableListOf<String>()
        for (line in raw.removePrefix("\uFEFF").lineSequence()) {
            if (line.startsWith(" ") || line.startsWith("\t")) {
                require(lines.isNotEmpty())
                lines[lines.lastIndex] = lines.last() + line.drop(1)
            } else lines += line
        }
        val nonblank = lines.filter { it.isNotBlank() }
        require(nonblank.firstOrNull()?.equals("BEGIN:VCALENDAR", true) == true &&
            nonblank.lastOrNull()?.equals("END:VCALENDAR", true) == true) { "Calendario ICS inválido" }
        val events = mutableListOf<Event>()
        var skipped = 0
        var inEvent = false
        var nested = 0
        var unsupported = false
        var date: SimpleDate? = null
        var end: SimpleDate? = null
        var title: String? = null
        for (line in nonblank) {
            val split = line.indexOf(':')
            if (split < 0) continue
            val key = line.substring(0, split).uppercase(Locale.ROOT)
            val value = line.substring(split + 1)
            val property = key.substringBefore(';')
            if (key == "BEGIN" && value.equals("VEVENT", true)) {
                require(!inEvent)
                inEvent = true; nested = 0; unsupported = false; date = null; end = null; title = null
                continue
            }
            if (!inEvent) continue
            if (key == "END" && value.equals("VEVENT", true)) {
                require(nested == 0)
                val day = date
                val summary = title?.trim()
                if (!unsupported && day != null && !summary.isNullOrBlank() && summary.length <= 240 &&
                    (end == null || end == LunarAstronomer.addDays(day, 1))) events += Event(day, summary)
                else skipped++
                require(events.size + skipped <= MAX_EVENTS) { "Demasiados eventos" }
                inEvent = false
                continue
            }
            if (key == "BEGIN") { nested++; continue }
            if (key == "END") { require(nested > 0); nested--; continue }
            if (nested > 0) continue
            when (property) {
                "DTSTART" -> { date = if (key == "DTSTART;VALUE=DATE" || key == "DTSTART") validDate(value) else null; if (date == null) unsupported = true }
                "DTEND" -> { end = validDate(value); if (end == null) unsupported = true }
                "SUMMARY" -> title = decode(value)
                "RRULE", "RDATE", "EXDATE", "RECURRENCE-ID", "DURATION" -> unsupported = true
            }
        }
        require(!inEvent)
        return Import(events, skipped)
    }
}
