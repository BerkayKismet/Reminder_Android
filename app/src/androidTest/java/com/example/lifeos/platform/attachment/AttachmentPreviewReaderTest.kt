package com.example.lifeos.platform.attachment

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.repository.AttachmentFileStore
import com.example.lifeos.domain.model.Attachment
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AttachmentPreviewReaderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val store = AttachmentFileStore(context)
    private val reader = AttachmentPreviewReader(context)

    @Test
    fun imageWithLegacyGenericMimePreviewsFromLocalCopy() = runBlocking {
        val image = Bitmap.createBitmap(24, 16, Bitmap.Config.ARGB_8888)
        val bytes = ByteArrayOutputStream().also {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
            image.recycle()
        }.toByteArray()
        withAttachment("Fotoğraf.PNG", "application/octet-stream", bytes) {
            val page = reader.load(it, 0) as AttachmentPreview.Page
            assertEquals(24, page.bitmap.width)
            assertEquals(16, page.bitmap.height)
        }
    }

    @Test
    fun pdfCanRenderSeparatePages() = runBlocking {
        val bytes = ByteArrayOutputStream().use { output ->
            val document = PdfDocument()
            try {
                listOf(Color.RED, Color.BLUE).forEachIndexed { index, color ->
                    val page = document.startPage(PdfDocument.PageInfo.Builder(80, 100, index + 1).create())
                    page.canvas.drawColor(color)
                    document.finishPage(page)
                }
                document.writeTo(output)
            } finally {
                document.close()
            }
            output.toByteArray()
        }
        withAttachment("Belge.pdf", "application/pdf", bytes) {
            val first = reader.load(it, 0) as AttachmentPreview.Page
            val second = reader.load(it, 1) as AttachmentPreview.Page
            assertEquals(2, first.pageCount)
            assertEquals(Color.RED, first.bitmap.getPixel(40, 40))
            assertEquals(Color.BLUE, second.bitmap.getPixel(40, 40))
        }
    }

    @Test
    fun unsupportedFileUsesReadOnlyContentUriAndMissingFileCannotBeOpened() = runBlocking {
        val bytes = "Ek içeriği".encodeToByteArray()
        withAttachment("Bilgi.txt", "text/plain", bytes) {
            assertEquals(AttachmentPreview.External, reader.load(it, 0))
            val intent = requireNotNull(reader.externalViewIntent(it))
            assertEquals(Intent.ACTION_VIEW, intent.action)
            assertEquals("text/plain", intent.type)
            assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, intent.flags)
            val uri = requireNotNull(intent.data)
            assertEquals("content", uri.scheme)
            assertEquals("Ek içeriği", context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { stream ->
                stream.readText()
            })

            store.delete(it.relativePath)
            assertEquals(AttachmentPreview.Missing, reader.load(it, 0))
            assertNull(reader.externalViewIntent(it))
        }
    }

    private suspend fun withAttachment(
        name: String,
        mime: String,
        bytes: ByteArray,
        verify: suspend (Attachment) -> Unit,
    ) {
        val file = store.writeNewFile(name, bytes)
        try {
            verify(Attachment(displayName = name, relativePath = file.relativePath, mimeType = mime))
        } finally {
            store.delete(file.relativePath)
        }
    }
}
