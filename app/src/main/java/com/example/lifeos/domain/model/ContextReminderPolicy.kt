package com.example.lifeos.domain.model

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime

data class ContextReminderPolicy(
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val start: LocalTime = LocalTime.MIDNIGHT,
    val end: LocalTime = LocalTime.MIDNIGHT,
    val cooldownMinutes: Int? = null,
    val locationFallbackAt: LocalDateTime? = null,
) {
    fun allows(time: ZonedDateTime): Boolean {
        val localTime = time.toLocalTime()
        if (start == end) return time.dayOfWeek in days
        if (start < end) return time.dayOfWeek in days && localTime >= start && localTime < end
        return when {
            localTime >= start -> time.dayOfWeek in days
            localTime < end -> time.dayOfWeek.minus(1) in days
            else -> false
        }
    }

    fun allowsRepeat(trigger: ContextTriggerType, lastDelivery: Long?, now: Long): Boolean {
        val minutes = cooldownMinutes ?: when (trigger) {
            ContextTriggerType.WIFI, ContextTriggerType.BLUETOOTH -> 30
            else -> 0
        }
        return minutes == 0 || lastDelivery == null ||
            now - lastDelivery >= minutes * 60_000L
    }
}
