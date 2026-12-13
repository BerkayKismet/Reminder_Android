package com.example.lifeos.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Günlük özet bildiriminin bir sonraki tetik anını hesaplar.
 */
object DailyDigestCalculator {

    fun nextTriggerEpochMilli(
        digestTime: LocalTime,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowEpochMilli: Long = System.currentTimeMillis(),
    ): Long {
        val now = Instant.ofEpochMilli(nowEpochMilli).atZone(zoneId)
        var candidate = now.toLocalDate().atTime(digestTime).atZone(zoneId)
        if (!candidate.toInstant().isAfter(now.toInstant())) {
            candidate = now.toLocalDate().plusDays(1).atTime(digestTime).atZone(zoneId)
        }
        return candidate.toInstant().toEpochMilli()
    }

    fun nextOccurrenceDate(
        digestTime: LocalTime,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowEpochMilli: Long = System.currentTimeMillis(),
    ): LocalDate {
        return Instant.ofEpochMilli(
            nextTriggerEpochMilli(digestTime, zoneId, nowEpochMilli)
        ).atZone(zoneId).toLocalDate()
    }
}
