package com.example.lifeos.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Pure helpers for reminder trigger timestamps.
 */
object NotificationTriggerCalculator {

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
