package com.example.lifeos.data.attachment

import androidx.room.withTransaction
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.mapper.DocumentPageTextJson
import com.example.lifeos.domain.attachment.DocumentTextStore
import com.example.lifeos.domain.model.Attachment
import javax.inject.Inject

class RoomDocumentTextStore @Inject constructor(
    private val database: TaskDatabase,
) : DocumentTextStore {
    override suspend fun savePageText(attachment: Attachment, page: Int, text: String): Boolean =
        database.withTransaction {
            require(page >= 0)
            val dao = database.attachmentDao()
            val current = dao.getAttachmentById(attachment.id)
                ?.takeIf { it.relativePath == attachment.relativePath }
                ?: return@withTransaction false
            val pages = DocumentPageTextJson.decodeStored(current.pageTextsJson).toMutableMap()
            if (text.isBlank()) pages.remove(page) else pages[page] = text
            dao.updatePageTexts(attachment.id, DocumentPageTextJson.encodeStored(pages))
            true
        }
}
