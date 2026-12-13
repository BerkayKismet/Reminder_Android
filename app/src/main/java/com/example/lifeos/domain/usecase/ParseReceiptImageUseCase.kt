package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.ReceiptAmountParser
import com.example.lifeos.domain.model.ReceiptOcrDraft
import com.example.lifeos.domain.ocr.ReceiptTextRecognizer
import java.time.LocalDate
import javax.inject.Inject

/**
 * Fiş görüntüsünden taslak üretir. Onaysız [ExpenseLog] yazmaz.
 */
class ParseReceiptImageUseCase @Inject constructor(
    private val recognizer: ReceiptTextRecognizer,
) {
    suspend operator fun invoke(
        imageUri: String,
        today: LocalDate = LocalDate.now(),
    ): ReceiptOcrDraft {
        val text = recognizer.recognizeText(imageUri)
        return ReceiptAmountParser.parse(rawText = text, today = today)
    }
}
