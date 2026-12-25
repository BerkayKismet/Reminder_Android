package com.example.lifeos

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.lifeos.data.backup.BackupTaskJson
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.local.entity.CategoryEntity
import com.example.lifeos.data.repository.DefaultTaskRepository
import com.example.lifeos.domain.model.ContextReminderPolicy
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
class EventSchedulePersistenceTest {
    private val start = LocalDate.of(2026, 12, 10)
    private val event = Task(
        id = 1L,
        title = "Conference",
        date = start,
        categoryId = 1L,
        kind = LifeItemKind.EVENT,
        allDayEventDays = 3,
    )

    @Test
    fun backupRoundTripPreservesAllDayDurationAndLegacyDefaults() {
        val restored = BackupTaskJson.tasksFrom(BackupTaskJson.tasksToJson(listOf(event))).single()
        assertEquals(3, restored.allDayEventDays)
        assertEquals(start, restored.date)

        val oldTasks = JSONArray(
            """[{"id":1,"title":"Conference","kind":"EVENT","date":"2026-12-10","categoryId":1}]""",
        )
        assertNull(BackupTaskJson.tasksFrom(oldTasks).single().allDayEventDays)
        assertNull(BackupTaskJson.tasksFrom(oldTasks).single().scheduleZoneId)
        assertNull(BackupTaskJson.tasksFrom(oldTasks).single().icsEventKey)
    }

    @Test
    fun backupReadsOldRecordsThatStillHavePrerequisiteFields() {
        val legacy = JSONArray(
            """[{"id":1,"title":"Görev","categoryId":1,"blockedByTaskId":2,"additionalPrerequisiteIds":[3]}]""",
        )
        assertEquals("Görev", BackupTaskJson.tasksFrom(legacy).single().title)
    }

    @Test
    fun contextPolicySurvivesBackupAndLegacyBackupUsesDefaults() {
        val task = event.copy(
            kind = LifeItemKind.REMINDER,
            date = null,
            allDayEventDays = null,
            contextTrigger = ContextTriggerType.WIFI,
            wifiSsid = "Home",
            contextReminderPolicy = ContextReminderPolicy(
                days = setOf(DayOfWeek.MONDAY),
                start = LocalTime.of(18, 0),
                end = LocalTime.of(23, 0),
                cooldownMinutes = 45,
            ),
        )
        val backup = BackupTaskJson.tasksToJson(listOf(task))
        assertEquals(task.contextReminderPolicy, BackupTaskJson.tasksFrom(backup).single().contextReminderPolicy)
        backup.getJSONObject(0).remove("contextReminderPolicy")
        assertEquals(ContextReminderPolicy(), BackupTaskJson.tasksFrom(backup).single().contextReminderPolicy)
    }

    @Test
    fun calendarQueryIncludesEventsThatStartBeforeTheRequestedRange() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        try {
            database.categoryDao().insertCategory(CategoryEntity(id = 1L, name = "Events", color = 0L))
            val repository = DefaultTaskRepository(database)
            repository.insertTask(event)
            repository.insertTask(
                event.copy(
                    id = 2L,
                    date = start.plusDays(2),
                    title = "Overnight",
                    allDayEventDays = null,
                    planTime = LocalTime.of(23, 30),
                    estimatedMinutes = 90,
                ),
            )

            val nextDay = start.plusDays(1)
            val lastDay = start.plusDays(3)
            assertEquals(
                setOf(nextDay, nextDay.plusDays(1), lastDay),
                repository.getEventDatesInRange(nextDay, lastDay.plusDays(1)),
            )
            assertEquals(3, repository.getTaskById(event.id)?.allDayEventDays)
        } finally {
            database.close()
        }
    }
}
