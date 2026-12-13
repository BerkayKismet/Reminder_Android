package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.repository.AttachmentRepository
import javax.inject.Inject

class AddAttachmentParams(
    val displayName: String,
    val mimeType: String,
    val bytes: ByteArray,
    val taskId: Long? = null,
    val personId: Long? = null,
    val assetId: Long? = null,
    val projectId: Long? = null,
)

class AddAttachmentUseCase @Inject constructor(
    private val attachmentRepository: AttachmentRepository,
) {
    suspend operator fun invoke(params: AddAttachmentParams): Attachment? {
        val name = params.displayName.trim()
        if (name.isEmpty() || params.bytes.isEmpty()) return null
        val parents = listOfNotNull(
            params.taskId?.takeIf { it > 0 },
            params.personId?.takeIf { it > 0 },
            params.assetId?.takeIf { it > 0 },
            params.projectId?.takeIf { it > 0 },
        )
        if (parents.isEmpty()) return null
        val mime = params.mimeType.trim().ifEmpty { "application/octet-stream" }
        return attachmentRepository.storeBytes(
            displayName = name,
            mimeType = mime,
            bytes = params.bytes,
            taskId = params.taskId?.takeIf { it > 0 },
            personId = params.personId?.takeIf { it > 0 },
            assetId = params.assetId?.takeIf { it > 0 },
            projectId = params.projectId?.takeIf { it > 0 },
        )
    }
}
