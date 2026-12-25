package com.example.lifeos.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Pure helpers for reminder trigger timestamps.
 */
object NotificationTriggerCalculator {

    data class Preview(val upcoming: List<Long>, val past: List<Long>)

    fun triggers(
        date: LocalDate,
        time: LocalTime,
        offsets: Collection<Int>,
        zone: ZoneId,
    ): List<Long> = ReminderOffsets.normalize(offsets).map { toEpochMilli(date, time, it, zone) }

    fun preview(
        dates: Sequence<LocalDate>,
        time: LocalTime,
        offsets: Collection<Int>,
        nowMillis: Long,
        scheduleZone: ZoneId,
    ): Preview {
        val occurrences = dates.map { triggers(it, time, offsets, scheduleZone) }.toList()
        val upcoming = occurrences.flatten()
            .asSequence()
            .filter { isInFuture(it, nowMillis) }
            .sorted()
            .take(5)
            .toList()
        val past = occurrences.firstOrNull().orEmpty().filterNot { isInFuture(it, nowMillis) }.sorted()
        return Preview(upcoming, past)
    }


    fun toEpochMilli(
        date: LocalDate,
        notificationTime: LocalTime,
        remindBeforeMinutes: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        return LocalDateTime.of(date, notificationTime)
            .atZone(zoneId)
            .minusMinutes(remindBeforeMinutes.coerceAtLeast(0).toLong())
            .toInstant()
            .toEpochMilli()
    }

    fun isInFuture(triggerEpochMilli: Long, nowEpochMilli: Long): Boolean {
        return triggerEpochMilli > nowEpochMilli
    }
}
