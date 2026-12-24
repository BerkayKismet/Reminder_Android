package com.example.lifeos.ui.navigation

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.lifeos.domain.model.FinanceBoard
import com.example.lifeos.domain.model.ReceiptOcrDraft
import com.example.lifeos.ui.catalog.CatalogUserAction
import com.example.lifeos.ui.finance.FinanceUserAction
import com.example.lifeos.ui.screens.FinanceBoardScreen
import com.example.lifeos.ui.TaskUserAction

internal fun EntryProviderScope<NavKey>.financeEntries(
    financeBoard: FinanceBoard,
    pendingReceiptDraft: ReceiptOcrDraft?,
    navigator: Navigator,
    onAction: (TaskUserAction) -> Unit,
    onCatalogAction: (CatalogUserAction) -> Unit,
    onFinanceAction: (FinanceUserAction) -> Unit,
) {
    entry<FinanceRoute> {
        FinanceBoardScreen(
            board = financeBoard,
            pendingReceiptDraft = pendingReceiptDraft,
            onBack = dropUnlessResumed { navigator.goBack() },
            onOpenTask = { task ->
                onAction(TaskUserAction.ShowEditTaskDialog(task))
            },
            onCreateBillReminder = { title ->
                onCatalogAction(CatalogUserAction.CreateBillReminder(title))
            },
            onAddExpense = { amountMinor, merchant, note ->
                onFinanceAction(
                    FinanceUserAction.AddExpenseLog(
                        amountMinor = amountMinor,
                        merchant = merchant,
                        note = note,
                    ),
                )
            },
            onScanReceipt = { uri ->
                onFinanceAction(FinanceUserAction.ScanReceiptImage(uri))
            },
            onConfirmReceipt = { draft ->
                onFinanceAction(FinanceUserAction.ConfirmReceiptExpense(draft))
            },
            onDismissReceipt = {
                onFinanceAction(FinanceUserAction.DismissReceiptDraft)
            },
            onUpdateReceiptDraft = { draft ->
                onFinanceAction(FinanceUserAction.UpdateReceiptDraft(draft))
            },
        )
    }
}
