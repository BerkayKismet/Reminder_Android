package com.example.lifeos.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Reads event titles, descriptions and date or date-time ranges from VEVENT entries.
 */
object IcsImporter {

    data class ParsedEvent(
        val title: String,
        val description: String = "",
        val date: LocalDate,
        val time: LocalTime,
        val allDayEventDays: Int? = null,
        val durationMinutes: Int? = null,
    )

    private val utcDateTime = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
    private val localDateTime = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
    private val dateOnly = DateTimeFormatter.ofPattern("yyyyMMdd")

    fun parse(ics: String): List<ParsedEvent> {
        val events = mutableListOf<ParsedEvent>()
        var inEvent = false
        var summary: String? = null
        var description: String? = null
        var dtStart: String? = null
        var dtEnd: String? = null

        fun flush() {
            val title = summary?.trim().orEmpty()
            val startRaw = dtStart?.trim().orEmpty()
            if (title.isNotEmpty() && startRaw.isNotEmpty()) {
                parseDateTime(startRaw)?.let { pair ->
                    val endRaw = dtEnd?.trim().orEmpty()
                    val allDay = startRaw.length == 8
                    val end = parseDateTime(endRaw)?.takeIf { (endRaw.length == 8) == allDay }
                    val days = if (allDay) {
                        end?.let { ChronoUnit.DAYS.between(pair.first, it.first) }
                            ?.takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt() ?: 1
                    } else null
                    val minutes = if (!allDay && end != null) {
                        ChronoUnit.MINUTES.between(pair.first.atTime(pair.second), end.first.atTime(end.second))
                            .takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt()
                    } else null
                    events += ParsedEvent(
                        title = unescape(title),
                        description = unescape(description.orEmpty()),
                        date = pair.first,
                        time = pair.second,
                        allDayEventDays = days,
                        durationMinutes = minutes,
                    )
                }
            }
            summary = null
            description = null
            dtStart = null
            dtEnd = null
        }

        ics.lineSequence().forEach { rawLine ->
            val line = rawLine.trimEnd('\r')
            when {
                line.equals("BEGIN:VEVENT", ignoreCase = true) -> {
                    inEvent = true
                    summary = null
                    description = null
                    dtStart = null
                    dtEnd = null
                }
                line.equals("END:VEVENT", ignoreCase = true) -> {
                    if (inEvent) flush()
                    inEvent = false
                }
                inEvent && line.startsWith("SUMMARY", ignoreCase = true) -> {
                    summary = valueOf(line)
                }
                inEvent && line.startsWith("DESCRIPTION", ignoreCase = true) -> {
                    description = valueOf(line)
                }
                inEvent && line.startsWith("DTSTART", ignoreCase = true) -> {
                    dtStart = valueOf(line)
                }
                inEvent && line.startsWith("DTEND", ignoreCase = true) -> {
                    dtEnd = valueOf(line)
                }
            }
        }
        return events
    }

    private fun valueOf(line: String): String {
        val idx = line.indexOf(':')
        return if (idx >= 0) line.substring(idx + 1) else ""
    }

    private fun parseDateTime(raw: String): Pair<LocalDate, LocalTime>? {
        val value = raw.trim()
        return runCatching {
            when {
                value.endsWith("Z", ignoreCase = true) && value.contains("T") -> {
                    val utc = LocalDateTime.parse(value.uppercase(), utcDateTime)
                    val local = utc.atOffset(ZoneOffset.UTC)
                        .atZoneSameInstant(ZoneOffset.systemDefault())
                        .toLocalDateTime()
                    local.toLocalDate() to local.toLocalTime()
                }
                value.contains("T") -> {
                    val local = LocalDateTime.parse(value.substringBefore('.'), localDateTime)
                    local.toLocalDate() to local.toLocalTime()
                }
                else -> {
                    val date = LocalDate.parse(value, dateOnly)
                    date to LocalTime.of(9, 0)
                }
            }
        }.getOrNull()
    }

    private fun unescape(value: String): String {
        return value
            .replace("\\n", "\n")
            .replace("\\,", ",")
            .replace("\\;", ";")
            .replace("\\\\", "\\")
    }
}
