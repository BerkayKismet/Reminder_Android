package com.example.lifeos.domain.model

/**
 * Fatura / abonelik panosu + son harcamalar (Faz L).
 */
data class FinanceBoard(
    val financeCategoryId: Long? = null,
    val billReminders: List<Task> = emptyList(),
    val recentExpenses: List<ExpenseLog> = emptyList(),
    val monthExpenseTotalMinor: Long = 0,
)
