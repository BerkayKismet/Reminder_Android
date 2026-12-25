package com.example.lifeos.ui.finance

import android.net.Uri
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.ExpenseLog
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.ExpenseRepository
import com.example.lifeos.domain.ocr.ReceiptTextRecognizer
import com.example.lifeos.domain.usecase.AddExpenseLogUseCase
import com.example.lifeos.domain.usecase.ConfirmReceiptExpenseUseCase
import com.example.lifeos.domain.usecase.GetFinanceBoardUseCase
import com.example.lifeos.domain.usecase.ParseReceiptImageUseCase
import com.example.lifeos.ui.MainDispatcherRule
import com.example.lifeos.ui.SessionRefresh
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FinanceViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val expenses = Expenses()
    private val messages = UserMessageCenter()
    private var receiptText = "TOPLAM 12,50"
    private val viewModel by lazy {
        val add = AddExpenseLogUseCase(expenses)
        FinanceViewModel(
            GetFinanceBoardUseCase(FakeTaskRepository(), NoCategories(), expenses),
            add,
            ParseReceiptImageUseCase(object : ReceiptTextRecognizer {
                override suspend fun recognizeText(imageUri: String) = receiptText
            }),
            ConfirmReceiptExpenseUseCase(add),
            SessionRefresh(),
            messages,
        )
    }
    private val scan get() = FinanceUserAction.ScanReceiptImage(Uri.parse("content://fis"))

    @Test
    fun scannedReceiptIsSavedOnlyAfterConfirmation() {
        viewModel.onAction(scan)
        val draft = viewModel.pendingReceiptDraft.value
        assertNotNull(draft)
        assertEquals(0, expenses.logs.size)

        viewModel.onAction(FinanceUserAction.ConfirmReceiptExpense(draft!!))

        assertEquals(1250L, expenses.logs.single().amountMinor)
        assertNull(viewModel.pendingReceiptDraft.value)
        assertEquals(TaskUserMessage.ExpenseSaved, messages.message.value)
    }

    @Test
    fun emptyReceiptTextReportsOcrFailure() {
        receiptText = ""

        viewModel.onAction(scan)

        assertNull(viewModel.pendingReceiptDraft.value)
        assertEquals(TaskUserMessage.ReceiptOcrFailed, messages.message.value)
    }

    @Test
    fun failedInsertReportsErrorAndRetrySucceeds() {
        expenses.fail = true
        viewModel.onAction(FinanceUserAction.AddExpenseLog(500))
        assertEquals(TaskUserMessage.ExpenseSaveFailed, messages.message.value)

        expenses.fail = false
        viewModel.onAction(FinanceUserAction.AddExpenseLog(500))
        assertEquals(TaskUserMessage.ExpenseSaved, messages.message.value)
        assertEquals(1, expenses.logs.size)
    }

    private class Expenses : ExpenseRepository {
        val logs = mutableListOf<ExpenseLog>()
        var fail = false

        override suspend fun insertLog(log: ExpenseLog): Long {
            if (fail) throw IOException("disk")
            logs += log
            return logs.size.toLong()
        }

        override fun observeRecent(limit: Int): Flow<List<ExpenseLog>> = flowOf(emptyList())
        override fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<ExpenseLog>> = flowOf(emptyList())
        override suspend fun getAllLogs() = logs.toList()
        override suspend fun getLogById(id: Long): ExpenseLog? = null
        override suspend fun deleteLog(log: ExpenseLog) = Unit
        override suspend fun replaceAllLogs(logs: List<ExpenseLog>) = Unit
    }

    private class NoCategories : CategoryRepository {
        override fun getAllCategories(): Flow<List<Category>> = flowOf(emptyList())
        override suspend fun getAllCategoriesSync(): List<Category> = emptyList()
        override suspend fun insertCategory(category: Category): Long = 0
        override suspend fun updateCategory(category: Category) = Unit
        override suspend fun deleteCategory(category: Category) = Unit
        override suspend fun replaceAllCategories(categories: List<Category>) = Unit
    }
}
