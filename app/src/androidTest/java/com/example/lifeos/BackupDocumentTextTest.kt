package com.example.lifeos

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupRecordJson
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.Attachment
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupDocumentTextTest {
    @Test
    fun attachmentBytesAndCorrectedPageTextsRoundTripThroughSnapshot() = runBlocking {
        val attachment = Attachment(
            id = 8,
            displayName = "Belge.pdf",
            relativePath = "attachments/belge.pdf",
            mimeType = "application/pdf",
            taskId = 3,
            pageTexts = mapOf(0 to "İlk sayfa", 2 to "Düzeltilmiş üçüncü sayfa"),
        )
        val content = byteArrayOf(1, 3, 8)
        val json = BackupRecordJson.attachmentsToJson(listOf(attachment)) { content }
        val restored = BackupRecordJson.attachmentsFrom(json).single()
        assertEquals(attachment, restored.attachment.toEntity().toDomain())
        assertArrayEquals(content, restored.contentBytes)
    }

    @Test
    fun oldAttachmentBackupStartsWithNoPageText() {
        val backup = JSONArray(
            """[{"id":8,"displayName":"Belge.pdf","relativePath":"attachments/belge.pdf"}]""",
        )
        val restored = BackupRecordJson.attachmentsFrom(backup).single()
        assertTrue(restored.attachment.pageTexts.isEmpty())
    }
}
