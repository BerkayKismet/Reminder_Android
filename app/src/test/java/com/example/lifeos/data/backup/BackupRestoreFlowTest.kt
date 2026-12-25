package com.example.lifeos.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.repository.AttachmentFileStore
import com.example.lifeos.data.repository.DefaultAssetRepository
import com.example.lifeos.data.repository.DefaultAttachmentRepository
import com.example.lifeos.data.repository.DefaultCategoryRepository
import com.example.lifeos.data.repository.DefaultExpenseRepository
import com.example.lifeos.data.repository.DefaultGoalRepository
import com.example.lifeos.data.repository.DefaultHabitRepository
import com.example.lifeos.data.repository.DefaultJournalRepository
import com.example.lifeos.data.repository.DefaultNotebookRepository
import com.example.lifeos.data.repository.DefaultPersonRepository
import com.example.lifeos.data.repository.DefaultPersonalRoutineRepository
import com.example.lifeos.data.repository.DefaultPlaceRepository
import com.example.lifeos.data.repository.DefaultProjectRepository
import com.example.lifeos.data.repository.DefaultSharedListRepository
import com.example.lifeos.data.repository.DefaultTaskRepository
import com.example.lifeos.domain.backup.BackupPassphraseRequiredException
import com.example.lifeos.domain.device.DeviceAccessSnapshot
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.ExpenseLog
import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.backup.RecoveryConflictPolicy
import com.example.lifeos.domain.backup.RecoveryRecordKey
import com.example.lifeos.domain.backup.RecoveryRecordKind
import com.example.lifeos.domain.backup.RecoveryResult
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.DeviceReadinessRepository
import com.example.lifeos.domain.usecase.ApplyIcsImportUseCase
import com.example.lifeos.notification.TaskAlarmScheduler
import com.example.lifeos.notification.TaskNotificationCoordinator
import com.example.lifeos.notification.TaskReminderStore
import com.example.lifeos.widget.WidgetRefresher
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Gerçek Room, repository'ler ve ek dosyalarıyla yedek al / geri yükle akışı. */
@RunWith(RobolectricTestRunner::class)
class BackupRestoreFlowTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val date = LocalDate.of(2026, 5, 4)
    private val bytes = byteArrayOf(1, 2, 3)

    private lateinit var database: TaskDatabase
    private lateinit var tasks: DefaultTaskRepository
    private lateinit var categories: DefaultCategoryRepository
    private lateinit var people: DefaultPersonRepository
    private lateinit var journal: DefaultJournalRepository
    private lateinit var expenses: DefaultExpenseRepository
    private lateinit var attachments: DefaultAttachmentRepository
    private lateinit var manager: BackupManager
    private lateinit var recovery: DefaultBackupRecoveryRepository
    private val device = Device()

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        tasks = DefaultTaskRepository(database)
        categories = DefaultCategoryRepository(database.categoryDao())
        people = DefaultPersonRepository(database.personDao(), database)
        journal = DefaultJournalRepository(database)
        expenses = DefaultExpenseRepository(database.expenseLogDao())
        attachments = DefaultAttachmentRepository(database.attachmentDao(), AttachmentFileStore(context))
        val scheduler = TaskAlarmScheduler(context, TaskReminderStore(context))
        val widgets = object : WidgetRefresher {
            override suspend fun refreshTodayTasks() = Unit
        }
        manager = BackupManager(
            context = context,
            database = database,
            taskRepository = tasks,
            categoryRepository = categories,
            habitRepository = DefaultHabitRepository(database, database.taskDao(), database.habitCompletionDao()),
            personalRoutineRepository = DefaultPersonalRoutineRepository(database),
            personRepository = people,
            assetRepository = DefaultAssetRepository(database),
            sharedListRepository = DefaultSharedListRepository(database.sharedListDao()),
            projectRepository = DefaultProjectRepository(database.projectDao()),
            placeRepository = DefaultPlaceRepository(database.placeDao()),
            goalRepository = DefaultGoalRepository(database.goalDao(), database),
            journalRepository = journal,
            notebookRepository = DefaultNotebookRepository(database),
            attachmentRepository = attachments,
            expenseRepository = expenses,
            alarmScheduler = scheduler,
            applyIcsImport = ApplyIcsImportUseCase(tasks),
            notificationCoordinator = TaskNotificationCoordinator(scheduler),
            widgetRefresher = widgets,
            deviceReadinessRepository = device,
        )
        recovery = DefaultBackupRecoveryRepository(database, tasks, attachments, scheduler, widgets)
    }

    @After
    fun tearDown() = database.close()

    private suspend fun seed(): Task {
        val categoryId = categories.insertCategory(Category(name = "Ev", color = 1))
        val personId = people.insertPerson(Person(displayName = "Ayşe", createdAt = 1))
        val task = tasks.insertTask(
            Task(title = "Fatura", categoryId = categoryId, date = date, personId = personId, createdAt = 1),
        )
        journal.upsertEntry(JournalEntry(entryDate = date, body = "Bugün", createdAt = 1))
        expenses.insertLog(ExpenseLog(amountMinor = 500, loggedAt = date, createdAt = 1))
        attachments.insertAttachment(
            attachments.storeBytes("fis.txt", "text/plain", bytes, taskId = task.id),
        )
        return task
    }

    private fun storedFiles(): List<File> =
        File(context.filesDir, "attachments").listFiles()?.toList().orEmpty()

    @Test
    fun restoreReplacesLaterChangesWithBackedUpData() = runBlocking {
        val task = seed()
        val backup = manager.createSnapshotJson()
        tasks.updateTask(task.copy(title = "Değişti"))
        tasks.insertTask(task.copy(id = 0, title = "Sonradan", personId = null))

        val count = manager.restoreSnapshotJson(backup)

        assertEquals(1, count)
        assertEquals(listOf("Fatura"), tasks.getAllTasks().map { it.title })
        assertEquals("Ayşe", people.getAllPeople().single().displayName)
        assertEquals("Bugün", journal.getAllEntries().single().body)
        assertEquals(500L, expenses.getAllLogs().single().amountMinor)
        val restored = attachments.getAllAttachments().single()
        assertArrayEquals(bytes, attachments.readBytes(restored.relativePath))
        assertEquals("eski ek dosyası silinmeli", 1, storedFiles().size)
        assertTrue(device.checkPending.value)
    }

    @Test
    fun failedRestoreKeepsCurrentDataAndRemovesStagedFiles() = runBlocking {
        seed()
        val broken = JSONObject(manager.createSnapshotJson()).apply {
            getJSONArray("tasks").getJSONObject(0).put("categoryId", 999)
        }.toString()

        assertThrows(Exception::class.java) { runBlocking { manager.restoreSnapshotJson(broken) } }

        assertEquals(listOf("Fatura"), tasks.getAllTasks().map { it.title })
        assertEquals("Ayşe", people.getAllPeople().single().displayName)
        assertEquals(1, attachments.getAllAttachments().size)
        assertEquals(1, storedFiles().size)
    }

    @Test
    fun encryptedExportNeedsPassphraseToBeOpened() = runBlocking {
        seed()
        val uri = Uri.fromFile(File(context.cacheDir, "yedek.json")).toString()
        manager.exportEncryptedToUri(uri, "cok-gizli-parola".toCharArray())

        assertThrows(BackupPassphraseRequiredException::class.java) {
            runBlocking { manager.prepareRestore(uri, null) }
        }
        val prepared = manager.prepareRestore(uri, "cok-gizli-parola".toCharArray())

        assertEquals(1, prepared.preview.taskCount)
        assertEquals(1, prepared.preview.attachmentsWithContent)
    }

    @Test
    fun selectiveRecoveryAddsACopyWithoutTouchingTheExistingTask() = runBlocking {
        val task = seed()
        val backup = manager.createSnapshotJson()
        tasks.updateTask(task.copy(title = "Güncel"))
        val selection = setOf(RecoveryRecordKey(RecoveryRecordKind.ITEM, task.id))

        val preview = recovery.previewRecovery(backup, selection)
        val result = recovery.recover(backup, preview, RecoveryConflictPolicy.CREATE_COPY)

        assertTrue(result is RecoveryResult.Applied)
        assertEquals(listOf("Fatura", "Güncel"), tasks.getAllTasks().map { it.title }.sorted())
        assertEquals(2, attachments.getAllAttachments().size)
    }

    private class Device : DeviceReadinessRepository {
        override val checkPending = MutableStateFlow(false)

        override fun setCheckPending(pending: Boolean) {
            checkPending.value = pending
        }

        override suspend fun accessSnapshot(preferences: UserPreferences): DeviceAccessSnapshot = error("unused")
    }
}
