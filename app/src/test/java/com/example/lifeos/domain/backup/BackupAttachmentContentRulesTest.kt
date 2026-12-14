package com.example.lifeos.domain.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class BackupAttachmentContentRulesTest {

    @Test
    fun classify_emptyIsMissing() {
        val result = BackupAttachmentContentRules.classify("  ")
        assertNull(result.bytes)
        assertEquals(BackupAttachmentContentStatus.MISSING, result.status)
    }

    @Test
    fun classify_validBase64IsPresent() {
        val raw = byteArrayOf(9, 8, 7)
        val result = BackupAttachmentContentRules.classify(
            Base64.getEncoder().encodeToString(raw),
        )
        assertEquals(BackupAttachmentContentStatus.PRESENT, result.status)
        assertArrayEquals(raw, result.bytes)
    }

    @Test
    fun classify_invalidBase64IsCorrupt() {
        val result = BackupAttachmentContentRules.classify("!!!not-base64!!!")
        assertNull(result.bytes)
        assertEquals(BackupAttachmentContentStatus.CORRUPT, result.status)
    }

    @Test
    fun preview_flagsIntegrityIssues() {
        val ok = BackupRestorePreview(
            exportedAtEpochMillis = 1L,
            version = BackupFormats.VERSION,
            taskCount = 1,
            otherRecordCount = 0,
            attachmentCount = 1,
            attachmentsWithContent = 1,
        )
        assertFalse(ok.hasAttachmentIntegrityIssues)

        assertTrue(
            ok.copy(
                attachmentsWithContent = 0,
                attachmentsMissingContent = 1,
            ).hasAttachmentIntegrityIssues,
        )
        assertTrue(
            ok.copy(
                attachmentsWithContent = 0,
                attachmentsCorruptContent = 1,
            ).hasAttachmentIntegrityIssues,
        )
    }
}
