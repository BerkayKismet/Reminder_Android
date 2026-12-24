package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.ReceiptAmountParser
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.MaintenanceRecord
import com.example.lifeos.domain.usecase.MaintenanceChange
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private val turkish: Locale = Locale.forLanguageTag("tr-TR")
private val maintenanceDateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", turkish)

private fun formatKm(km: Int): String = NumberFormat.getIntegerInstance(turkish).format(km)

private fun formatCost(minor: Long): String = String.format(turkish, "%,.2f", minor / 100.0)

@Composable
internal fun AssetMaintenanceSection(
    asset: Asset,
    onChange: (MaintenanceChange, (Boolean) -> Unit) -> Unit,
) {
    var editingPlan by rememberSaveable(asset.id) { mutableStateOf(false) }
    var recordId by rememberSaveable(asset.id) { mutableStateOf<String?>(null) }
    val ledger = asset.maintenance

    Column {
        Text(stringResource(R.string.maintenance_title), style = MaterialTheme.typography.titleSmall)
        asset.nextMaintenanceAt?.let {
            Text(stringResource(R.string.maintenance_next_date, it.format(maintenanceDateFormat)))
        }
        ledger.nextKm?.let { Text(stringResource(R.string.maintenance_next_km, formatKm(it))) }
        ledger.currentKm?.let { Text(stringResource(R.string.maintenance_current_km, formatKm(it))) }
        if (ledger.isKmReached) {
            Text(stringResource(R.string.maintenance_km_reached), color = MaterialTheme.colorScheme.error)
        }
        TextButton(onClick = { editingPlan = true }) {
            Text(stringResource(R.string.maintenance_edit_plan))
        }
        TextButton(onClick = { recordId = UUID.randomUUID().toString() }) {
            Text(stringResource(R.string.maintenance_add_record))
        }
        ledger.history.forEach { record ->
            TextButton(onClick = { recordId = record.id }) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("${record.date.format(maintenanceDateFormat)} · ${record.work}")
                    val detail = listOfNotNull(
                        record.km?.let { stringResource(R.string.maintenance_km_value, formatKm(it)) },
                        record.costMinor?.let { "${formatCost(it)} ${record.currencyCode}" },
                        record.serviceNote.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (editingPlan) {
        MaintenancePlanDialog(asset, onDismiss = { editingPlan = false }, onSave = onChange)
    }
    recordId?.let { id ->
        MaintenanceRecordDialog(
            asset = asset,
            recordId = id,
            onDismiss = { recordId = null },
            onSave = onChange,
        )
    }
}

@Composable
private fun MaintenancePlanDialog(
    asset: Asset,
    onDismiss: () -> Unit,
    onSave: (MaintenanceChange, (Boolean) -> Unit) -> Unit,
) {
    val ledger = asset.maintenance
    var date by rememberSaveable { mutableStateOf(asset.nextMaintenanceAt) }
    var everyDays by rememberSaveable { mutableStateOf(asset.maintenanceEveryDays?.toString().orEmpty()) }
    var dueKm by rememberSaveable { mutableStateOf(ledger.nextKm?.toString().orEmpty()) }
    var everyKm by rememberSaveable { mutableStateOf(ledger.everyKm?.toString().orEmpty()) }
    var odometer by rememberSaveable { mutableStateOf(ledger.currentKm?.toString().orEmpty()) }
    var picker by rememberSaveable { mutableStateOf(false) }

    MaintenanceDialog(
        title = stringResource(R.string.maintenance_edit_plan),
        canSave = true,
        change = {
            MaintenanceChange.SavePlan(
                nextDate = date,
                everyDays = everyDays.toIntOrNull(),
                dueKm = dueKm.toIntOrNull(),
                everyKm = everyKm.toIntOrNull(),
                odometerKm = odometer.toIntOrNull(),
            )
        },
        onDismiss = onDismiss,
        onSave = onSave,
    ) {
        TextButton(onClick = { picker = true }) {
            Text(
                date?.let { stringResource(R.string.maintenance_next_date, it.format(maintenanceDateFormat)) }
                    ?: stringResource(R.string.maintenance_pick_date),
            )
        }
        if (date != null) {
            TextButton(onClick = { date = null }) { Text(stringResource(R.string.maintenance_clear_date)) }
        }
        NumberField(everyDays, R.string.asset_maintenance_every_days_label) { everyDays = it }
        NumberField(odometer, R.string.maintenance_odometer_label) { odometer = it }
        // Aralık varken sonraki kilometre son bakım kaydından hesaplanır.
        val derived = everyKm.isNotBlank() && ledger.records.any { it.km != null }
        NumberField(dueKm, R.string.maintenance_due_km_label, enabled = !derived) { dueKm = it }
        NumberField(everyKm, R.string.maintenance_every_km_label) { everyKm = it }
    }
    if (picker) {
        PlanAvailabilityDatePicker(
            date = date ?: LocalDate.now(),
            onDateChange = {
                date = it
                picker = false
            },
            onClose = { picker = false },
        )
    }
}

@Composable
private fun MaintenanceRecordDialog(
    asset: Asset,
    recordId: String,
    onDismiss: () -> Unit,
    onSave: (MaintenanceChange, (Boolean) -> Unit) -> Unit,
) {
    val existing = asset.maintenance.records.find { it.id == recordId }
    var date by rememberSaveable(recordId) { mutableStateOf(existing?.date ?: LocalDate.now()) }
    var work by rememberSaveable(recordId) { mutableStateOf(existing?.work.orEmpty()) }
    var km by rememberSaveable(recordId) { mutableStateOf(existing?.km?.toString().orEmpty()) }
    var cost by rememberSaveable(recordId) {
        mutableStateOf(existing?.costMinor?.let { String.format(turkish, "%.2f", it / 100.0) }.orEmpty())
    }
    var currency by rememberSaveable(recordId) { mutableStateOf(existing?.currencyCode ?: "TRY") }
    var note by rememberSaveable(recordId) { mutableStateOf(existing?.serviceNote.orEmpty()) }
    var picker by rememberSaveable(recordId) { mutableStateOf(false) }

    val costMinor = ReceiptAmountParser.parseMoneyToMinor(cost)
    val costInvalid = cost.isNotBlank() && costMinor == null
    // Kilometre takibi açıkken sonraki eşik bu değerden hesaplanır.
    val kmMissing = asset.maintenance.everyKm != null && km.isBlank()

    MaintenanceDialog(
        title = stringResource(
            if (existing == null) R.string.maintenance_add_record else R.string.maintenance_edit_record,
        ),
        canSave = work.isNotBlank() && !costInvalid && !kmMissing && currency.length == 3,
        change = {
            MaintenanceChange.SaveRecord(
                MaintenanceRecord(
                    id = recordId,
                    date = date,
                    work = work,
                    km = km.toIntOrNull(),
                    costMinor = costMinor,
                    currencyCode = currency,
                    serviceNote = note,
                ),
            )
        },
        onDismiss = onDismiss,
        onSave = onSave,
        delete = existing?.let { MaintenanceChange.DeleteRecord(it.id) },
    ) {
        OutlinedTextField(
            value = work,
            onValueChange = { work = it },
            label = { Text(stringResource(R.string.maintenance_work_label)) },
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(onClick = { picker = true }) {
            Text(stringResource(R.string.maintenance_record_date, date.format(maintenanceDateFormat)))
        }
        NumberField(km, R.string.maintenance_record_km_label) { km = it }
        OutlinedTextField(
            value = cost,
            onValueChange = { cost = it },
            label = { Text(stringResource(R.string.maintenance_cost_label)) },
            isError = costInvalid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = currency,
            onValueChange = { value -> currency = value.filter(Char::isLetter).take(3).uppercase(Locale.ROOT) },
            label = { Text(stringResource(R.string.maintenance_currency_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.maintenance_note_label)) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (picker) {
        PlanAvailabilityDatePicker(
            date = date,
            onDateChange = {
                date = minOf(it, LocalDate.now())
                picker = false
            },
            onClose = { picker = false },
        )
    }
}

/** Yazma başarısız olursa girilen değerlerle açık kalır. */
@Composable
private fun MaintenanceDialog(
    title: String,
    canSave: Boolean,
    change: () -> MaintenanceChange,
    onDismiss: () -> Unit,
    onSave: (MaintenanceChange, (Boolean) -> Unit) -> Unit,
    delete: MaintenanceChange? = null,
    content: @Composable () -> Unit,
) {
    var saving by remember { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }

    fun submit(value: MaintenanceChange) {
        saving = true
        failed = false
        onSave(value) { saved ->
            saving = false
            if (saved) onDismiss() else failed = true
        }
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                content()
                if (failed) {
                    Text(
                        stringResource(R.string.maintenance_save_failed),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (delete != null) {
                    TextButton(enabled = !saving, onClick = { submit(delete) }) {
                        Text(stringResource(R.string.maintenance_delete_record))
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = canSave && !saving, onClick = { submit(change()) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun NumberField(
    value: String,
    labelRes: Int,
    enabled: Boolean = true,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        enabled = enabled,
        onValueChange = { onValueChange(it.filter(Char::isDigit).take(7)) },
        label = { Text(stringResource(labelRes)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}
