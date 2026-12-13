package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.ExpenseLog
import com.example.lifeos.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class AddExpenseLogUseCaseTest {

    @Test
    fun rejectsNonPositiveAmount() = runBlocking {
        val repo = FakeExpenseRepository()
        val useCase = AddExpenseLogUseCase(repo)
        assertNull(useCase(amountMinor = 0))
        assertEquals(0, repo.getAllLogs().size)
    }

    @Test
    fun insertsValidExpense() = runBlocking {
        val repo = FakeExpenseRepository()
        val useCase = AddExpenseLogUseCase(repo)
        val saved = useCase(
            amountMinor = 2500,
            merchant = "Cafe",
            loggedAt = LocalDate.of(2026, 3, 10),
        )
        requireNotNull(saved)
        assertEquals(2500L, saved.amountMinor)
        assertEquals("Cafe", saved.merchant)
        assertEquals(1, repo.getAllLogs().size)
    }

    private class FakeExpenseRepository : ExpenseRepository {
        private val logs = MutableStateFlow<List<ExpenseLog>>(emptyList())
        private var nextId = 1L

        override fun observeRecent(limit: Int): Flow<List<ExpenseLog>> =
            logs.map { it.take(limit) }

        override fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<ExpenseLog>> =
            logs.map { expenses ->
                expenses.filter { it.isLoggedBetween(from, to) }
            }

        override suspend fun getAllLogs(): List<ExpenseLog> = logs.value

        override suspend fun getLogById(id: Long): ExpenseLog? {
            val wantedId = id
            return logs.value.firstOrNull { (id) -> id == wantedId }
        }

        override suspend fun insertLog(log: ExpenseLog): Long {
            val id = nextId++
            logs.value += log.copy(id = id)
            return id
        }

        override suspend fun deleteLog(log: ExpenseLog) {
            val wantedId = log.id
            logs.value = logs.value.filterNot { (id) -> id == wantedId }
        }

        override suspend fun replaceAllLogs(logs: List<ExpenseLog>) {
            this.logs.value = logs
        }

        private fun ExpenseLog.isLoggedBetween(from: LocalDate, to: LocalDate): Boolean =
            (loggedAt in (from..to))
    }
}
