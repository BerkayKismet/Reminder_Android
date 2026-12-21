package com.example.lifeos.domain

import com.example.lifeos.domain.model.UserPreferences
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Sessiz saat aralığı yardımcıları (gece yarısını aşan pencereleri destekler).
 * start == end ise sessiz saat yok kabul edilir.
 */
object QuietHoursCalculator {

    fun deferIfNeeded(
        nowEpochMilli: Long,
        preferences: UserPreferences,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        if (!preferences.quietHoursEnabled) return nowEpochMilli

        fun windowStartingOn(date: LocalDate): Pair<Long, Long>? {
            val weekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
            val start = if (weekend) preferences.quietHoursWeekendStart else preferences.quietHoursStart
            val end = if (weekend) preferences.quietHoursWeekendEnd else preferences.quietHoursEnd
            if (start == end) return null

            val endDate = if (end < start) date.plusDays(1) else date
            return date.atTime(start).atZone(zoneId).toInstant().toEpochMilli() to
                endDate.atTime(end).atZone(zoneId).toInstant().toEpochMilli()
        }

        val date = Instant.ofEpochMilli(nowEpochMilli).atZone(zoneId).toLocalDate()
        var release = nowEpochMilli
        // Check yesterday first, then join any touching or overlapping windows.
        for (offset in -1L..2L) {
            val (start, end) = windowStartingOn(date.plusDays(offset)) ?: continue
            if (release >= start && release < end) release = end
        }
        return release
    }


    fun isActive(enabled: Boolean, start: LocalTime, end: LocalTime): Boolean =
        enabled && start != end

    fun contains(now: LocalTime, start: LocalTime, end: LocalTime): Boolean {
        if (start == end) return false
        return if (start < end) {
            now >= start && now < end
        } else {
            now >= start || now < end
        }
    }

    /**
     * nowEpochMilli sessiz saat içindeyse pencerenin bitiş anına erteler;
     * değilse aynı zamanı döner.
     */
    fun deferIfNeeded(
        nowEpochMilli: Long,
        enabled: Boolean,
        start: LocalTime,
        end: LocalTime,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        if (!isActive(enabled, start, end)) return nowEpochMilli

        val zoned = Instant.ofEpochMilli(nowEpochMilli).atZone(zoneId)
        val local = zoned.toLocalTime()
        if (!contains(local, start, end)) return nowEpochMilli

        val endDate = when {
            start < end -> zoned.toLocalDate()
            local >= start -> zoned.toLocalDate().plusDays(1)
            else -> zoned.toLocalDate()
        }
        return endDate.atTime(end).atZone(zoneId).toInstant().toEpochMilli()
    }
}
