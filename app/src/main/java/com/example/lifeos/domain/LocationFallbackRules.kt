package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.canSetOneTimeReminder
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object LocationFallbackRules {
    fun nextAt(time: LocalTime, now: LocalDateTime): LocalDateTime {
        val today = now.toLocalDate().atTime(time)
        return if (today > now) today else today.plusDays(1)
    }

    fun triggerMillis(task: Task, zone: ZoneId): Long? {
        if (task.kind != LifeItemKind.REMINDER || !task.hasLocationContextTrigger || !task.canSetOneTimeReminder()) {
            return null
        }
        return task.contextReminderPolicy.locationFallbackAt?.atZone(zone)?.toInstant()?.toEpochMilli()
    }

    fun shouldDeliver(task: Task, zone: ZoneId, scheduledMillis: Long, hasLocationPermission: Boolean): Boolean =
        !hasLocationPermission && triggerMillis(task, zone) == scheduledMillis
}
