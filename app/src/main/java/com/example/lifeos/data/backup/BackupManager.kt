package com.example.lifeos.data.backup

import android.content.Context
import androidx.core.net.toUri
import androidx.room.withTransaction
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.domain.IcsExporter
import com.example.lifeos.domain.IcsImporter
import com.example.lifeos.domain.backup.BackupEnvelope
import com.example.lifeos.domain.backup.BackupFormats
import com.example.lifeos.domain.backup.BackupPassphraseRequiredException
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.AttachmentRepository
import com.example.lifeos.domain.repository.BackupRepository
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.ExpenseRepository
import com.example.lifeos.domain.repository.GoalRepository
import com.example.lifeos.domain.repository.HabitRepository
import com.example.lifeos.domain.repository.JournalRepository
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.PlaceRepository
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.SharedListRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.notification.TaskAlarmScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONObject

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: TaskDatabase,
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    private val habitRepository: HabitRepository,
    private val personRepository: PersonRepository,
    private val assetRepository: AssetRepository,
    private val sharedListRepository: SharedListRepository,
    private val projectRepository: ProjectRepository,
    private val placeRepository: PlaceRepository,
    private val goalRepository: GoalRepository,
    private val journalRepository: JournalRepository,
    private val attachmentRepository: AttachmentRepository,
    private val expenseRepository: ExpenseRepository,
    private val alarmScheduler: TaskAlarmScheduler,
) : BackupRepository {

    override suspend fun exportToUri(uriString: String) {
        val uri = uriString.toUri()
        val json = createBackupJson()
        context.contentResolver.openOutputStream(uri)?.use { output ->
            output.write(json.toByteArray(Charsets.UTF_8))
        } ?: error("Yedek dosyası yazılamadı")
    }

    override suspend fun exportEncryptedToUri(uriString: String, passphrase: CharArray) {
        val uri = uriString.toUri()
        try {
            val plain = createBackupJson()
            val encrypted = BackupEnvelope.encryptDocument(plain, passphrase)
            context.contentResolver.openOutputStream(uri)?.use { output ->
                output.write(encrypted.toByteArray(Charsets.UTF_8))
            } ?: error("Yedek dosyası yazılamadı")
        } finally {
            passphrase.fill('\u0000')
        }
    }

    override suspend fun exportIcsToUri(uriString: String) {
        val uri = uriString.toUri()
        val ics = IcsExporter.export(taskRepository.getAllTasks())
        context.contentResolver.openOutputStream(uri)?.use { output ->
            output.write(ics.toByteArray(Charsets.UTF_8))
        } ?: error("ICS dosyası yazılamadı")
    }

    override suspend fun importIcsFromUri(uriString: String, defaultCategoryId: Long): Int {
        val uri = uriString.toUri()
        val ics = context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("ICS dosyası okunamadı")
        val events = IcsImporter.parse(ics)
        var imported = 0
        events.forEach { event ->
            taskRepository.insertTask(
                Task(
                    title = event.title,
                    description = event.description,
                    date = event.date,
                    notificationTime = event.time,
                    hasNotification = true,
                    categoryId = defaultCategoryId,
                    kind = LifeItemKind.EVENT,
                    estimatedMinutes = 60,
                ),
            )
            imported += 1
        }
        return imported
    }

    override suspend fun createSnapshotJson(): String = createBackupJson()

    override suspend fun restoreSnapshotJson(json: String): Int = restoreFromJson(json)

    override suspend fun importFromUri(uriString: String, passphrase: CharArray?): Int {
        val uri = uriString.toUri()
        val raw = context.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes().toString(Charsets.UTF_8)
        } ?: error("Yedek dosyası okunamadı")
        return try {
            val json = if (BackupEnvelope.isEncryptedDocument(raw)) {
                val secret = passphrase
                    ?: throw BackupPassphraseRequiredException()
                BackupEnvelope.decryptDocument(raw, secret)
            } else {
                raw
            }
            restoreFromJson(json)
        } finally {
            passphrase?.fill('\u0000')
        }
    }

    suspend fun createBackupJson(): String {
        val categories = categoryRepository.getAllCategoriesSync()
        val people = personRepository.getAllPeople()
        val assets = assetRepository.getAllAssets()
        val sharedLists = sharedListRepository.getAllSharedLists()
        val projects = projectRepository.getAllProjects()
        val places = placeRepository.getAllPlaces()
        val goals = goalRepository.getAllGoals()
        val journalEntries = journalRepository.getAllEntries()
        val attachments = attachmentRepository.getAllAttachments()
        val expenseLogs = expenseRepository.getAllLogs()
        val tasks = taskRepository.getAllTasks()
        val habitLogs = habitRepository.getAllCompletions()
        val root = JSONObject()
            .put("version", BackupFormats.VERSION)
            .put("exportedAt", System.currentTimeMillis())
            .put("categories", BackupCatalogJson.categoriesToJson(categories))
            .put("people", BackupCatalogJson.peopleToJson(people))
            .put("assets", BackupCatalogJson.assetsToJson(assets))
            .put("sharedLists", BackupCatalogJson.sharedListsToJson(sharedLists))
            .put("projects", BackupCatalogJson.projectsToJson(projects))
            .put("places", BackupCatalogJson.placesToJson(places))
            .put("goals", BackupCatalogJson.goalsToJson(goals))
            .put("journalEntries", BackupRecordJson.journalEntriesToJson(journalEntries))
            .put(
                "attachments",
                BackupRecordJson.attachmentsToJson(attachments) { path ->
                    attachmentRepository.readBytes(path)
                },
            )
            .put("tasks", BackupTaskJson.tasksToJson(tasks))
            .put("habitLogs", BackupRecordJson.habitLogsToJson(habitLogs))
            .put("expenseLogs", BackupRecordJson.expenseLogsToJson(expenseLogs))
        return root.toString(2)
    }

    suspend fun restoreFromJson(json: String): Int {
        val root = JSONObject(json)
        val version = root.optInt("version", 1)
        require(version <= BackupFormats.VERSION) { "Desteklenmeyen yedek sürümü: $version" }

        val categories = BackupCatalogJson.categoriesFrom(root.getJSONArray("categories"))
        val people = BackupCatalogJson.peopleFrom(root.optJSONArray("people"))
        val assets = BackupCatalogJson.assetsFrom(root.optJSONArray("assets"))
        val sharedLists = BackupCatalogJson.sharedListsFrom(root.optJSONArray("sharedLists"))
        val projects = BackupCatalogJson.projectsFrom(root.optJSONArray("projects"))
        val places = BackupCatalogJson.placesFrom(root.optJSONArray("places"))
        val goals = BackupCatalogJson.goalsFrom(root.optJSONArray("goals"))
        val journalEntries = BackupRecordJson.journalEntriesFrom(root.optJSONArray("journalEntries"))
        val attachmentPayloads = BackupRecordJson.attachmentsFrom(root.optJSONArray("attachments"))
        val expenseLogs = BackupRecordJson.expenseLogsFrom(root.optJSONArray("expenseLogs"))
        val tasks = BackupTaskJson.tasksFrom(root.getJSONArray("tasks"))
        val habitLogs = BackupRecordJson.habitLogsFrom(root.optJSONArray("habitLogs"))

        val existing = taskRepository.getSchedulableTasks(LocalDate.now().minusYears(1))
        alarmScheduler.cancelNotifications(existing.map(Task::id))

        attachmentRepository.getAllAttachments().forEach {
            attachmentRepository.deleteFile(it.relativePath)
        }
        attachmentPayloads.forEach { payload ->
            payload.contentBytes?.let { bytes ->
                attachmentRepository.writeBytesAtRelativePath(payload.attachment.relativePath, bytes)
            }
        }

        database.withTransaction {
            categoryRepository.replaceAllCategories(categories)
            personRepository.replaceAllPeople(people)
            assetRepository.replaceAllAssets(assets)
            sharedListRepository.replaceAllSharedLists(sharedLists)
            projectRepository.replaceAllProjects(projects)
            placeRepository.replaceAllPlaces(places)
            taskRepository.replaceAllTasks(tasks)
            habitRepository.replaceAllCompletions(habitLogs)
            goalRepository.replaceAllGoals(goals)
            journalRepository.replaceAllEntries(journalEntries)
            expenseRepository.replaceAllLogs(expenseLogs)
            attachmentRepository.replaceAllAttachments(
                attachmentPayloads.map { it.attachment },
            )
        }

        alarmScheduler.rescheduleTasks(
            taskRepository.getSchedulableTasks(LocalDate.now()),
        )

        return tasks.size
    }
}
