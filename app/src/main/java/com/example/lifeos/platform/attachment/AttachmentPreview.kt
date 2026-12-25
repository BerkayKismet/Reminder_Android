package com.example.lifeos.platform.attachment

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import com.example.lifeos.data.repository.AttachmentFileStore
import com.example.lifeos.domain.model.Attachment
import java.io.File
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AttachmentFileProvider : FileProvider()

internal sealed interface AttachmentPreview {
    data class Page(val bitmap: Bitmap, val pageCount: Int = 1, val isImage: Boolean = false) : AttachmentPreview
    data object External : AttachmentPreview
    data object Missing : AttachmentPreview
    data object Unreadable : AttachmentPreview
}

internal class AttachmentPreviewReader(private val context: Context) {
    suspend fun load(attachment: Attachment, pageIndex: Int): AttachmentPreview =
        withContext(Dispatchers.IO) {
            try {
                val file = resolveFile(attachment) ?: return@withContext AttachmentPreview.Missing
                val mime = mimeType(attachment)
                when {
                    mime == "application/pdf" -> renderPdf(file, pageIndex)
                    mime.startsWith("image/") -> renderImage(file)
                    else -> AttachmentPreview.External
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: IOException) {
                AttachmentPreview.Unreadable
            } catch (_: RuntimeException) {
                AttachmentPreview.Unreadable
            }
        }

    suspend fun externalViewIntent(attachment: Attachment): Intent? = withContext(Dispatchers.IO) {
        val file = resolveFile(attachment) ?: return@withContext null
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.attachments",
            file,
            attachment.displayName,
        )
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mimeType(attachment))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    private fun resolveFile(attachment: Attachment): File? {
        val path = attachment.relativePath
        if (!AttachmentFileStore.isSafeRelativePath(path)) return null
        val root = File(context.filesDir, AttachmentFileStore.ATTACHMENTS_DIR).canonicalFile
        val file = File(context.filesDir, path).canonicalFile
        return file.takeIf { it.toPath().startsWith(root.toPath()) && it.isFile }
    }

    private fun mimeType(attachment: Attachment): String {
        val stored = attachment.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
        if (stored.isNotEmpty() && stored != BINARY_MIME) return stored
        val extension = attachment.displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: BINARY_MIME
    }

    private fun renderImage(file: File): AttachmentPreview.Page {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            val (width, height) = previewSize(info.size.width, info.size.height)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSize(width, height)
        }
        return AttachmentPreview.Page(bitmap, isImage = true)
    }

    private fun renderPdf(file: File, pageIndex: Int): AttachmentPreview {
        val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = try {
            PdfRenderer(descriptor)
        } catch (failure: Exception) {
            descriptor.close()
            throw failure
        }
        return renderer.use {
            if (pageIndex !in 0 until it.pageCount) return AttachmentPreview.Unreadable
            it.openPage(pageIndex).use { page ->
                val (width, height) = previewSize(page.width, page.height, upscale = true)
                val bitmap = createBitmap(width, height).apply {
                    eraseColor(Color.WHITE)
                }
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                AttachmentPreview.Page(bitmap, it.pageCount)
            }
        }
    }

    private fun previewSize(width: Int, height: Int, upscale: Boolean = false): Pair<Int, Int> {
        require(width > 0 && height > 0)
        val scale = MAX_PREVIEW_EDGE.toFloat() / maxOf(width, height)
        val factor = if (upscale) scale else scale.coerceAtMost(1f)
        return (width * factor).toInt().coerceAtLeast(1) to
            (height * factor).toInt().coerceAtLeast(1)
    }

    private companion object {
        const val BINARY_MIME = "application/octet-stream"
        const val MAX_PREVIEW_EDGE = 1600
    }
}
