package com.example.lifeos.domain

import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class IcsExporterTest {

    @Test
    fun exportContainsVeventAndEscapedTitle() {
        val ics = IcsExporter.export(
            listOf(
                Task(
                    id = 7,
                    title = "Doktor, kontrol",
                    description = "Line1\nLine2",
                    date = LocalDate.of(2026, 3, 10),
                    notificationTime = LocalTime.of(9, 30),
                    categoryId = 1L,
                    isStarred = true,
                    repeatType = RepeatType.NONE
                )
            )
        )

        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("BEGIN:VEVENT"))
        assertTrue(ics.contains("UID:task-7@yasam-isletim-sistemi"))
        assertTrue(ics.contains("PRODID:-//Yasam Isletim Sistemi//EN"))
        assertTrue(ics.contains("SUMMARY:Doktor\\, kontrol"))
        assertTrue(ics.contains("DESCRIPTION:Line1\\nLine2"))
        assertTrue(ics.contains("END:VCALENDAR"))
    }

    @Test
    fun fixedZoneEventExportsItsCityInstant() {
        val meeting = Task(
            title = "Meeting",
            categoryId = 1,
            date = LocalDate.of(2026, 7, 1),
            planTime = LocalTime.of(9, 0),
            scheduleZoneId = "America/New_York",
            kind = com.example.lifeos.domain.model.LifeItemKind.EVENT,
        )
        val ics = IcsExporter.export(listOf(meeting))
        assertTrue(ics.contains("DTSTART:20260701T130000Z"))
        assertTrue(ics.contains("DTEND:20260701T140000Z"))
    }

    @Test
    fun exportOmitsSkippedDatesAndRetiredOccurrences() {
        val task = Task(id = 1, title = "Moved", date = LocalDate.of(2027, 1, 1), categoryId = 1)
        val ics = IcsExporter.export(listOf(
            task,
            task.copy(id = 2, title = "Skipped", isSkipped = true),
            task.copy(id = 3, title = "Retired", deletedAt = 1L),
        ))

        assertTrue(ics.contains("SUMMARY:Moved"))
        assertFalse(ics.contains("SUMMARY:Skipped"))
        assertFalse(ics.contains("SUMMARY:Retired"))
    }

}
