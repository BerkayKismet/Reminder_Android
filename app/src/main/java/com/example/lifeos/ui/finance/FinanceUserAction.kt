package com.example.lifeos.ui.finance

import android.net.Uri
import com.example.lifeos.domain.model.ReceiptOcrDraft

sealed interface FinanceUserAction {
    data class AddExpenseLog(
        val amountMinor: Long,
        val merchant: String? = null,
        val note: String? = null,
    ) : FinanceUserAction

    data class ScanReceiptImage(val uri: Uri) : FinanceUserAction
    data class ConfirmReceiptExpense(val draft: ReceiptOcrDraft) : FinanceUserAction
    data object DismissReceiptDraft : FinanceUserAction
    data class UpdateReceiptDraft(val draft: ReceiptOcrDraft) : FinanceUserAction
}
