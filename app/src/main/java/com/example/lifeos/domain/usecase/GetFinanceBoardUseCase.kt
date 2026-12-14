package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.FinanceBoard
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.ExpenseRepository
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Finans alanı tekrarlayan fatura görevleri + ince harcama panosu.
 */
class GetFinanceBoardUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    private val expenseRepository: ExpenseRepository,
) {
    fun observe(today: LocalDate = LocalDate.now()): Flow<FinanceBoard> {
        val monthStart = today.withDayOfMonth(1)
        val monthEnd = today.withDayOfMonth(today.lengthOfMonth())
        return combine(
            taskRepository.observeActiveTasks(),
            categoryRepository.getAllCategories(),
            expenseRepository.observeRecent(limit = 40),
            expenseRepository.observeBetween(monthStart, monthEnd),
        ) { tasks, categories, recent, monthLogs ->
            val financeId = categories.firstOrNull {
                it.name.equals(FINANCE_AREA, ignoreCase = true)
            }?.id
            val bills = tasks.filter { task ->
                !task.isArchived &&
                    task.kind == LifeItemKind.TASK &&
                    task.isRepeating &&
                    financeId != null &&
                    task.categoryId == financeId
            }.sortedWith(
                compareBy<Task> { it.date ?: LocalDate.MAX }
                    .thenBy { it.title.lowercase() },
            )
            FinanceBoard(
                financeCategoryId = financeId,
                billReminders = bills,
                recentExpenses = recent,
                monthExpenseTotalMinor = monthLogs.sumOf { it.amountMinor },
            )
        }
    }

    private companion object {
        const val FINANCE_AREA = "Finans"
    }
}
