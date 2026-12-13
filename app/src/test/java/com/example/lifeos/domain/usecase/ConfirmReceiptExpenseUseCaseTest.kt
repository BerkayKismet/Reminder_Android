package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.ExpenseLog
import com.example.lifeos.domain.model.ReceiptOcrDraft
import com.example.lifeos.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ConfirmReceiptExpenseUseCaseTest {

    @Test
    fun returnsNullWhenAmountMissing() = runBlocking {
        val repo = FakeExpenseRepository()
        val useCase = ConfirmReceiptExpenseUseCase(AddExpenseLogUseCase(repo))

        val saved = useCase(
            ReceiptOcrDraft(
                rawText = "fiş",
                amountMinor = null,
                merchant = "Cafe",
            ),
        )

        assertNull(saved)
        assertEquals(0, repo.getAllLogs().size)
    }

    @Test
    fun writesExpenseFromApprovedDraft() = runBlocking {
        val repo = FakeExpenseRepository()
        val useCase = ConfirmReceiptExpenseUseCase(AddExpenseLogUseCase(repo))
        val day = LocalDate.of(2026, 3, 10)

        val saved = useCase(
            ReceiptOcrDraft(
                rawText = "TOPLAM 12,50",
                amountMinor = 1250L,
                currencyCode = "try",
                merchant = "Market",
                loggedAt = day,
                note = "öğle",
            ),
        )

        requireNotNull(saved)
        assertEquals(1250L, saved.amountMinor)
        assertEquals("TRY", saved.currencyCode)
        assertEquals("Market", saved.merchant)
        assertEquals("öğle", saved.note)
        assertEquals(day, saved.loggedAt)
        assertEquals(1, repo.getAllLogs().size)
    }

    @Test
    fun usesRawTextSnippetWhenNoteMissing() = runBlocking {
        val repo = FakeExpenseRepository()
        val useCase = ConfirmReceiptExpenseUseCase(AddExpenseLogUseCase(repo))
        val raw = "A".repeat(200)

        val saved = useCase(
            ReceiptOcrDraft(
                rawText = raw,
                amountMinor = 100L,
            ),
        )

        requireNotNull(saved)
        assertEquals(raw.take(120), saved.note)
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
