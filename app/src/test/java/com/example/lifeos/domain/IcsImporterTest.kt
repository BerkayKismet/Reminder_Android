package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class IcsImporterTest {
    @Test
    fun exportAndImportPreserveAllDayAndOvernightRanges() {
        val date = LocalDate.of(2026, 12, 10)
        val allDay = com.example.lifeos.domain.model.Task(
            title = "All day",
            date = date,
            categoryId = 1,
            kind = com.example.lifeos.domain.model.LifeItemKind.EVENT,
            allDayEventDays = 2,
        )
        val overnight = allDay.copy(
            title = "Overnight",
            planTime = LocalTime.of(23, 30),
            estimatedMinutes = 90,
            allDayEventDays = null,
        )
        val ics = IcsExporter.export(listOf(allDay, overnight))
        assertTrue(ics.contains("DTEND;VALUE=DATE:20261212"))
        val events = IcsImporter.parse(ics).associateBy { it.title }
        assertEquals(date, events.getValue("All day").date)
        assertEquals(2, events.getValue("All day").allDayEventDays)
        val timed = events.getValue("Overnight")
        assertEquals(
            date.atTime(23, 30).atZone(ZoneId.systemDefault()).toInstant(),
            timed.date.atTime(timed.time).atZone(ZoneId.of(timed.scheduleZoneId)).toInstant(),
        )
        assertEquals(90, timed.durationMinutes)
    }

    @Test
    fun parse_readsSummaryAndDtStart() {
        val ics = """
            BEGIN:VCALENDAR
            VERSION:2.0
            BEGIN:VEVENT
            UID:task-1@yasam-isletim-sistemi
            DTSTART:20261210T090000
            SUMMARY:Doktor\, kontrol
            DESCRIPTION:Line1\nLine2
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()

        val events = IcsImporter.parse(ics)
        assertEquals(1, events.size)
        assertEquals("Doktor, kontrol", events[0].title)
        assertEquals("Line1\nLine2", events[0].description)
        assertEquals(LocalDate.of(2026, 12, 10), events[0].date)
        assertEquals(LocalTime.of(9, 0), events[0].time)
    }

    @Test
    fun parse_readsFoldedIdentityAndDistinguishesDetachedOccurrences() {
        val ics = """
            BEGIN:VEVENT
            UID:meeting-
             series
            SUMMARY:Planning
            DTSTART;TZID=Europe/Istanbul:20261210T110000
            DTEND:20261210T090000Z
            BEGIN:VALARM
            DESCRIPTION:Alarm description
            END:VALARM
            END:VEVENT
            BEGIN:VEVENT
            UID:meeting-series
            RECURRENCE-ID;TZID=Europe/Istanbul:20261217T110000
            SUMMARY:Moved occurrence
            DTSTART:20261217T090000Z
            END:VEVENT
            BEGIN:VEVENT
            UID:meeting-series
            RECURRENCE-ID:20261217T080000Z
            SUMMARY:Same occurrence
            DTSTART:20261217T090000Z
            END:VEVENT
        """.trimIndent()
        val (master, detached, equivalent) = IcsImporter.parse(ics)
        assertEquals("Europe/Istanbul", master.scheduleZoneId)
        assertEquals(60, master.durationMinutes)
        assertEquals("", master.description)
        assertNotEquals(master.key, detached.key)
        assertEquals(detached.key, equivalent.key)
    }

    @Test
    fun parse_skipsEventsWithoutSummary() {
        val ics = """
            BEGIN:VCALENDAR
            BEGIN:VEVENT
            DTSTART:20261210T090000
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()
        assertTrue(IcsImporter.parse(ics).isEmpty())
    }
}
