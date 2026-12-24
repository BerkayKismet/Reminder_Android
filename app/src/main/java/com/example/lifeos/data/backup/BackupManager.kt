package com.example.lifeos.data.backup

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import androidx.room.withTransaction
import com.example.lifeos.data.mapper.PersonalRoutineJson
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.domain.IcsExporter
import com.example.lifeos.domain.IcsImporter
import com.example.lifeos.domain.backup.BackupAttachmentContentStatus
import com.example.lifeos.domain.backup.BackupEnvelope
import com.example.lifeos.domain.backup.BackupFormats
import com.example.lifeos.domain.backup.BackupPassphraseRequiredException
import com.example.lifeos.domain.backup.BackupRestorePreview
import com.example.lifeos.domain.backup.PreparedBackup
import com.example.lifeos.domain.backup.VersionedBackupCopy
import com.example.lifeos.domain.backup.VersionedBackupRules
import com.example.lifeos.domain.backup.IcsImportPreview
import com.example.lifeos.domain.backup.IcsImportResult
import com.example.lifeos.domain.backup.previewIcsImport
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.AttachmentRepository
import com.example.lifeos.domain.repository.BackupRepository
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.DeviceReadinessRepository
import com.example.lifeos.domain.repository.ExpenseRepository
import com.example.lifeos.domain.repository.GoalRepository
import com.example.lifeos.domain.repository.HabitRepository
import com.example.lifeos.domain.repository.PersonalRoutineRepository
import com.example.lifeos.domain.repository.JournalRepository
import com.example.lifeos.domain.repository.NotebookRepository
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.PlaceRepository
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.SharedListRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.usecase.ApplyIcsImportUseCase
import com.example.lifeos.notification.TaskAlarmScheduler
import com.example.lifeos.notification.TaskNotificationCoordinator
import com.example.lifeos.widget.WidgetRefresher
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: TaskDatabase,
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    private val habitRepository: HabitRepository,
    private val personalRoutineRepository: PersonalRoutineRepository,
    private val personRepository: PersonRepository,
    private val assetRepository: AssetRepository,
    private val sharedListRepository: SharedListRepository,
    private val projectRepository: ProjectRepository,
    private val placeRepository: PlaceRepository,
    private val goalRepository: GoalRepository,
    private val journalRepository: JournalRepository,
    private val notebookRepository: NotebookRepository,
    private val attachmentRepository: AttachmentRepository,
    private val expenseRepository: ExpenseRepository,
    private val alarmScheduler: TaskAlarmScheduler,
    private val applyIcsImport: ApplyIcsImportUseCase,
    private val notificationCoordinator: TaskNotificationCoordinator,
    private val widgetRefresher: WidgetRefresher,
    private val deviceReadinessRepository: DeviceReadinessRepository,
) : BackupRepository {

    private val snapshotMutex = Mutex()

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

    override suspend fun prepareIcsImport(uriString: String): IcsImportPreview =
        withContext(Dispatchers.IO) {
            val ics = context.contentResolver.openInputStream(uriString.toUri())?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("ICS dosyası okunamadı")
            previewIcsImport(IcsImporter.parse(ics), taskRepository.getAllTasks())
        }

    override suspend fun confirmIcsImport(
        preview: IcsImportPreview,
        defaultCategoryId: Long,
    ): IcsImportResult = withContext(Dispatchers.IO) {
        val result = applyIcsImport(preview, defaultCategoryId)
        if (result is IcsImportResult.Applied && result.tasks.isNotEmpty()) {
            withContext(NonCancellable) {
                notificationCoordinator.cancelAll(result.tasks.map { it.id })
                notificationCoordinator.scheduleAll(result.tasks.filter { !it.isArchived })
                widgetRefresher.refreshTodayTasks()
            }
        }
        result
    }

    override suspend fun createSnapshotJson(): String = createBackupJson()

    override suspend fun restoreSnapshotJson(json: String): Int = restoreFromJson(json)

    override suspend fun listVersionedBackups(folderUriString: String): List<VersionedBackupCopy> =
        withContext(Dispatchers.IO) {
            val tree = openBackupTree(folderUriString)
            val copies = tree.listFiles().mapNotNull { file ->
                val name = file.name ?: return@mapNotNull null
                if (!VersionedBackupRules.isVersionedBackupFileName(name)) return@mapNotNull null
                val fromName = VersionedBackupRules.parseEpochMillisFromFileName(name)
                val modified = file.lastModified().takeIf { it > 0L }
                VersionedBackupCopy(
                    fileName = name,
                    uriString = file.uri.toString(),
                    createdAtEpochMillis = fromName ?: modified ?: 0L,
                )
            }
            VersionedBackupRules.sortNewestFirst(copies)
        }

    override suspend fun exportVerifiedVersionedEncrypted(
        folderUriString: String,
        passphrase: CharArray,
        nowEpochMillis: Long,
    ): VersionedBackupCopy = withContext(Dispatchers.IO) {
        try {
            val tree = openBackupTree(folderUriString)
            if (!tree.canWrite()) error("Yedek klasörüne yazılamıyor")
            val existing = listVersionedBackups(folderUriString)
            val existingUris = existing.map { it.uriString }.toSet()
            val fileName = VersionedBackupRules.fileNameFor(nowEpochMillis)
            val plain = createBackupJson()
            val encrypted = BackupEnvelope.encryptDocument(plain, passphrase)
            val bytes = encrypted.toByteArray(Charsets.UTF_8)

            val result = VersionedBackupRules.commitIfVerified(
                createAndWrite = {
                    val existingFile = tree.findFile(fileName)
                    if (existingFile != null) {
                        error("Aynı saniyede başka bir kopya var; tekrar deneyin")
                    }
                    val created = tree.createFile(BackupFormats.MIME_TYPE, fileName)
                        ?: error("Yedek dosyası oluşturulamadı")
                    context.contentResolver.openOutputStream(created.uri, "wt")?.use { output ->
                        output.write(bytes)
                    } ?: run {
                        created.delete()
                        error("Yedek dosyası yazılamadı")
                    }
                    VersionedBackupCopy(
                        fileName = fileName,
                        uriString = created.uri.toString(),
                        createdAtEpochMillis = nowEpochMillis,
                    )
                },
                readBack = { copy ->
                    context.contentResolver.openInputStream(copy.uriString.toUri())?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Yazılan yedek okunamadı")
                },
                verify = { raw -> VersionedBackupRules.verifyEncryptedCopy(raw, passphrase) },
                deleteNew = { copy ->
                    DocumentFile.fromSingleUri(context, copy.uriString.toUri())?.delete()
                },
                existingUriStrings = existingUris,
                uriOf = { it.uriString },
            )
            result.getOrElse { error -> throw error }
        } finally {
            passphrase.fill('\u0000')
        }
    }

    override fun takeVersionedBackupFolderPermission(folderUriString: String) {
        val uri = folderUriString.toUri()
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        context.contentResolver.takePersistableUriPermission(uri, flags)
    }

    private fun openBackupTree(folderUriString: String): DocumentFile {
        val tree = DocumentFile.fromTreeUri(context, folderUriString.toUri())
            ?: error("Yedek klasörü açılamadı")
        if (!tree.isDirectory) error("Yedek klasörü geçersiz")
        return tree
    }

    override suspend fun prepareRestore(
        uriString: String,
        passphrase: CharArray?,
    ): PreparedBackup = try {
        withContext(Dispatchers.IO) {
            val raw = context.contentResolver.openInputStream(uriString.toUri())?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Yedek dosyası okunamadı")
            val json = if (BackupEnvelope.isEncryptedDocument(raw)) {
                val secret = passphrase ?: throw BackupPassphraseRequiredException()
                BackupEnvelope.decryptDocument(raw, secret)
            } else {
                raw
            }
            PreparedBackup(BackupSnapshot(JSONObject(json)).preview, json)
        }
    } finally {
        passphrase?.fill('\u0000')
    }

    suspend fun createBackupJson(): String = snapshotMutex.withLock {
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
        val (notebooks, tasks, noteLinks) = database.withTransaction {
            Triple(notebookRepository.getNotebooks(), taskRepository.getAllTasks(), database.noteLinkDao().getAll())
        }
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
            .put("notebooks", BackupNotebookJson.encode(notebooks))
            .put("noteLinks", BackupNoteLinkJson.encode(noteLinks))
            .put("habitLogs", BackupRecordJson.habitLogsToJson(habitLogs))
            .put("expenseLogs", BackupRecordJson.expenseLogsToJson(expenseLogs))
            .put("personalRoutines", PersonalRoutineJson.encodeAll(personalRoutineRepository.getAll()))
        root.toString(2)
    }

    suspend fun restoreFromJson(json: String): Int = snapshotMutex.withLock {
        val snapshot = withContext(Dispatchers.Default) { BackupSnapshot(JSONObject(json)) }

        val today = LocalDate.now()
        var previousTaskIds = emptyList<Long>()
        restoreAttachmentFiles(
            payloads = snapshot.attachmentPayloads,
            writeBytes = attachmentRepository::writeBytesAtRelativePath,
            deleteFile = ::deleteRestoredAttachmentFile,
        ) { attachments ->
            database.withTransaction {
                previousTaskIds = (
                    taskRepository.getSchedulableTasks(today.minusYears(1)) +
                        taskRepository.getSchedulableContextReminders().filter {
                            it.contextReminderPolicy.locationFallbackAt != null
                        }
                    ).map(Task::id)
                val previousPaths = attachmentRepository.getAllAttachments().map { it.relativePath }
                categoryRepository.replaceAllCategories(snapshot.categories)
                personRepository.replaceAllPeople(snapshot.people)
                assetRepository.replaceAllAssets(snapshot.assets)
                sharedListRepository.replaceAllSharedLists(snapshot.sharedLists)
                projectRepository.replaceAllProjects(snapshot.projects)
                placeRepository.replaceAllPlaces(snapshot.places)
                notebookRepository.replaceNotebooks(snapshot.notebooks)
                taskRepository.replaceAllTasks(snapshot.tasks)
                snapshot.noteLinks.forEach { database.noteLinkDao().insert(it) }
                habitRepository.replaceAllCompletions(snapshot.habitLogs)
                goalRepository.replaceAllGoals(snapshot.goals)
                journalRepository.replaceAllEntries(snapshot.journalEntries)
                expenseRepository.replaceAllLogs(snapshot.expenseLogs)
                personalRoutineRepository.replaceAll(snapshot.personalRoutines)
                attachmentRepository.replaceAllAttachments(attachments)
                previousPaths
            }
        }

        withContext(NonCancellable) {
            deviceReadinessRepository.setCheckPending(true)
            alarmScheduler.clearAfterRestore(previousTaskIds)
            alarmScheduler.rescheduleTasks(taskRepository.getSchedulableTasks(today.minusDays(2)))
            alarmScheduler.rescheduleLocationFallbacks(taskRepository.getSchedulableContextReminders())
        }

        snapshot.tasks.size
    }

    internal class BackupSnapshot(root: JSONObject) {
        val version: Int = root.optInt("version", 1).also { version ->
            require(version in 1..BackupFormats.VERSION) { "Desteklenmeyen yedek sürümü: $version" }
        }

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
        val notebooks = BackupNotebookJson.decode(root.optJSONArray("notebooks"))
        private val notebookIds = notebooks.map { it.id }.toSet()
        val tasks = BackupTaskJson.tasksFrom(root.getJSONArray("tasks")).map { task ->
            val isNote = task.kind == LifeItemKind.NOTE
            task.copy(
                notebookId = task.notebookId.takeIf { isNote && it in notebookIds },
                isNotePinned = isNote && task.isNotePinned,
            )
        }
        private val noteIds = tasks.filter { it.kind == LifeItemKind.NOTE }.map { it.id }.toSet()
        val noteLinks = BackupNoteLinkJson.decode(root.optJSONArray("noteLinks"))
            .filter { it.noteId in noteIds }
        val habitLogs = BackupRecordJson.habitLogsFrom(root.optJSONArray("habitLogs"))
        val personalRoutines = PersonalRoutineJson.decodeAll(root.optJSONArray("personalRoutines"))

        val preview = BackupRestorePreview(
            exportedAtEpochMillis = root.optLong("exportedAt", 0L).takeIf { it > 0L },
            version = version,
            taskCount = tasks.size,
            otherRecordCount = categories.size + people.size + assets.size + sharedLists.size +
                projects.size + places.size + goals.size + journalEntries.size +
                expenseLogs.size + habitLogs.size + personalRoutines.size + notebooks.size + noteLinks.size,
            attachmentCount = attachmentPayloads.size,
            attachmentsWithContent = attachmentPayloads.count {
                it.contentStatus == BackupAttachmentContentStatus.PRESENT
            },
            attachmentsMissingContent = attachmentPayloads.count {
                it.contentStatus == BackupAttachmentContentStatus.MISSING
            },
            attachmentsCorruptContent = attachmentPayloads.count {
                it.contentStatus == BackupAttachmentContentStatus.CORRUPT
            },
        )
    }

    private suspend fun deleteRestoredAttachmentFile(relativePath: String) {
        try {
            attachmentRepository.deleteFile(relativePath)
        } catch (exception: Exception) {
            Log.w("BackupManager", "Failed to clean up attachment after restore", exception)
        }
    }
}
