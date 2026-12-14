package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareCaptureRulesTest {

    @Test
    fun isCapturable_requiresTextSubjectOrStream() {
        assertFalse(ShareCaptureRules.isCapturable(ShareCaptureInput()))
        assertFalse(
            ShareCaptureRules.isCapturable(
                ShareCaptureInput(streams = listOf(ShareStreamRef(uri = ""))),
            ),
        )
        assertTrue(ShareCaptureRules.isCapturable(ShareCaptureInput(text = "  not ")))
        assertTrue(ShareCaptureRules.isCapturable(ShareCaptureInput(subject = "Konu")))
        assertTrue(
            ShareCaptureRules.isCapturable(
                ShareCaptureInput(streams = listOf(ShareStreamRef(uri = "content://x"))),
            ),
        )
    }

    @Test
    fun plan_subjectAndText_splitIntoTitleAndDescription() {
        val draft = ShareCaptureRules.plan(
            ShareCaptureInput(
                subject = " Makale ",
                text = "https://example.com/a",
            ),
        )!!
        assertEquals("Makale", draft.title)
        assertEquals("https://example.com/a", draft.description)
        assertTrue(draft.pendingAttachments.isEmpty())
    }

    @Test
    fun plan_multilineText_firstLineTitleRestDescription() {
        val draft = ShareCaptureRules.plan(
            ShareCaptureInput(text = "Başlık satırı\n\nİkinci paragraf\nüçüncü"),
        )!!
        assertEquals("Başlık satırı", draft.title)
        assertEquals("İkinci paragraf\nüçüncü", draft.description)
    }

    @Test
    fun plan_singleLineText_isTitleOnly() {
        val draft = ShareCaptureRules.plan(
            ShareCaptureInput(text = "https://lifeos.app/note"),
        )!!
        assertEquals("https://lifeos.app/note", draft.title)
        assertEquals("", draft.description)
    }

    @Test
    fun plan_fileOnly_usesDisplayNameWithoutExtension() {
        val draft = ShareCaptureRules.plan(
            ShareCaptureInput(
                streams = listOf(
                    ShareStreamRef(
                        uri = "content://docs/1",
                        mimeType = "application/pdf",
                        displayName = "fatura.pdf",
                    ),
                ),
            ),
        )!!
        assertEquals("fatura", draft.title)
        assertEquals(1, draft.pendingAttachments.size)
        assertEquals("content://docs/1", draft.pendingAttachments.first().uri)
    }

    @Test
    fun plan_fileOnlyWithoutName_usesFallbackTitle() {
        val draft = ShareCaptureRules.plan(
            ShareCaptureInput(
                streams = listOf(ShareStreamRef(uri = "content://x")),
            ),
        )!!
        assertEquals(ShareCaptureRules.FALLBACK_FILE_TITLE, draft.title)
    }

    @Test
    fun plan_emptyInput_returnsNull() {
        assertNull(ShareCaptureRules.plan(ShareCaptureInput()))
    }

    @Test
    fun continueWithoutUnreadables_keepsOnlyReadableAndFlagsDrop() {
        val original = ShareCaptureRules.plan(
            ShareCaptureInput(
                text = "not",
                streams = listOf(
                    ShareStreamRef(uri = "content://ok", displayName = "a.txt"),
                    ShareStreamRef(uri = "content://bad", displayName = "b.txt"),
                ),
            ),
        )!!
        val continued = ShareCaptureRules.continueWithoutUnreadables(
            original,
            readableUris = setOf("content://ok"),
        )
        assertEquals(1, continued.pendingAttachments.size)
        assertEquals("content://ok", continued.pendingAttachments.single().uri)
        assertTrue(ShareCaptureRules.hasDroppedAttachments(original, continued))
        assertFalse(ShareCaptureRules.hasDroppedAttachments(original, original))
    }

    @Test
    fun plan_textWithFile_keepsBoth() {
        val draft = ShareCaptureRules.plan(
            ShareCaptureInput(
                text = "Okunacak belge",
                streams = listOf(
                    ShareStreamRef(uri = "content://f", displayName = "doc.pdf"),
                ),
            ),
        )!!
        assertEquals("Okunacak belge", draft.title)
        assertEquals(1, draft.pendingAttachments.size)
    }
}
