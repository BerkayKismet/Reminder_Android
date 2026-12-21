package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task
import java.time.LocalDateTime
import java.time.ZoneId

fun Task.scheduleZone(deviceZone: ZoneId = ZoneId.systemDefault()): ZoneId =
    resolveScheduleZone(scheduleZoneId, deviceZone)

internal fun resolveScheduleZone(zoneId: String?, deviceZone: ZoneId = ZoneId.systemDefault()): ZoneId =
    zoneId?.let { id ->
        runCatching { ZoneId.of(id) }.getOrNull()
    } ?: deviceZone

/** The same forward shift used by java.time when resolving a wall time in a gap. */
fun daylightSavingCorrection(time: LocalDateTime, zone: ZoneId): LocalDateTime? =
    zone.rules.getTransition(time)?.takeIf { it.isGap }?.let { time.plus(it.duration) }
