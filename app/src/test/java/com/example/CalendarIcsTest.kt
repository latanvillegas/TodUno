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
    @Test fun boundedWeeklySeriesAndUtcRoundTrip() {
        val input = "BEGIN:VCALENDAR\nVERSION:2.0\nBEGIN:VEVENT\nUID:weekly@example\nDTSTART:20261201T090000Z\nDTEND:20261201T100000Z\nRRULE:FREQ=WEEKLY;COUNT=3;INTERVAL=2\nSUMMARY:Trabajo\nEND:VEVENT\nEND:VCALENDAR"
        val imported = CalendarIcs.parse(input)
        assertEquals(0, imported.skipped)
        assertEquals(listOf(SimpleDate(2026,12,1), SimpleDate(2026,12,15), SimpleDate(2026,12,29)), imported.events.map { it.date })
        assertEquals(1, imported.events.map { it.seriesId }.distinct().size)
        val exported = CalendarIcs.export(imported.events, 0)
        assertTrue(exported.contains("RRULE:FREQ=WEEKLY;COUNT=3;INTERVAL=2"))
        assertEquals(imported.events, CalendarIcs.parse(exported).events)
    }
    @Test fun namedZoneRoundTripAcrossUtcMidnight() {
        val event = CalendarIcs.Event(SimpleDate(2026,12,1), "Evento", "180000", "220000", "America/Lima")
        val exported = CalendarIcs.export(listOf(event), 0)
        assertTrue(exported.contains("DTSTART:20261201T230000Z"))
        assertTrue(exported.contains("DTEND:20261202T030000Z"))
        assertEquals(listOf(event), CalendarIcs.parse(exported).events)
    }
    @Test fun timedEventsPreservedAndUnboundedRecurrenceRejected() {
        val raw = "BEGIN:VCALENDAR\nVERSION:2.0\nBEGIN:VEVENT\nDTSTART:20261201T090000Z\nSUMMARY:Hora\nEND:VEVENT\n" +
            "BEGIN:VEVENT\nDTSTART;VALUE=DATE:20261201\nRRULE:FREQ=DAILY\nSUMMARY:Recurrente\nEND:VEVENT\nEND:VCALENDAR"
        val parsed = CalendarIcs.parse(raw)
        assertEquals(1, parsed.events.size)
        assertEquals("090000", parsed.events.single().startTime)
        assertEquals("UTC", parsed.events.single().zone)
        assertEquals(1, parsed.skipped)
    }
    @Test fun legacyAgendaYearsAndMultilineSummaryRoundTrip() {
        val events = listOf(
            CalendarIcs.Event(SimpleDate(1800, 1, 1), "Primera\nSegunda"),
            CalendarIcs.Event(SimpleDate(2200, 12, 30), "Final"))
        assertEquals(events, CalendarIcs.parse(CalendarIcs.export(events, 0L)).events)
    }
    @Test fun eventsWithDifferentEndTimesGetDifferentExportedUids() {
        val base = CalendarIcs.Event(SimpleDate(2026,12,1), "Meeting", "090000", "100000", "UTC")
        val events = listOf(base, base.copy(endTime = "110000"))
        val raw = CalendarIcs.export(events, 0L)
        val uids = raw.lineSequence().filter { it.startsWith("UID:") }.toList()
        assertEquals(2, uids.distinct().size)
        assertEquals(events, CalendarIcs.parse(raw).events)
    }
    @Test fun externalUidRoundTripsAndDistinguishesIdenticalEvents() {
        val raw = "BEGIN:VCALENDAR\nVERSION:2.0\nBEGIN:VEVENT\nUID:alpha@example\nDTSTART;VALUE=DATE:20261201\nSUMMARY:Meeting\nEND:VEVENT\nBEGIN:VEVENT\nUID:beta@example\nDTSTART;VALUE=DATE:20261201\nSUMMARY:Meeting\nEND:VEVENT\nEND:VCALENDAR"
        val parsed = CalendarIcs.parse(raw)
        assertEquals(listOf("alpha@example", "beta@example"), parsed.events.map { it.externalUid })
        assertEquals(parsed.events, CalendarIcs.parse(CalendarIcs.export(parsed.events, 0L)).events)
    }

    @Test fun materializedVariantsPreserveExternalUidWithoutWireUidCollision() {
        val base = CalendarIcs.Event(SimpleDate(2026,12,1), "Meeting", "090000", "100000",
            "UTC", externalUid = "source@example")
        val events = listOf(base, base.copy(endTime = "110000"))
        val raw = CalendarIcs.export(events, 0L)
        assertEquals(2, raw.lineSequence().filter { it.startsWith("UID:") }.distinct().count())
        assertEquals(events, CalendarIcs.parse(raw).events)
    }

    @Test fun longFoldedLinesAreUnfoldedBeforeValidation() {
        val raw = "BEGIN:VCALENDAR\nBEGIN:VEVENT\nDTSTART;VALUE=DATE:20261201\nSUMMARY:" +
            "a" + "\n a".repeat(239) + "\nEND:VEVENT\nEND:VCALENDAR"
        assertEquals("a".repeat(240), CalendarIcs.parse(raw).events.single().title)
    }
}
