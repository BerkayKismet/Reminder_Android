package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.ExpenseLog
import com.example.lifeos.domain.model.ReceiptOcrDraft
import javax.inject.Inject

/**
 * Kullanıcı onaylı OCR taslağını harcama kaydına yazar.
 */
class ConfirmReceiptExpenseUseCase @Inject constructor(
    private val addExpenseLogUseCase: AddExpenseLogUseCase,
) {
    suspend operator fun invoke(draft: ReceiptOcrDraft): ExpenseLog? {
        val amount = draft.amountMinor ?: return null
        return addExpenseLogUseCase(
            amountMinor = amount,
            currencyCode = draft.currencyCode,
            note = draft.note ?: draft.rawText.take(120).takeIf { it.isNotBlank() },
            merchant = draft.merchant,
            loggedAt = draft.loggedAt,
        )
    }
}
