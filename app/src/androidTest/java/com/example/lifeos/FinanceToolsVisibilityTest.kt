package com.example.lifeos

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.lifeos.domain.model.ExpenseLog
import com.example.lifeos.domain.model.FinanceBoard
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.screens.FinanceBoardScreen
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FinanceToolsVisibilityTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun expenseToolsAndBothRecordTypesAreAvailableDirectly() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val date = LocalDate.of(2026, 12, 22)
        val bill = Task(id = 1, title = "Elektrik faturası", date = date, categoryId = 1)
        val expense = ExpenseLog(id = 1, amountMinor = 500, merchant = "Market", loggedAt = date)
        compose.setContent {
            MaterialTheme {
                FinanceBoardScreen(
                    board = FinanceBoard(
                        billReminders = listOf(bill),
                        recentExpenses = listOf(expense),
                    ),
                    pendingReceiptDraft = null,
                    onBack = {},
                    onOpenTask = {},
                    onCreateBillReminder = {},
                    onAddExpense = { _, _, _ -> },
                    onScanReceipt = {},
                    onConfirmReceipt = {},
                    onDismissReceipt = {},
                    onUpdateReceiptDraft = {},
                )
            }
        }

        val boardList = compose.onNode(hasScrollToIndexAction())
        boardList.performScrollToNode(hasText(bill.title))
        compose.onNodeWithText(bill.title).assertExists()
        boardList.performScrollToNode(hasText("Market"))
        compose.onNodeWithText("Market").assertExists()
        compose.onNodeWithContentDescription(context.getString(R.string.finance_scan_receipt_cd))
            .assertExists()
        compose.onNodeWithContentDescription(context.getString(R.string.finance_add_expense_cd))
            .performClick()
        compose.onNodeWithText(context.getString(R.string.finance_amount_label)).assertExists()
    }
}
