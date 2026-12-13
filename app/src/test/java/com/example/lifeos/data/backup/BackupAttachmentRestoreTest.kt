package com.example.lifeos.data.backup

import com.example.lifeos.domain.model.Attachment
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupAttachmentRestoreTest {
    private val previousPath = "attachments/photo.jpg"
    private val previousBytes = byteArrayOf(1)
    private val incomingBytes = byteArrayOf(2)
    private val payload = AttachmentPayload(
        attachment = Attachment(
            id = 4,
            relativePath = previousPath,
            displayName = "photo.jpg",
            mimeType = "image/jpeg",
            taskId = 3,
        ),
        contentBytes = incomingBytes,
    )

    @Test
    fun writeFailureKeepsPreviousFileAndCleansUpPartialWrite() = runBlocking {
        val files = mutableMapOf(previousPath to previousBytes)
        val failure = IOException("Write failed")

        val result = runCatching {
            restoreAttachmentFiles(
                payloads = listOf(payload),
                writeBytes = { path, bytes ->
                    files[path] = bytes
                    throw failure
                },
                deleteFile = { files.remove(it) },
                replaceInDatabase = { error("Database should not be reached") },
            )
        }

        val thrown = result.exceptionOrNull()
        assertEquals(failure.javaClass, thrown?.javaClass)
        assertEquals(failure.message, thrown?.message)
        assertEquals(setOf(previousPath), files.keys)
        assertArrayEquals(previousBytes, files.getValue(previousPath))
    }

    @Test
    fun databaseFailureKeepsPreviousFileAndCleansUpStagedFile() = runBlocking {
        val files = mutableMapOf(previousPath to previousBytes)
        val failure = IllegalStateException("Transaction rolled back")

        val result = runCatching {
            restoreAttachmentFiles(
                payloads = listOf(payload),
                writeBytes = { path, bytes -> files[path] = bytes },
                deleteFile = { files.remove(it) },
            ) { attachments ->
                assertArrayEquals(incomingBytes, files.getValue(attachments.single().relativePath))
                throw failure
            }
        }

        val thrown = result.exceptionOrNull()
        assertEquals(failure.javaClass, thrown?.javaClass)
        assertEquals(failure.message, thrown?.message)
        assertEquals(setOf(previousPath), files.keys)
        assertArrayEquals(previousBytes, files.getValue(previousPath))
    }

    @Test
    fun replacesPreviousFileAfterCommitAndPreservesAttachmentMetadata() = runBlocking {
        val files = mutableMapOf(previousPath to previousBytes)
        lateinit var restored: Attachment

        restoreAttachmentFiles(
            payloads = listOf(payload),
            writeBytes = { path, bytes -> files[path] = bytes },
            deleteFile = { files.remove(it) },
        ) { attachments ->
            restored = attachments.single()
            assertArrayEquals(previousBytes, files.getValue(previousPath))
            assertArrayEquals(incomingBytes, files.getValue(restored.relativePath))
            listOf(previousPath)
        }

        assertNotEquals(previousPath, restored.relativePath)
        assertEquals(payload.attachment, restored.copy(relativePath = previousPath))
        assertNull(files[previousPath])
        assertArrayEquals(incomingBytes, files.getValue(restored.relativePath))
    }
}
