package com.example.lifeos.domain

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Reads explicit VEVENT entries, including detached occurrences. */
object IcsImporter {

    data class ParsedEvent(
        val title: String,
        val description: String = "",
        val date: LocalDate,
        val time: LocalTime,
        val allDayEventDays: Int? = null,
        val durationMinutes: Int? = null,
        val scheduleZoneId: String? = null,
        val key: String? = null,
    )

    private val localDateTime = DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmmss")
        .withResolverStyle(java.time.format.ResolverStyle.STRICT)

    fun parse(ics: String): List<ParsedEvent> = buildList {
        val properties = mutableMapOf<String, Property>()
        var depth = 0
        for (line in unfoldedLines(ics)) {
            when {
                depth == 0 && line.equals("BEGIN:VEVENT", ignoreCase = true) -> {
                    properties.clear()
                    depth = 1
                }
                depth == 1 && line.equals("END:VEVENT", ignoreCase = true) -> {
                    readEvent(properties)?.let(::add)
                    depth = 0
                }
                depth > 0 && line.startsWith("BEGIN:", ignoreCase = true) -> depth++
                depth > 1 && line.startsWith("END:", ignoreCase = true) -> depth--
                depth == 1 && ':' in line -> {
                    val header = line.substringBefore(':')
                    properties.putIfAbsent(
                        header.substringBefore(';').uppercase(),
                        Property(header, line.substringAfter(':')),
                    )
                }
            }
        }
    }

    private fun readEvent(properties: Map<String, Property>): ParsedEvent? {
        val title = properties["SUMMARY"]?.value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val start = properties["DTSTART"]?.let(::parseDateTime) ?: return null
        val end = properties["DTEND"]?.let(::parseDateTime)
        val allDay = start.time == null
        val days = if (allDay) {
            end?.takeIf { it.time == null }
                ?.let { ChronoUnit.DAYS.between(start.date, it.date) }
                ?.positiveInt() ?: 1
        } else null
        val minutes = if (!allDay && end?.time != null) {
            val startLocal = start.date.atTime(start.time)
            val endLocal = end.date.atTime(end.time)
            val startZone = start.zone ?: end.zone
            if (startZone != null) {
                Duration.between(startLocal.atZone(startZone), endLocal.atZone(end.zone ?: startZone))
            } else {
                Duration.between(startLocal, endLocal)
            }.toMinutes().positiveInt()
        } else null
        val uid = properties["UID"]?.value?.trim()?.takeIf { it.isNotEmpty() }?.let(::unescape)
        val recurrence = properties["RECURRENCE-ID"]?.let { property ->
            parseDateTime(property)?.identity() ?: property.value.trim()
        }
        return ParsedEvent(
            title = unescape(title),
            description = unescape(properties["DESCRIPTION"]?.value.orEmpty()),
            date = start.date,
            time = start.time ?: LocalTime.of(9, 0),
            allDayEventDays = days,
            durationMinutes = minutes,
            scheduleZoneId = start.zone?.id,
            key = uid?.let { "${it.length}:$it${recurrence.orEmpty()}" },
        )
    }

    private data class Property(val header: String, val value: String)

    private data class EventDateTime(val date: LocalDate, val time: LocalTime?, val zone: ZoneId?) {
        fun identity(): String {
            val local = time?.let(date::atTime) ?: return date.toString()
            return zone?.let { local.atZone(it).toInstant().toString() } ?: local.toString()
        }
    }

    private fun parseDateTime(property: Property): EventDateTime? = runCatching {
        val value = property.value.trim().uppercase()
        if ('T' !in value) {
            EventDateTime(LocalDate.parse(value, DateTimeFormatter.BASIC_ISO_DATE), null, null)
        } else {
            val zone = if (value.endsWith('Z')) {
                ZoneId.of("UTC")
            } else {
                property.header.split(';').drop(1)
                    .firstOrNull { it.startsWith("TZID=", ignoreCase = true) }
                    ?.substringAfter('=')?.trim('"')?.let(ZoneId::of)
            }
            val local = LocalDateTime.parse(value.removeSuffix("Z").substringBefore('.'), localDateTime)
            EventDateTime(local.toLocalDate(), local.toLocalTime(), zone)
        }
    }.getOrNull()

    private fun unfoldedLines(ics: String): Sequence<String> = sequence {
        var current: StringBuilder? = null
        for (line in ics.lineSequence()) {
            if ((line.startsWith(' ') || line.startsWith('\t')) && current != null) {
                current.append(line.substring(1))
            } else {
                current?.let { yield(it.toString()) }
                current = StringBuilder(line.removePrefix("\uFEFF"))
            }
        }
        current?.let { yield(it.toString()) }
    }

    private fun Long.positiveInt(): Int? = takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt()

    private val escapedCharacter = Regex("""\\([nN,;\\])""")

    private fun unescape(value: String): String = escapedCharacter.replace(value) { match ->
        val character = match.groupValues[1]
        if (character.equals("n", ignoreCase = true)) "\n" else character
    }
}
