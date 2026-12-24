package com.example.lifeos

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.lifeos.data.backup.BackupTaskJson
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.local.entity.CategoryEntity
import com.example.lifeos.data.local.entity.ProjectEntity
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.data.repository.DefaultTaskRepository
import com.example.lifeos.domain.model.ContextReminderPolicy
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.ProjectMilestone
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.prerequisiteIds
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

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
    fun backupPreservesMultiplePrerequisitesAndReadsLegacySingleLink() {
        val linked = event.copy(blockedByTaskId = 2L, additionalPrerequisiteIds = listOf(3L, 4L))
        val restored = BackupTaskJson.tasksFrom(BackupTaskJson.tasksToJson(listOf(linked))).single()
        assertEquals(listOf(2L, 3L, 4L), restored.prerequisiteIds)

        val legacy = JSONArray("""[{"id":1,"title":"Görev","categoryId":1,"blockedByTaskId":2}]""")
        assertEquals(listOf(2L), BackupTaskJson.tasksFrom(legacy).single().prerequisiteIds)
    }

    @Test
    fun migrationPreservesAnExistingTimedEvent() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "event-migration-${UUID.randomUUID()}.db"
        val timedEvent = event.copy(allDayEventDays = null, planTime = LocalTime.of(23, 30))
        fun openDatabase() = Room.databaseBuilder(context, TaskDatabase::class.java, name)
            .addMigrations(*TaskDatabase.MIGRATIONS)
            .build()

        try {
            val original = openDatabase()
            try {
                original.categoryDao().insertCategory(CategoryEntity(id = 1L, name = "Events", color = 0L))
                original.projectDao().insertProject(ProjectEntity(id = 1L, title = "Legacy", categoryId = 1L))
                val repository = DefaultTaskRepository(original)
                repository.insertTask(Task(id = 2L, title = "Önkoşul", categoryId = 1L))
                repository.insertTask(timedEvent.copy(blockedByTaskId = 2L))
            } finally {
                original.close()
            }

            // Reconstruct the version 13 schema by removing columns added since then.
            val old = SQLiteDatabase.openDatabase(context.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READWRITE)
            try {
                old.execSQL("ALTER TABLE tasks DROP COLUMN allDayEventDays")
                old.execSQL("ALTER TABLE tasks DROP COLUMN repeatOptions")
                old.execSQL("ALTER TABLE tasks DROP COLUMN scheduleZoneId")
                old.execSQL("ALTER TABLE tasks DROP COLUMN icsEventKey")
                old.execSQL("ALTER TABLE tasks DROP COLUMN contextReminderPolicy")
                old.execSQL("ALTER TABLE tasks DROP COLUMN additionalPrerequisiteIds")
                old.execSQL("ALTER TABLE projects DROP COLUMN milestones")
                old.execSQL("ALTER TABLE goals DROP COLUMN progressHistory")
                old.execSQL("ALTER TABLE tasks DROP COLUMN decisionNoteJson")
                old.execSQL("ALTER TABLE tasks DROP COLUMN decisionSourceId")
                old.execSQL("ALTER TABLE tasks DROP COLUMN workPartSourceId")
                old.execSQL("ALTER TABLE tasks DROP COLUMN mutedPlanningSuggestion")
                // shared_lists indeksleri, sütunlarından önce kaldırılmalı.
                old.execSQL("DROP INDEX index_shared_lists_sharingId")
                old.execSQL("DROP INDEX index_shared_lists_sourcePackageId")
                old.execSQL("ALTER TABLE tasks DROP COLUMN habitUnit")
                old.execSQL("ALTER TABLE tasks DROP COLUMN habitPauses")
                old.execSQL("ALTER TABLE tasks DROP COLUMN notebookId")
                old.execSQL("ALTER TABLE tasks DROP COLUMN isNotePinned")
                old.execSQL("ALTER TABLE tasks DROP COLUMN textRevisionsJson")
                old.execSQL("ALTER TABLE tasks DROP COLUMN personCommitment")
                old.execSQL("ALTER TABLE tasks DROP COLUMN sharedAssignmentJson")
                old.execSQL("ALTER TABLE tasks DROP COLUMN sharedRowReceivedAt")
                old.execSQL("ALTER TABLE tasks DROP COLUMN shoppingItemJson")
                old.execSQL("ALTER TABLE tasks DROP COLUMN assetDateKind")
                old.execSQL("ALTER TABLE tasks DROP COLUMN sharedCompletionJson")
                old.execSQL("ALTER TABLE habit_logs DROP COLUMN amounts")
                old.execSQL("ALTER TABLE habit_logs DROP COLUMN quickAmount")
                old.execSQL("ALTER TABLE journal_entries DROP COLUMN textRevisionsJson")
                old.execSQL("ALTER TABLE people DROP COLUMN specialDaysJson")
                old.execSQL("ALTER TABLE people DROP COLUMN privateGiftIdeasJson")
                old.execSQL("ALTER TABLE people DROP COLUMN contactHistoryJson")
                old.execSQL("ALTER TABLE attachments DROP COLUMN pageTextsJson")
                old.execSQL("ALTER TABLE shared_lists DROP COLUMN sourcePackageId")
                old.execSQL("ALTER TABLE shared_lists DROP COLUMN sharingId")
                old.execSQL("ALTER TABLE shared_lists DROP COLUMN trackedRowsJson")
                old.execSQL("ALTER TABLE shared_lists DROP COLUMN sharingPaused")
                old.execSQL("ALTER TABLE shared_lists DROP COLUMN revokedPackageIdsJson")
                old.execSQL("ALTER TABLE assets DROP COLUMN roomName")
                old.execSQL("ALTER TABLE assets DROP COLUMN boxName")
                old.execSQL("ALTER TABLE assets DROP COLUMN serialNumber")
                old.execSQL("ALTER TABLE assets DROP COLUMN boxLabelId")
                old.execSQL("ALTER TABLE assets DROP COLUMN purchaseDate")
                old.execSQL("ALTER TABLE assets DROP COLUMN maintenanceJson")
                old.execSQL("DROP TABLE personal_routines")
                old.execSQL("DROP TABLE notebooks")
                old.execSQL("DROP TABLE note_links")
                old.version = 13
            } finally {
                old.close()
            }

            val migrated = openDatabase()
            try {
                val projectDao = migrated.projectDao()
                val project = checkNotNull(projectDao.getProjectById(1L)).toDomain()
                assertEquals("Legacy", project.title)
                assertEquals(emptyList<ProjectMilestone>(), project.milestones)
                val milestone = ProjectMilestone("m", "Ara teslim", start, listOf(timedEvent.id))
                projectDao.updateProject(project.copy(milestones = listOf(milestone)).toEntity())
                assertEquals(listOf(milestone), projectDao.getProjectById(1L)?.toDomain()?.milestones)

                val repository = DefaultTaskRepository(migrated)
                val restored = checkNotNull(repository.getTaskById(timedEvent.id))
                assertEquals(timedEvent.planTime, restored.planTime)
                assertEquals(listOf(2L), restored.prerequisiteIds)
                assertEquals(start, restored.date)
                assertNull(restored.allDayEventDays)
                assertNull(restored.scheduleZoneId)

                assertNull(restored.icsEventKey)
                assertNull(restored.workPartSourceId)
                assertNull(restored.mutedPlanningSuggestion)
                assertEquals(ContextReminderPolicy(), restored.contextReminderPolicy)
                val zoned = restored.copy(scheduleZoneId = "America/New_York", icsEventKey = "10:conference")
                repository.updateTask(zoned)
                assertEquals(zoned.scheduleZoneId, repository.getTaskById(zoned.id)?.scheduleZoneId)
                assertEquals(zoned.icsEventKey, repository.getTaskById(zoned.id)?.icsEventKey)
                val backedUp = BackupTaskJson.tasksFrom(BackupTaskJson.tasksToJson(listOf(zoned))).single()
                assertEquals(zoned.icsEventKey, backedUp.icsEventKey)
                assertEquals(zoned.scheduleZoneId, backedUp.scheduleZoneId)
            } finally {
                migrated.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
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
