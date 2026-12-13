package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.ExpenseLog
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class GetFinanceBoardUseCaseTest {

    @Test
    fun listsRepeatingFinanceTasksAndMonthTotal() = runBlocking {
        val tasks = EmittingTaskRepository()
        tasks.insertTask(
            Task(
                title = "Netflix",
                date = LocalDate.of(2026, 3, 1),
                categoryId = 2L,
                kind = LifeItemKind.TASK,
                isRepeating = true,
                repeatType = RepeatType.MONTHLY,
                repeatInterval = 1,
            ),
        )
        tasks.insertTask(
            Task(
                title = "Market",
                date = LocalDate.of(2026, 3, 2),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
                isRepeating = true,
                repeatType = RepeatType.WEEKLY,
                repeatInterval = 1,
            ),
        )
        val expenses = FakeExpenseRepository(
            listOf(
                ExpenseLog(
                    id = 1,
                    amountMinor = 1000,
                    loggedAt = LocalDate.of(2026, 3, 5),
                ),
                ExpenseLog(
                    id = 2,
                    amountMinor = 500,
                    loggedAt = LocalDate.of(2026, 2, 28),
                ),
            ),
        )
        val categories = FakeCategoryRepository(
            listOf(
                Category(id = 1L, name = "Ev", color = 1L),
                Category(id = 2L, name = "Finans", color = 2L),
            ),
        )
        val useCase = GetFinanceBoardUseCase(tasks, categories, expenses)
        val board = useCase.observe(LocalDate.of(2026, 3, 10)).first()

        assertEquals(2L, board.financeCategoryId)
        assertEquals(listOf("Netflix"), board.billReminders.map { it.title })
        assertEquals(1000L, board.monthExpenseTotalMinor)
    }

    private class EmittingTaskRepository : FakeTaskRepository() {
        private val active = MutableStateFlow<List<Task>>(emptyList())

        override fun observeActiveTasks(): Flow<List<Task>> = active

        override suspend fun insertTask(task: Task): Task {
            val saved = super.insertTask(task)
            active.value = tasks.filter { !it.isArchived }
            return saved
        }
    }

    private class FakeCategoryRepository(
        private val categories: List<Category>,
    ) : CategoryRepository {
        override fun getAllCategories(): Flow<List<Category>> = flowOf(categories)
        override suspend fun getAllCategoriesSync(): List<Category> = categories
        override suspend fun insertCategory(category: Category): Long = category.id
        override suspend fun updateCategory(category: Category) = Unit
        override suspend fun deleteCategory(category: Category) = Unit
        override suspend fun replaceAllCategories(categories: List<Category>) = Unit
    }

    private class FakeExpenseRepository(
        initial: List<ExpenseLog>,
    ) : ExpenseRepository {
        private val logs = MutableStateFlow(initial)

        override fun observeRecent(limit: Int): Flow<List<ExpenseLog>> =
            logs.map { it.take(limit) }

        override fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<ExpenseLog>> =
            logs.map { list -> list.filter { it.loggedAt in from..to } }

        override suspend fun getAllLogs(): List<ExpenseLog> = logs.value
        override suspend fun getLogById(id: Long): ExpenseLog? = logs.value.firstOrNull { it.id == id }
        override suspend fun insertLog(log: ExpenseLog): Long = log.id
        override suspend fun deleteLog(log: ExpenseLog) = Unit
        override suspend fun replaceAllLogs(logs: List<ExpenseLog>) {
            this.logs.value = logs
        }
    }
}
