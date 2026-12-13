package com.example.lifeos.domain.ocr

/**
 * On-device fiş metni tanıma. Domain Android Bitmap görmez; URI string alır.
 */
interface ReceiptTextRecognizer {
    suspend fun recognizeText(imageUri: String): String
}
