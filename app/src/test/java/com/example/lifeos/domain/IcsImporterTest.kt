package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class IcsImporterTest {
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
