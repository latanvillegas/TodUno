package com.example

import com.example.domain.CalendarIcs
import com.example.domain.SimpleDate
import org.junit.Assert.*
import org.junit.Test

class CalendarIcsTest {
    @Test fun roundTripWithUtf8FoldingAndEscapes() {
        val events = listOf(CalendarIcs.Event(SimpleDate(2026, 12, 1), "Reunión; día, " + "á🌙".repeat(40)))
        val raw = CalendarIcs.export(events, 0L)
        assertTrue(raw.split("\r\n").all { it.toByteArray(Charsets.UTF_8).size <= 75 })
        assertEquals(events, CalendarIcs.parse(raw).events)
    }
    @Test fun timedAndRecurringEventsAreNotMisrepresented() {
        val raw = "BEGIN:VCALENDAR\nVERSION:2.0\nBEGIN:VEVENT\nDTSTART:20261201T090000Z\nSUMMARY:Hora\nEND:VEVENT\n" +
            "BEGIN:VEVENT\nDTSTART;VALUE=DATE:20261201\nRRULE:FREQ=DAILY\nSUMMARY:Recurrente\nEND:VEVENT\nEND:VCALENDAR"
        val parsed = CalendarIcs.parse(raw)
        assertTrue(parsed.events.isEmpty())
        assertEquals(2, parsed.skipped)
    }
}
