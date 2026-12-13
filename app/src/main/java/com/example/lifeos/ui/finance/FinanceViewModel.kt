package com.example.lifeos.ui.finance

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.model.FinanceBoard
import com.example.lifeos.domain.model.ReceiptOcrDraft
import com.example.lifeos.domain.usecase.AddExpenseLogUseCase
import com.example.lifeos.domain.usecase.ConfirmReceiptExpenseUseCase
import com.example.lifeos.domain.usecase.GetFinanceBoardUseCase
import com.example.lifeos.domain.usecase.ParseReceiptImageUseCase
import com.example.lifeos.ui.SessionRefresh
import com.example.lifeos.ui.SessionRefreshKind
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FinanceViewModel @Inject constructor(
    getFinanceBoardUseCase: GetFinanceBoardUseCase,
    private val addExpenseLogUseCase: AddExpenseLogUseCase,
    private val parseReceiptImageUseCase: ParseReceiptImageUseCase,
    private val confirmReceiptExpenseUseCase: ConfirmReceiptExpenseUseCase,
    private val sessionRefresh: SessionRefresh,
    private val userMessageCenter: UserMessageCenter,
) : ViewModel() {

    private val today = MutableStateFlow(LocalDate.now())
    private val receiptDraft = MutableStateFlow<ReceiptOcrDraft?>(null)

    val board: StateFlow<FinanceBoard> = today
        .flatMapLatest { day -> getFinanceBoardUseCase.observe(day) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FinanceBoard(),
        )

    val pendingReceiptDraft: StateFlow<ReceiptOcrDraft?> = receiptDraft.asStateFlow()

    init {
        viewModelScope.launch {
            sessionRefresh.requests.collect { kind ->
                if (kind == SessionRefreshKind.AGENDA) {
                    today.value = LocalDate.now()
                }
            }
        }
    }

    fun onAction(action: FinanceUserAction) {
        when (action) {
            is FinanceUserAction.AddExpenseLog -> addExpenseLog(
                amountMinor = action.amountMinor,
                merchant = action.merchant,
                note = action.note,
            )
            is FinanceUserAction.ScanReceiptImage -> scanReceiptImage(action.uri)
            is FinanceUserAction.ConfirmReceiptExpense -> confirmReceiptExpense(action.draft)
            FinanceUserAction.DismissReceiptDraft -> receiptDraft.value = null
            is FinanceUserAction.UpdateReceiptDraft -> receiptDraft.value = action.draft
        }
    }

    private fun addExpenseLog(amountMinor: Long, merchant: String?, note: String?) {
        launch {
            runCatching {
                addExpenseLogUseCase(
                    amountMinor = amountMinor,
                    merchant = merchant,
                    note = note,
                )
            }.onSuccess { log ->
                show(
                    if (log != null) TaskUserMessage.ExpenseSaved
                    else TaskUserMessage.ExpenseSaveFailed,
                )
            }.onFailure {
                show(TaskUserMessage.ExpenseSaveFailed)
            }
        }
    }

    private fun scanReceiptImage(uri: Uri) {
        launch {
            runCatching {
                parseReceiptImageUseCase(
                    imageUri = uri.toString(),
                    today = today.value,
                )
            }.onSuccess { draft ->
                if (draft.rawText.isBlank() && draft.amountMinor == null) {
                    show(TaskUserMessage.ReceiptOcrFailed)
                } else {
                    receiptDraft.value = draft
                }
            }.onFailure {
                show(TaskUserMessage.ReceiptOcrFailed)
            }
        }
    }

    private fun confirmReceiptExpense(draft: ReceiptOcrDraft) {
        launch {
            runCatching {
                confirmReceiptExpenseUseCase(draft)
            }.onSuccess { log ->
                receiptDraft.value = null
                show(
                    if (log != null) TaskUserMessage.ExpenseSaved
                    else TaskUserMessage.ExpenseSaveFailed,
                )
            }.onFailure {
                show(TaskUserMessage.ExpenseSaveFailed)
            }
        }
    }

    private fun show(message: TaskUserMessage) {
        userMessageCenter.show(message)
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
