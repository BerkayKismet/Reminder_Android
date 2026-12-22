package com.example.lifeos.data.mapper

import com.example.lifeos.data.local.entity.CategoryEntity
import com.example.lifeos.data.local.entity.TaskEntity
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.ContextReminderPolicy
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class EntityMappersTest {

    @Test
    fun locationFallbackRoundTripsAndOldEncodingsKeepTheirSchedule() {
        val fallback = LocalDateTime.of(2026, 12, 22, 18, 0)
        val old = ContextReminderPolicy(cooldownMinutes = 45)
        val policy = old.copy(locationFallbackAt = fallback)
        assertEquals(policy, ContextReminderPolicyEncoding.decode(ContextReminderPolicyEncoding.encode(policy)))
        assertEquals(old, ContextReminderPolicyEncoding.decode(ContextReminderPolicyEncoding.encode(old)))
        assertEquals(old, ContextReminderPolicyEncoding.decode("1,2,3,4,5,6,7|00:00|00:00|45|invalid"))
    }

    @Test
    fun contextReminderPolicyRoundTripsAndLegacyRowsUseDefaults() {
        val policy = ContextReminderPolicy(
            days = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
            start = LocalTime.of(18, 30),
            end = LocalTime.of(1, 0),
            cooldownMinutes = 0,
        )
        val entity = Task(
            title = "Home", categoryId = 1, contextTrigger = ContextTriggerType.WIFI,
            contextReminderPolicy = policy,
        ).toEntity()

        assertEquals(policy, entity.toDomain().contextReminderPolicy)
        assertEquals(ContextReminderPolicy(), entity.copy(contextReminderPolicy = null).toDomain().contextReminderPolicy)
    }

    @Test
    fun taskRoundTrip_preservesCoreFieldsAndNormalizes() {
        val domain = Task(
            id = 5L,
            title = "Call",
            description = "Mom",
            date = LocalDate.of(2026, 3, 10),
            isCompleted = false,
            isRepeating = true,
            repeatInterval = 1,
            repeatType = RepeatType.WEEKLY,
            createdAt = 1_700_000_000_000L,
            notificationTime = LocalTime.of(9, 15),
            planTime = LocalTime.of(10, 0),
            allDayEventDays = 3,
            hasNotification = true,
            remindBeforeOffsets = listOf(15, 0, 15),
            categoryId = 2L,
            isStarred = true,
            isArchived = false,
            manualOrder = 3,
            seriesId = 5L,
            kind = LifeItemKind.TASK,
            estimatedMinutes = 20,
            rescheduleCount = -2,
            habitTargetPerDay = 0,
            isMedication = false,
            doseLabel = "  ",
            doseWindowMinutes = 3,
            contextTrigger = ContextTriggerType.NONE,
            contextTag = "phone",
            placeKey = null,
            placeLabel = null,
            latitude = null,
            longitude = null,
            geofenceRadiusMeters = 10,
            wifiSsid = "\"HomeNet\"",
            bluetoothName = "  buds  ",
            personId = 8L,
            assetId = null,
            sharedListId = null,
            projectId = 4L,
            gtdStatus = GtdStatus.NEXT,
            blockedByTaskId = 9L,
            additionalPrerequisiteIds = listOf(10L, 11L),
            subtasks = listOf(SubTask(id = "a", title = "Dial")),
        )

        val entity = domain.toEntity()
        val restored = entity.toDomain()

        assertEquals(5L, restored.id)
        assertEquals("Call", restored.title)
        assertEquals(9L, restored.blockedByTaskId)
        assertEquals(listOf(10L, 11L), restored.additionalPrerequisiteIds)
        assertEquals(LocalTime.of(9, 15), restored.notificationTime)
        assertEquals(LocalTime.of(10, 0), restored.planTime)
        assertEquals(3, restored.allDayEventDays)
        assertEquals(listOf(0, 15), restored.remindBeforeOffsets)
        assertEquals(0, restored.rescheduleCount)
        assertEquals(1, restored.habitTargetPerDay)
        assertNull(restored.doseLabel)
        assertEquals(5, restored.doseWindowMinutes)
        assertEquals(50, restored.geofenceRadiusMeters)
        assertEquals("HomeNet", restored.wifiSsid)
        assertEquals("buds", restored.bluetoothName)
        assertEquals(GtdStatus.NEXT, restored.gtdStatus)
        assertEquals(domain.subtasks, restored.subtasks)
        assertEquals(entity, restored.toEntity())
    }

    @Test
    fun taskEntityToDomain_clampsGeofenceUpperBound() {
        val entity = TaskEntity(
            id = 1L,
            title = "Arrive",
            date = LocalDate.of(2026, 1, 1),
            categoryId = 1L,
            geofenceRadiusMeters = 9_999,
            wifiSsid = "  ",
            bluetoothName = "",
        )

        val domain = entity.toDomain()

        assertEquals(2000, domain.geofenceRadiusMeters)
        assertNull(domain.wifiSsid)
        assertNull(domain.bluetoothName)
        assertFalse(domain.isStarred)
    }

    @Test
    fun categoryRoundTrip_preservesFields() {
        val category = Category(id = 3L, name = "Work", color = 0xFF112233, icon = "💼")

        assertEquals(category, category.toEntity().toDomain())
        assertEquals(
            CategoryEntity(id = 3L, name = "Work", color = 0xFF112233, icon = "💼"),
            category.toEntity(),
        )
    }
}
