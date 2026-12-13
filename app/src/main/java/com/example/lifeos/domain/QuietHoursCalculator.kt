package com.example.lifeos.domain

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/**
 * Sessiz saat aralığı yardımcıları (gece yarısını aşan pencereleri destekler).
 * start == end ise sessiz saat yok kabul edilir.
 */
object QuietHoursCalculator {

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
