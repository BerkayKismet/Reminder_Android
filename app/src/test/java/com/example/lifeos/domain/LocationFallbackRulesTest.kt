package com.example.lifeos.domain

import com.example.lifeos.domain.model.ContextReminderPolicy
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationFallbackRulesTest {
    private val zone = ZoneId.of("Europe/Istanbul")
    private val selected = LocalDateTime.of(2026, 12, 22, 18, 0)
    private val millis = selected.atZone(zone).toInstant().toEpochMilli()
    private val task = Task(
        id = 1,
        title = "Hatirlatici",
        categoryId = 1,
        kind = LifeItemKind.REMINDER,
        contextTrigger = ContextTriggerType.ARRIVE,
        hasNotification = false,
        contextReminderPolicy = ContextReminderPolicy(locationFallbackAt = selected),
    )

    @Test
    fun selectedHourUsesNextOccurrence() {
        assertEquals(selected, LocationFallbackRules.nextAt(LocalTime.of(18, 0), selected.minusMinutes(1)))
        assertEquals(selected.plusDays(1), LocationFallbackRules.nextAt(LocalTime.of(18, 0), selected))
    }

    @Test
    fun openReminderDeliversOnlyIfLocationPermissionIsMissingAtDelivery() {
        assertEquals(millis, LocationFallbackRules.triggerMillis(task, zone))
        assertTrue(LocationFallbackRules.shouldDeliver(task, zone, millis, hasLocationPermission = false))
        assertFalse(LocationFallbackRules.shouldDeliver(task, zone, millis, hasLocationPermission = true))
        assertTrue(LocationFallbackRules.shouldDeliver(task, zone, millis, hasLocationPermission = false))
    }

    @Test
    fun completedArchivedSkippedAndDeletedRemindersDoNotDeliver() {
        val inactive = listOf(
            task.copy(isCompleted = true),
            task.copy(isArchived = true),
            task.copy(isSkipped = true),
            task.copy(deletedAt = 42),
        )
        inactive.forEach {
            assertNull(LocationFallbackRules.triggerMillis(it, zone))
            assertFalse(LocationFallbackRules.shouldDeliver(it, zone, millis, hasLocationPermission = false))
        }
    }

    @Test
    fun removedChangedAndNonLocationFallbacksRejectOldAlarm() {
        val changed = listOf(
            task.copy(contextReminderPolicy = ContextReminderPolicy()),
            task.copy(contextReminderPolicy = ContextReminderPolicy(locationFallbackAt = selected.plusHours(1))),
            task.copy(contextTrigger = ContextTriggerType.WIFI),
        )
        changed.forEach {
            assertFalse(LocationFallbackRules.shouldDeliver(it, zone, millis, hasLocationPermission = false))
        }
    }
}
