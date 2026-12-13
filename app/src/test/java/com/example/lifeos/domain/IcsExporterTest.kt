package com.example.lifeos.domain

import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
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
}
