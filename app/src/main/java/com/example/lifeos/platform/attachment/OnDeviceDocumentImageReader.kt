package com.example.lifeos.platform.attachment

import android.content.Context
import android.graphics.Bitmap
import com.example.lifeos.data.ocr.MlKitReceiptTextRecognizer
import com.example.lifeos.domain.attachment.DocumentCrop
import com.example.lifeos.domain.attachment.DocumentImageReader
import com.example.lifeos.domain.model.Attachment
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OnDeviceDocumentImageReader @Inject constructor(
    @ApplicationContext context: Context,
    private val recognizer: MlKitReceiptTextRecognizer,
) : DocumentImageReader {
    private val previewReader = AttachmentPreviewReader(context)

    override suspend fun recognizePage(attachment: Attachment, page: Int): String =
        withContext(Dispatchers.Default) {
            val image = previewReader.load(attachment, page) as? AttachmentPreview.Page
                ?: throw IOException("Document page unavailable")
            recognizer.recognizeBitmap(image.bitmap)
        }

    override suspend fun cropImage(attachment: Attachment, crop: DocumentCrop): ByteArray =
        withContext(Dispatchers.Default) {
            val image = previewReader.load(attachment, 0) as? AttachmentPreview.Page
                ?: throw IOException("Document image unavailable")
            if (!image.isImage) throw IOException("Cropping requires an image")
            val bitmap = image.bitmap
            val bounds = crop.pixels(bitmap.width, bitmap.height)
            val cropped = Bitmap.createBitmap(bitmap, bounds.x, bounds.y, bounds.width, bounds.height)
            ByteArrayOutputStream().use { output ->
                if (!cropped.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    throw IOException("Could not encode cropped image")
                }
                output.toByteArray()
            }
        }
}
