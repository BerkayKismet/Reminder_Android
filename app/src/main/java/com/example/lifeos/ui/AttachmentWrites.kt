package com.example.lifeos.ui

import com.example.lifeos.domain.attachment.ContentAttachmentReader
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.repository.AttachmentRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.ShareCaptureInput
import com.example.lifeos.domain.ShareCaptureRules
import com.example.lifeos.domain.StagedShareAttachment
import com.example.lifeos.domain.usecase.AddAttachmentParams
import com.example.lifeos.domain.usecase.AddAttachmentUseCase
import javax.inject.Inject

/** Ek, sesli not ve paylaşımdan gelen dosya işlemleri. */
class AttachmentWrites @Inject constructor(
    private val taskRepository: TaskRepository,
    private val addAttachmentUseCase: AddAttachmentUseCase,
    private val attachmentRepository: AttachmentRepository,
    private val contentAttachmentReader: ContentAttachmentReader,
) {
    /**
     * Paylaşım URI'larını hemen okur (geçici izin kaybolmadan).
     * Okunamayanlar düşer; metin/başlıkla devam edilir.
     */
    suspend fun stageIncomingShare(input: ShareCaptureInput): ShareCaptureStageResult? {
        val planned = ShareCaptureRules.plan(input) ?: return null
        val staged = mutableListOf<StagedShareAttachment>()
        val readableUris = mutableSetOf<String>()
        for (stream in planned.pendingAttachments) {
            val read = contentAttachmentReader.read(
                uri = stream.uri,
                mimeType = stream.mimeType,
                displayName = stream.displayName,
            )
            if (read == null) continue
            readableUris += stream.uri
            staged += StagedShareAttachment(
                displayName = read.displayName,
                mimeType = read.mimeType,
                bytes = read.bytes,
            )
        }
        val continued = ShareCaptureRules.continueWithoutUnreadables(planned, readableUris)
        return ShareCaptureStageResult(
            draft = ShareCaptureEditorDraft(
                title = continued.title,
                description = continued.description,
                stagedAttachments = staged,
            ),
            droppedUnreadable = ShareCaptureRules.hasDroppedAttachments(planned, continued),
        )
    }

    suspend fun addAttachment(action: TaskUserAction.AddAttachmentFromUri): TaskWriteOutcome {
        return runCatching {
            val read = contentAttachmentReader.read(
                uri = action.uri.toString(),
                mimeType = action.mimeType,
                displayName = action.displayName,
            ) ?: return@runCatching null
            addAttachmentUseCase(
                AddAttachmentParams(
                    displayName = read.displayName,
                    mimeType = read.mimeType,
                    bytes = read.bytes,
                    taskId = action.taskId,
                    personId = action.personId,
                    assetId = action.assetId,
                    projectId = action.projectId,
                ),
            )
        }.fold(
            onSuccess = { attachment ->
                if (attachment != null) {
                    TaskWriteOutcome(message = TaskUserMessage.AttachmentAdded)
                } else {
                    TaskWriteOutcome(message = TaskUserMessage.AttachmentAddFailed)
                }
            },
        ) { TaskWriteOutcome(message = TaskUserMessage.AttachmentAddFailed) }
    }

    suspend fun saveVoiceNote(taskId: Long, displayName: String, bytes: ByteArray): Boolean {
        val task = taskRepository.getTaskById(taskId)
        if (task?.kind != LifeItemKind.NOTE || task.deletedAt != null) return false
        return addAttachmentUseCase(
            AddAttachmentParams(
                displayName = displayName,
                mimeType = "audio/mp4",
                bytes = bytes,
                taskId = taskId,
            ),
        ) != null
    }

    suspend fun deleteAttachment(attachmentId: Long): TaskWriteOutcome {
        val attachment = attachmentRepository.getAttachmentById(attachmentId)
            ?: return TaskWriteOutcome()
        attachmentRepository.deleteAttachment(attachment)
        return TaskWriteOutcome()
    }
}
