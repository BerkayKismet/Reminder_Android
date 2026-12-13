package com.example.lifeos.domain.model

import java.time.LocalDate

/**
 * İnce harcama kaydı (Faz L). Tam muhasebe / banka agregasyonu değil.
 * [amountMinor] en küçük para birimi (ör. kuruş).
 */
data class ExpenseLog(
    val id: Long = 0,
    val amountMinor: Long,
    val currencyCode: String = "TRY",
    val note: String? = null,
    val merchant: String? = null,
    val loggedAt: LocalDate,
    val categoryId: Long? = null,
    val linkedTaskId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)
