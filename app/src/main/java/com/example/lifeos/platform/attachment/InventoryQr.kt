package com.example.lifeos.platform.attachment

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.lifeos.domain.InventoryBoxLabel
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object InventoryQr {
    suspend fun readImage(resolver: ContentResolver, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val image = ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val longestSide = maxOf(info.size.width, info.size.height)
                    decoder.setTargetSampleSize(((longestSide - 1) / 1600 + 1).coerceAtLeast(1))
                }
                try {
                    decode(image)
                } finally {
                    image.recycle()
                }
            }.getOrNull()
        }

    suspend fun readCameraPreview(image: Bitmap): String? = withContext(Dispatchers.Default) {
        runCatching { decode(image) }.getOrNull()
    }

    private fun decode(image: Bitmap): String {
        val pixels = IntArray(image.width * image.height)
        image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
        val source = RGBLuminanceSource(image.width, image.height, pixels)
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source))).text
    }

    suspend fun writePdf(resolver: ContentResolver, uri: Uri, boxId: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val code = QRCodeWriter().encode(InventoryBoxLabel.encode(boxId), BarcodeFormat.QR_CODE, 0, 0)
                val document = PdfDocument()
                try {
                    val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
                    page.canvas.drawColor(Color.WHITE)
                    val pitch = 144f / code.width
                    val paint = Paint().apply { color = Color.BLACK }
                    val origin = 36f
                    for (y in 0 until code.height) {
                        for (x in 0 until code.width) {
                            if (code[x, y]) {
                                page.canvas.drawRect(
                                    origin + x * pitch,
                                    origin + y * pitch,
                                    origin + (x + 1) * pitch,
                                    origin + (y + 1) * pitch,
                                    paint,
                                )
                            }
                        }
                    }
                    document.finishPage(page)
                    val output = checkNotNull(resolver.openOutputStream(uri, "wt"))
                    output.use(document::writeTo)
                } finally {
                    document.close()
                }
            }.isSuccess
        }
}
