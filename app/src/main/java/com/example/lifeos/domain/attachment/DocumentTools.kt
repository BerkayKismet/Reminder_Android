package com.example.lifeos.domain.attachment

import com.example.lifeos.domain.SearchTextRules
import com.example.lifeos.domain.model.Attachment
import kotlin.math.ceil
import kotlin.math.floor

data class DocumentCrop(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
) {
    fun pixels(width: Int, height: Int): CropPixels {
        require(left in 0f..<right && right <= 1f && top in 0f..<bottom && bottom <= 1f)
        require(width > 0 && height > 0)
        val x = floor(left * width).toInt().coerceIn(0, width - 1)
        val y = floor(top * height).toInt().coerceIn(0, height - 1)
        return CropPixels(
            x,
            y,
            ceil(right * width).toInt().coerceIn(x + 1, width) - x,
            ceil(bottom * height).toInt().coerceIn(y + 1, height) - y,
        )
    }
}

data class CropPixels(val x: Int, val y: Int, val width: Int, val height: Int)

interface DocumentImageReader {
    suspend fun recognizePage(attachment: Attachment, page: Int): String
    suspend fun cropImage(attachment: Attachment, crop: DocumentCrop): ByteArray
}

interface DocumentTextStore {
    suspend fun savePageText(attachment: Attachment, page: Int, text: String): Boolean
}

data class DocumentPageMatch(val attachmentId: Long, val displayName: String, val page: Int)

fun findDocumentPages(attachments: List<Attachment>, query: String): List<DocumentPageMatch> {
    if (query.isBlank()) return emptyList()
    return attachments.flatMap { attachment ->
        attachment.pageTexts.toSortedMap().mapNotNull { (page, text) ->
            if (SearchTextRules.contains(text, query)) {
                DocumentPageMatch(attachment.id, attachment.displayName, page)
            } else {
                null
            }
        }
    }
}
