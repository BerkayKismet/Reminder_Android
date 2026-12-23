package com.example.lifeos.ui.attachment

import android.content.Context
import android.graphics.pdf.PdfDocument
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.lifeos.R
import com.example.lifeos.data.repository.AttachmentFileStore
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.ui.screens.AddTaskAttachmentsSection
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AttachmentPreviewFlowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun documentTextSearchOpensTheMatchingPdfPage() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bytes = ByteArrayOutputStream().use { output ->
            val pdf = PdfDocument()
            try {
                repeat(2) { index ->
                    val page = pdf.startPage(PdfDocument.PageInfo.Builder(80, 100, index + 1).create())
                    pdf.finishPage(page)
                }
                pdf.writeTo(output)
            } finally {
                pdf.close()
            }
            output.toByteArray()
        }
        val store = AttachmentFileStore(context)
        val file = store.writeNewFile("Belge.pdf", bytes)
        try {
            val attachment = Attachment(
                id = 1,
                displayName = "Belge.pdf",
                relativePath = file.relativePath,
                mimeType = "application/pdf",
                pageTexts = mapOf(1 to "Sözleşme tarihi"),
            )
            compose.setContent { Column { AttachmentRows(listOf(attachment)) } }
            compose.onNodeWithText(context.getString(R.string.document_search))
                .performTextReplacement("sozlesme")
            compose.onNodeWithText(context.getString(R.string.document_search_result, "Belge.pdf", 2))
                .performClick()
            val pageLabel = context.getString(R.string.attachment_preview_page, 2, 2)
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(hasText(pageLabel)).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText(pageLabel).assertIsDisplayed()
        } finally {
            store.delete(file.relativePath)
        }
    }

    @Test
    fun editorKeepsDraftWhenMissingAttachmentPreviewIsClosed() {
        val attachment = Attachment(
            id = 1,
            displayName = "Eksik belge.pdf",
            relativePath = "attachments/${UUID.randomUUID()}.pdf",
            mimeType = "application/pdf",
        )
        compose.setContent {
            var title by remember { mutableStateOf("") }
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Başlık") },
                )
                AddTaskAttachmentsSection(listOf(attachment), { _, _, _ -> }, {})
            }
        }

        compose.onNodeWithText("Başlık").performTextReplacement("Kaydedilmemiş başlık")
        compose.onNodeWithText(attachment.displayName).performClick()
        val missing = "Ek dosyası bulunamadı. Kaydı düzenlemeye devam edebilirsin."
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(hasText(missing)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(missing).assertIsDisplayed()
        val close = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.ok)
        compose.onNodeWithText(close).performClick()
        compose.onNodeWithText("Kaydedilmemiş başlık").assertIsDisplayed()
        compose.onNodeWithText("Kaydedilmemiş başlık").performTextReplacement("Yeni başlık")
        compose.onNodeWithText("Yeni başlık").assertIsDisplayed()
    }
}
