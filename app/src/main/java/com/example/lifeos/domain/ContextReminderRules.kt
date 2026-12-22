package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.model.isAwayOn
import java.time.Instant
import java.time.ZoneId

object ContextReminderRules {
    fun allows(
        task: Task,
        preferences: UserPreferences,
        eventMillis: Long,
        deliveryMillis: Long,
        zone: ZoneId,
        lastDelivery: Long?,
    ): Boolean {
        if (!preferences.locationRemindersEnabled || !task.hasContextTrigger ||
            task.isCompleted || task.isArchived || task.isSkipped || task.isInTrash ||
            eventMillis <= preferences.awayStartedAt || eventMillis > deliveryMillis
        ) return false

        val event = Instant.ofEpochMilli(eventMillis).atZone(zone)
        val delivery = Instant.ofEpochMilli(deliveryMillis).atZone(zone)
        val policy = task.contextReminderPolicy
        return !preferences.isAwayOn(event.toLocalDate()) &&
            !preferences.isAwayOn(delivery.toLocalDate()) &&
            policy.allows(event) && policy.allows(delivery) &&
            policy.allowsRepeat(task.contextTrigger, lastDelivery, deliveryMillis)
    }
}
