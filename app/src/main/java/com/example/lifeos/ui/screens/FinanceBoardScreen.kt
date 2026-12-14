package com.example.lifeos.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.ReceiptAmountParser
import com.example.lifeos.domain.model.ExpenseLog
import com.example.lifeos.domain.model.FinanceBoard
import com.example.lifeos.domain.model.ReceiptOcrDraft
import com.example.lifeos.domain.model.Task
import java.util.Locale

@Composable
fun FinanceBoardScreen(
    board: FinanceBoard,
    pendingReceiptDraft: ReceiptOcrDraft?,
    onBack: () -> Unit,
    onOpenTask: (Task) -> Unit,
    onCreateBillReminder: (String) -> Unit,
    onAddExpense: (amountMinor: Long, merchant: String?, note: String?) -> Unit,
    onScanReceipt: (Uri) -> Unit,
    onConfirmReceipt: (ReceiptOcrDraft) -> Unit,
    onDismissReceipt: () -> Unit,
    onUpdateReceiptDraft: (ReceiptOcrDraft) -> Unit,
    modifier: Modifier = Modifier,
    advancedLifeToolsEnabled: Boolean = false,
) {
    var showAddBill by remember { mutableStateOf(value = false) }
    var showAddExpense by remember { mutableStateOf(value = false) }
    var billTitle by remember { mutableStateOf("") }
    var expenseAmountText by remember { mutableStateOf("") }
    var expenseMerchant by remember { mutableStateOf("") }
    var expenseNote by remember { mutableStateOf("") }

    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        uri?.let(onScanReceipt)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.finance_board_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                actions = {
                    if (advancedLifeToolsEnabled) {
                        IconButton(onClick = { pickImage.launch("image/*") }) {
                            Icon(
                                imageVector = Icons.Outlined.DocumentScanner,
                                contentDescription = stringResource(R.string.finance_scan_receipt_cd),
                            )
                        }
                        IconButton(onClick = { showAddExpense = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = stringResource(R.string.finance_add_expense_cd),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.finance_board_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                )
            }
            if (advancedLifeToolsEnabled) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        ),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.finance_month_total_label),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Text(
                                text = formatMinorAmount(
                                    board.monthExpenseTotalMinor,
                                    board.recentExpenses.firstOrNull()?.currencyCode ?: "TRY",
                                ),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            R.string.finance_bills_title,
                            board.billReminders.size,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    TextButton(onClick = { showAddBill = true }) {
                        Text(stringResource(R.string.finance_add_bill))
                    }
                }
                Text(
                    text = stringResource(R.string.finance_bills_section_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (board.billReminders.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.finance_bills_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(board.billReminders, key = { it.id }) { task ->
                    BillRow(task = task) { onOpenTask(task) }
                }
            }
            if (advancedLifeToolsEnabled) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.finance_expenses_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                if (board.recentExpenses.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.finance_expenses_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(board.recentExpenses, key = { it.id }) { log ->
                        ExpenseRow(log = log)
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showAddBill) {
        AlertDialog(
            onDismissRequest = { showAddBill = false },
            title = { Text(stringResource(R.string.finance_add_bill)) },
            text = {
                OutlinedTextField(
                    value = billTitle,
                    onValueChange = { billTitle = it },
                    label = { Text(stringResource(R.string.bill_title_label)) },
                    placeholder = { Text(stringResource(R.string.bill_title_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateBillReminder(billTitle)
                        billTitle = ""
                        showAddBill = false
                    },
                    enabled = billTitle.isNotBlank(),
                ) {
                    Text(stringResource(R.string.add))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddBill = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (advancedLifeToolsEnabled && showAddExpense) {
        AlertDialog(
            onDismissRequest = { showAddExpense = false },
            title = { Text(stringResource(R.string.finance_add_expense_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = expenseAmountText,
                        onValueChange = { expenseAmountText = it },
                        label = { Text(stringResource(R.string.finance_amount_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = expenseMerchant,
                        onValueChange = { expenseMerchant = it },
                        label = { Text(stringResource(R.string.finance_merchant_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = expenseNote,
                        onValueChange = { expenseNote = it },
                        label = { Text(stringResource(R.string.finance_note_label)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val minor = parseAmountToMinor(expenseAmountText) ?: return@Button
                        onAddExpense(
                            minor,
                            expenseMerchant.takeIf { it.isNotBlank() },
                            expenseNote.takeIf { it.isNotBlank() },
                        )
                        expenseAmountText = ""
                        expenseMerchant = ""
                        expenseNote = ""
                        showAddExpense = false
                    },
                ) {
                    Text(stringResource(R.string.add))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddExpense = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (advancedLifeToolsEnabled) {
        pendingReceiptDraft?.let { draft ->
            ReceiptConfirmDialog(
                draft = draft,
                onDismiss = onDismissReceipt,
                onConfirm = { onConfirmReceipt(it) },
                onChange = onUpdateReceiptDraft,
            )
        }
    }
}

@Composable
private fun BillRow(task: Task, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = stringResource(R.string.finance_bill_badge),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(text = task.title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(
                    R.string.finance_bill_meta,
                    stringResource(R.string.monthly),
                    task.date?.toString().orEmpty(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ExpenseRow(log: ExpenseLog) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = log.merchant ?: stringResource(R.string.finance_expense_untitled),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = buildString {
                    append(log.loggedAt.toString())
                    log.note?.let { append(" · "); append(it.take(40)) }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = formatMinorAmount(log.amountMinor, log.currencyCode),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun ReceiptConfirmDialog(
    draft: ReceiptOcrDraft,
    onDismiss: () -> Unit,
    onConfirm: (ReceiptOcrDraft) -> Unit,
    onChange: (ReceiptOcrDraft) -> Unit,
) {
    var amountText by remember(draft.rawText) {
        mutableStateOf(
            draft.amountMinor?.let { String.format(Locale.getDefault(), "%.2f", it / 100.0) }
                .orEmpty(),
        )
    }
    var merchant by remember(draft.rawText) { mutableStateOf(draft.merchant.orEmpty()) }
    var note by remember(draft.rawText) { mutableStateOf(draft.note.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.finance_receipt_confirm_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.finance_receipt_confirm_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(stringResource(R.string.finance_amount_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text(stringResource(R.string.finance_merchant_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.finance_note_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp),
                ) {
                    Text(
                        text = draft.rawText.take(280).ifBlank {
                            stringResource(R.string.finance_receipt_empty_text)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minor = parseAmountToMinor(amountText)
                    val updated = draft.copy(
                        amountMinor = minor,
                        merchant = merchant.takeIf { it.isNotBlank() },
                        note = note.takeIf { it.isNotBlank() },
                    )
                    onChange(updated)
                    onConfirm(updated)
                },
                enabled = parseAmountToMinor(amountText) != null,
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

private fun formatMinorAmount(amountMinor: Long, currencyCode: String): String {
    val major = amountMinor / 100.0
    return String.format(Locale.getDefault(), "%s %.2f", currencyCode, major)
}

private fun parseAmountToMinor(raw: String): Long? {
    val minor = ReceiptAmountParser.parseMoneyToMinor(raw) ?: return null
    return minor.takeIf { it > 0L }
}
