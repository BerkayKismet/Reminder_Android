package com.example.lifeos.data.backup

import android.util.Log
import androidx.room.withTransaction
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.domain.backup.BackupRecoveryPlanner
import com.example.lifeos.domain.backup.RecoverableRecord
import com.example.lifeos.domain.backup.RecoveryAttachment
import com.example.lifeos.domain.backup.RecoveryConflictPolicy
import com.example.lifeos.domain.backup.RecoveryData
import com.example.lifeos.domain.backup.RecoveryPreview
import com.example.lifeos.domain.backup.RecoveryRecordKey
import com.example.lifeos.domain.backup.RecoveryResult
import com.example.lifeos.domain.repository.AttachmentRepository
import com.example.lifeos.domain.repository.BackupRecoveryRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.notification.TaskAlarmScheduler
import com.example.lifeos.widget.WidgetRefresher
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.json.JSONObject

@Singleton
class DefaultBackupRecoveryRepository @Inject constructor(
    private val database: TaskDatabase,
    private val taskRepository: TaskRepository,
    private val attachmentRepository: AttachmentRepository,
    private val alarmScheduler: TaskAlarmScheduler,
    private val widgetRefresher: WidgetRefresher,
) : BackupRecoveryRepository {

    override suspend fun listRecords(snapshotJson: String): List<RecoverableRecord> =
        withContext(Dispatchers.Default) {
            BackupRecoveryPlanner.records(parse(snapshotJson).toRecoveryData())
        }

    override suspend fun previewRecovery(
        snapshotJson: String,
        selection: Set<RecoveryRecordKey>,
    ): RecoveryPreview = withContext(Dispatchers.Default) {
        val local = database.withTransaction { database.readRecoveryData() }
        BackupRecoveryPlanner.preview(parse(snapshotJson).toRecoveryData(), local, selection)
    }

    override suspend fun recover(
        snapshotJson: String,
        preview: RecoveryPreview,
        policy: RecoveryConflictPolicy,
    ): RecoveryResult = withContext(Dispatchers.Default) {
        val snapshot = parse(snapshotJson)
        val backup = snapshot.toRecoveryData()
        val selection = preview.selection
        val staged = BackupRecoveryPlanner.plan(
            backup,
            database.withTransaction { database.readRecoveryData() },
            selection,
            policy,
        )
        val stagedSources = staged.attachments.map { it.sourceIndex }
        var changedPreview: RecoveryPreview? = null
        var addedTaskIds = emptySet<Long>()
        try {
            restoreAttachmentFiles(
                payloads = staged.attachments.map {
                    AttachmentPayload(it.attachment, snapshot.attachmentPayloads[it.sourceIndex].contentBytes)
                },
                writeBytes = attachmentRepository::writeBytesAtRelativePath,
                deleteFile = ::deleteStagedFile,
            ) { files ->
                database.withTransaction {
                    val local = database.readRecoveryData()
                    val currentPreview = BackupRecoveryPlanner.preview(backup, local, selection)
                    val plan = BackupRecoveryPlanner.plan(backup, local, selection, policy)
                    if (currentPreview != preview || plan.attachments.map { it.sourceIndex } != stagedSources) {
                        changedPreview = currentPreview
                        error("Kayıtlar önizlemeden sonra değişti")
                    }
                    database.insertRecovered(
                        plan,
                        plan.attachments.mapIndexed { index, item ->
                            item.attachment.copy(relativePath = files[index].relativePath)
                        },
                    )
                    addedTaskIds = plan.tasks.map { it.id }.toSet()
                }
                emptyList()
            }
        } catch (failure: IllegalStateException) {
            val current = changedPreview ?: throw failure
            return@withContext RecoveryResult.ReviewAgain(current)
        }
        withContext(NonCancellable) { refreshPlatform(addedTaskIds) }
        RecoveryResult.Applied(preview.outcome(policy))
    }

    /** Kayıtlar yazıldıktan sonraki hata, kurtarmayı başarısız göstermemeli. */
    private suspend fun refreshPlatform(taskIds: Set<Long>) {
        if (taskIds.isEmpty()) return
        try {
            alarmScheduler.cancelNotifications(taskIds)
            alarmScheduler.rescheduleTasks(
                taskRepository.getSchedulableTasks(LocalDate.now().minusDays(2)).filter { it.id in taskIds },
            )
            alarmScheduler.rescheduleLocationFallbacks(
                taskRepository.getSchedulableContextReminders().filter { it.id in taskIds },
            )
            widgetRefresher.refreshTodayTasks()
        } catch (exception: Exception) {
            Log.w("BackupRecovery", "Failed to refresh reminders after recovery", exception)
        }
    }

    private suspend fun deleteStagedFile(relativePath: String) {
        try {
            attachmentRepository.deleteFile(relativePath)
        } catch (exception: Exception) {
            Log.w("BackupRecovery", "Failed to clean up staged attachment", exception)
        }
    }

    private fun parse(json: String) = BackupManager.BackupSnapshot(JSONObject(json))

    private fun BackupManager.BackupSnapshot.toRecoveryData() = RecoveryData(
        categories = categories,
        notebooks = notebooks,
        people = people,
        assets = assets,
        projects = projects,
        tasks = tasks,
        habitLogs = habitLogs,
        noteLinks = noteLinks.map { it.toDomain() },
        attachments = attachmentPayloads.map { RecoveryAttachment(it.attachment, it.contentBytes != null) },
    )
}
