package com.example.lifeos.domain.model

import java.time.LocalDate

/**
 * Fiş OCR taslağı — kullanıcı onaylamadan [ExpenseLog] yazılmaz.
 */
data class ReceiptOcrDraft(
    val rawText: String,
    val amountMinor: Long? = null,
    val currencyCode: String = "TRY",
    val merchant: String? = null,
    val loggedAt: LocalDate = LocalDate.now(),
    val note: String? = null,
)
