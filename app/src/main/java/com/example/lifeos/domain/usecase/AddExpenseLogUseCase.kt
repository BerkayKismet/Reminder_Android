package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.ExpenseLog
import com.example.lifeos.domain.repository.ExpenseRepository
import java.time.LocalDate
import javax.inject.Inject

class AddExpenseLogUseCase @Inject constructor(
    private val expenseRepository: ExpenseRepository,
) {
    suspend operator fun invoke(
        amountMinor: Long,
        currencyCode: String = "TRY",
        note: String? = null,
        merchant: String? = null,
        loggedAt: LocalDate = LocalDate.now(),
        categoryId: Long? = null,
        linkedTaskId: Long? = null,
    ): ExpenseLog? {
        if (amountMinor <= 0L) return null
        val log = ExpenseLog(
            amountMinor = amountMinor,
            currencyCode = currencyCode.trim().uppercase().ifBlank { "TRY" },
            note = note?.trim()?.takeIf { it.isNotEmpty() },
            merchant = merchant?.trim()?.takeIf { it.isNotEmpty() },
            loggedAt = loggedAt,
            categoryId = categoryId,
            linkedTaskId = linkedTaskId,
        )
        val id = expenseRepository.insertLog(log)
        return log.copy(id = id)
    }
}
