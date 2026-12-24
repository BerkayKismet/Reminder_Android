package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.ReminderOffsets
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.AssetDateKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val assetDateFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("tr-TR"))

private val dayChoices = listOf(0, 1, 7, 14, 30, 60, 90)
private const val MINUTES_PER_DAY = 24 * 60

@Composable
internal fun AssetDatesSection(
    asset: Asset,
    tasks: List<Task>,
    onSetDate: (AssetDateKind, LocalDate?, List<Int>, (Boolean) -> Unit) -> Unit,
) {
    var editing by rememberSaveable(asset.id) { mutableStateOf<AssetDateKind?>(null) }
    val byKind = tasks.filter { !it.isArchived && !it.isInTrash }.associateBy { it.assetDateKind }

    Column {
        asset.purchaseDate?.let {
            Text(stringResource(R.string.asset_purchase_date_value, it.format(assetDateFormat)))
        }
        AssetDateKind.entries.filter { it != AssetDateKind.MAINTENANCE }.forEach { kind ->
            val task = byKind[kind]
            val date = task?.date
            val label = stringResource(kind.label)
            TextButton(onClick = { editing = kind }) {
                Text(
                    when {
                        date == null -> stringResource(R.string.asset_date_add, label)
                        task.isCompleted ->
                            stringResource(R.string.asset_date_done, label, date.format(assetDateFormat))
                        date.isBefore(LocalDate.now()) ->
                            stringResource(R.string.asset_date_past, label, date.format(assetDateFormat))
                        else ->
                            stringResource(R.string.asset_date_value, label, date.format(assetDateFormat))
                    },
                )
            }
        }
    }

    editing?.let { kind ->
        AssetDateDialog(
            asset = asset,
            kind = kind,
            task = byKind[kind],
            onDismiss = { editing = null },
            onSave = { date, days, onResult ->
                onSetDate(kind, date, days) { saved ->
                    if (saved) editing = null
                    onResult(saved)
                }
            },
        )
    }
}

@Composable
private fun AssetDateDialog(
    asset: Asset,
    kind: AssetDateKind,
    task: Task?,
    onDismiss: () -> Unit,
    onSave: (LocalDate?, List<Int>, (Boolean) -> Unit) -> Unit,
) {
    var date by rememberSaveable { mutableStateOf(task?.date) }
    var days by rememberSaveable {
        mutableStateOf(
            task?.remindBeforeOffsets?.map { it / MINUTES_PER_DAY }?.distinct()
                ?: if (kind == AssetDateKind.RENEWAL) listOf(30, 7, 0) else listOf(7, 0),
        )
    }
    var picker by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    val purchased = asset.purchaseDate
    val beforePurchase = kind != AssetDateKind.RENEWAL && purchased != null &&
        date?.isBefore(purchased) == true

    fun submit(value: LocalDate?) {
        saving = true
        failed = false
        onSave(value, days) { saved ->
            saving = false
            failed = !saved
        }
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(kind.label)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(enabled = !saving, onClick = { picker = true }) {
                    Text(
                        date?.let { stringResource(R.string.asset_date_selected, it.format(assetDateFormat)) }
                            ?: stringResource(R.string.asset_date_pick),
                    )
                }
                FlowRow {
                    quickDates(kind, purchased, task?.date).forEach { (labelRes, value) ->
                        TextButton(enabled = !saving, onClick = { date = value }) {
                            Text(stringResource(labelRes))
                        }
                    }
                }
                Text(
                    stringResource(R.string.asset_date_alerts, ReminderOffsets.MAX_COUNT),
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    dayChoices.forEach { choice ->
                        val selected = choice in days
                        FilterChip(
                            selected = selected,
                            enabled = !saving && (selected || days.size < ReminderOffsets.MAX_COUNT),
                            onClick = { days = if (selected) days - choice else days + choice },
                            label = {
                                Text(
                                    if (choice == 0) {
                                        stringResource(R.string.asset_date_same_day)
                                    } else {
                                        stringResource(R.string.asset_date_days_before, choice)
                                    },
                                )
                            },
                        )
                    }
                }
                if (beforePurchase || failed) {
                    Text(
                        text = stringResource(
                            if (beforePurchase) R.string.asset_date_before_purchase
                            else R.string.asset_date_save_failed,
                        ),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (task != null) {
                    TextButton(enabled = !saving, onClick = { submit(null) }) {
                        Text(stringResource(R.string.asset_date_remove))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !saving && date != null && days.isNotEmpty() && !beforePurchase,
                onClick = { submit(date) },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
    if (picker) {
        PlanAvailabilityDatePicker(
            date = date ?: purchased ?: LocalDate.now(),
            onDateChange = {
                date = it
                picker = false
            },
            onClose = { picker = false },
        )
    }
}

/** Satın alma tarihinden (yenilemede mevcut tarihten) sık kullanılan süreler. */
private fun quickDates(
    kind: AssetDateKind,
    purchased: LocalDate?,
    current: LocalDate?,
): List<Pair<Int, LocalDate>> = when (kind) {
    AssetDateKind.RETURN -> purchased?.let {
        listOf(
            R.string.asset_date_plus_14_days to it.plusDays(14),
            R.string.asset_date_plus_30_days to it.plusDays(30),
        )
    }.orEmpty()
    AssetDateKind.WARRANTY -> purchased?.let {
        listOf(
            R.string.asset_date_plus_1_year to it.plusYears(1),
            R.string.asset_date_plus_2_years to it.plusYears(2),
        )
    }.orEmpty()
    AssetDateKind.RENEWAL -> current?.let {
        listOf(
            R.string.asset_date_plus_1_month to it.plusMonths(1),
            R.string.asset_date_plus_1_year to it.plusYears(1),
        )
    }.orEmpty()
    AssetDateKind.MAINTENANCE -> emptyList()
}

private val AssetDateKind.label: Int
    get() = when (this) {
        AssetDateKind.RETURN -> R.string.asset_date_return
        AssetDateKind.WARRANTY -> R.string.asset_date_warranty
        AssetDateKind.RENEWAL -> R.string.asset_date_renewal
        AssetDateKind.MAINTENANCE -> R.string.maintenance_title
    }
