package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.attachment.DocumentCrop
import com.example.lifeos.domain.attachment.DocumentImageReader
import com.example.lifeos.domain.attachment.DocumentTextStore
import com.example.lifeos.domain.model.Attachment
import javax.inject.Inject

class ScanDocumentUseCase @Inject constructor(
    private val imageReader: DocumentImageReader,
    private val textStore: DocumentTextStore,
    private val addAttachment: AddAttachmentUseCase,
) {
    suspend fun recognizePage(attachment: Attachment, page: Int): String =
        imageReader.recognizePage(attachment, page)

    suspend fun saveText(attachment: Attachment, page: Int, text: String): Boolean =
        textStore.savePageText(attachment, page, text)

    suspend fun saveCrop(attachment: Attachment, crop: DocumentCrop, displayName: String): Attachment? =
        addAttachment(
            AddAttachmentParams(
                displayName = displayName,
                mimeType = "image/png",
                bytes = imageReader.cropImage(attachment, crop),
                taskId = attachment.taskId,
                personId = attachment.personId,
                assetId = attachment.assetId,
                projectId = attachment.projectId,
            ),
        )
}
