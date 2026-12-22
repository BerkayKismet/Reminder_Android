package com.example.lifeos.ui

import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class AddTaskFormTest {

    private val date = LocalDate.of(2026, 3, 10)

    @Test
    fun toAddTaskParams_copiesAllFields() {
        val form = sampleForm()

        val params = form.toAddTaskParams(date)

        assertEquals(form.title, params.title)
        assertEquals(form.description, params.description)
        assertEquals(date, params.date)
        assertEquals(form.isRepeating, params.isRepeating)
        assertEquals(form.repeatInterval, params.repeatInterval)
        assertEquals(form.repeatType, params.repeatType)
        assertEquals(form.notificationTime, params.notificationTime)
        assertEquals(form.hasNotification, params.hasNotification)
        assertEquals(form.remindBeforeOffsets, params.remindBeforeOffsets)
        assertEquals(form.categoryId, params.categoryId)
        assertEquals(form.isStarred, params.isStarred)
        assertEquals(form.kind, params.kind)
        assertEquals(form.estimatedMinutes, params.estimatedMinutes)
        assertEquals(form.habitTargetPerDay, params.habitTargetPerDay)
        assertEquals(form.isMedication, params.isMedication)
        assertEquals(form.doseLabel, params.doseLabel)
        assertEquals(form.doseWindowMinutes, params.doseWindowMinutes)
        assertEquals(form.contextTrigger, params.contextTrigger)
        assertEquals(form.contextTag, params.contextTag)
        assertEquals(form.placeKey, params.placeKey)
        assertEquals(form.placeLabel, params.placeLabel)
        assertEquals(form.latitude, params.latitude)
        assertEquals(form.longitude, params.longitude)
        assertEquals(form.geofenceRadiusMeters, params.geofenceRadiusMeters)
        assertEquals(form.wifiSsid, params.wifiSsid)
        assertEquals(form.bluetoothName, params.bluetoothName)
        assertEquals(form.personId, params.personId)
        assertEquals(form.assetId, params.assetId)
        assertEquals(form.sharedListId, params.sharedListId)
        assertEquals(form.projectId, params.projectId)
        assertEquals(form.gtdStatus, params.gtdStatus)
        assertEquals(form.blockedByTaskId, params.blockedByTaskId)
        assertEquals(form.additionalPrerequisiteIds, params.additionalPrerequisiteIds)
        assertEquals(form.subtasks, params.subtasks)
    }

    @Test
    fun toUpdateTaskParams_keepsExistingAndCopiesFormFields() {
        val existing = Task(
            id = 42L,
            title = "Old",
            date = date,
            categoryId = 1L,
            isCompleted = true,
        )
        val form = sampleForm().copy(title = "New title", isStarred = true)

        val params = form.toUpdateTaskParams(existing)

        assertEquals(existing, params.existing)
        assertEquals("New title", params.title)
        assertTrue(params.isStarred)
        assertEquals(form.kind, params.kind)
        assertEquals(form.gtdStatus, params.gtdStatus)
        assertEquals(form.subtasks, params.subtasks)
        assertFalse(params.isMedication)
    }

    private fun sampleForm() = AddTaskForm(
        title = "Buy milk",
        description = "2L",
        isRepeating = true,
        repeatInterval = 2,
        repeatType = RepeatType.WEEKLY,
        notificationTime = LocalTime.of(8, 30),
        hasNotification = true,
        remindBeforeOffsets = listOf(0, 15),
        categoryId = 3L,
        isStarred = false,
        kind = LifeItemKind.TASK,
        estimatedMinutes = 25,
        habitTargetPerDay = 1,
        isMedication = false,
        doseLabel = null,
        doseWindowMinutes = null,
        contextTrigger = ContextTriggerType.NONE,
        contextTag = "errands",
        placeKey = null,
        placeLabel = null,
        latitude = null,
        longitude = null,
        geofenceRadiusMeters = 150,
        wifiSsid = null,
        bluetoothName = null,
        personId = 7L,
        assetId = null,
        sharedListId = null,
        projectId = 9L,
        gtdStatus = GtdStatus.NEXT,
        blockedByTaskId = 11L,
        additionalPrerequisiteIds = listOf(12L, 13L),
        subtasks = listOf(SubTask(id = "a", title = "Store")),
    )
}
