package com.example.lifeos.domain

import com.example.lifeos.domain.attachment.CropPixels
import com.example.lifeos.domain.attachment.DocumentCrop
import com.example.lifeos.domain.attachment.DocumentPageMatch
import com.example.lifeos.domain.attachment.findDocumentPages
import com.example.lifeos.domain.model.Attachment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentToolsTest {
    private val document = Attachment(
        id = 7,
        displayName = "Belge.pdf",
        relativePath = "attachments/belge.pdf",
        mimeType = "application/pdf",
        pageTexts = mapOf(0 to "Giriş", 2 to "ÇAĞRI tarihi"),
    )

    @Test
    fun correctedTextFindsTheExactPageWithTurkishFolding() {
        assertEquals(
            listOf(DocumentPageMatch(7, "Belge.pdf", 2)),
            findDocumentPages(listOf(document), "cagri"),
        )
        val corrected = document.copy(pageTexts = mapOf(2 to "Toplantı tarihi"))
        assertTrue(findDocumentPages(listOf(corrected), "cagri").isEmpty())
        assertEquals(2, findDocumentPages(listOf(corrected), "toplanti").single().page)
    }

    @Test
    fun pageTextIsExcludedFromGlobalSearch() {
        assertTrue(
            GlobalSearchMatcher.searchAll(
                query = "cagri",
                tasks = emptyList(),
                people = emptyList(),
                assets = emptyList(),
                projects = emptyList(),
                categories = emptyList(),
                attachments = listOf(document),
            ).isEmpty(),
        )
    }

    @Test
    fun cropBoundsFollowTheSelectedImageRegion() {
        assertEquals(CropPixels(20, 10, 60, 20), DocumentCrop(.2f, .25f, .8f, .75f).pixels(100, 40))
        assertEquals(CropPixels(0, 0, 1, 1), DocumentCrop(.95f, .95f).pixels(1, 1))
    }
}
