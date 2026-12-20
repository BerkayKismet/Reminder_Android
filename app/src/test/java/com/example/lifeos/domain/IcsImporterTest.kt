package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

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
        assertEquals(LocalTime.of(23, 30), events.getValue("Overnight").time)
        assertEquals(90, events.getValue("Overnight").durationMinutes)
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
