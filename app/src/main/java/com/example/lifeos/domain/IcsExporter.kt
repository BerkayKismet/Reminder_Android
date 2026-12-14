package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Builds an iCalendar (.ics) document from tasks.
 */
object IcsExporter {

    private val dateTimeUtc = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
    private val stampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")

    fun export(tasks: List<Task>, productId: String = "-//Yasam Isletim Sistemi//EN"): String {
        val builder = StringBuilder()
        builder.appendLine("BEGIN:VCALENDAR")
        builder.appendLine("VERSION:2.0")
        builder.appendLine("PRODID:$productId")
        builder.appendLine("CALSCALE:GREGORIAN")
        builder.appendLine("METHOD:PUBLISH")

        val nowStamp = LocalDateTime.now(ZoneOffset.UTC).format(stampFormatter)
        tasks
            .filter { it.date != null }
            .sortedWith(
                compareBy<Task> { it.date ?: LocalDate.MAX }
                    .thenBy { it.notificationTime },
            )
            .forEach { task ->
                appendEvent(builder, task, nowStamp)
            }

        builder.appendLine("END:VCALENDAR")
        return builder.toString()
    }

    private fun appendEvent(builder: StringBuilder, task: Task, stamp: String) {
        val date = task.date ?: return
        val start = LocalDateTime.of(date, task.notificationTime)
            .atZone(ZoneOffset.systemDefault())
            .withZoneSameInstant(ZoneOffset.UTC)
        val end = start.plusHours(1)

        builder.appendLine("BEGIN:VEVENT")
        builder.appendLine("UID:task-${task.id}@yasam-isletim-sistemi")
        builder.appendLine("DTSTAMP:$stamp")
        builder.appendLine("DTSTART:${start.format(dateTimeUtc)}")
        builder.appendLine("DTEND:${end.format(dateTimeUtc)}")
        builder.appendLine("SUMMARY:${escape(task.title)}")
        if (task.description.isNotBlank()) {
            builder.appendLine("DESCRIPTION:${escape(task.description)}")
        }
        if (task.isCompleted) {
            builder.appendLine("STATUS:COMPLETED")
        }
        builder.appendLine("END:VEVENT")
    }

    private fun escape(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\n", "\\n")
            .replace("\r", "")
    }

    /** Visible for tests: formats a local date+time into UTC ICS stamp using system zone. */
    fun formatStart(date: LocalDate, time: LocalTime): String {
        return LocalDateTime.of(date, time)
            .atZone(ZoneOffset.systemDefault())
            .withZoneSameInstant(ZoneOffset.UTC)
            .format(dateTimeUtc)
    }
}
