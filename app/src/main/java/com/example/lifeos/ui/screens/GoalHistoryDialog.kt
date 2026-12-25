package com.example.lifeos.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.GoalHistory
import com.example.lifeos.domain.GoalHistoryPoint
import com.example.lifeos.domain.GoalProgress
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GoalProgressEntry
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale

private val goalLocale = Locale.forLanguageTag("tr-TR")

internal fun formatGoalAmount(amount: Number): String =
    NumberFormat.getIntegerInstance(goalLocale).format(amount)

internal val goalDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd.MM.uuuu", goalLocale)
        .withResolverStyle(ResolverStyle.STRICT)

internal fun parseGoalDate(value: String): LocalDate? = try {
    LocalDate.parse(value.trim(), goalDateFormatter)
} catch (_: DateTimeParseException) {
    null
}

@Composable
internal fun GoalHistoryDialog(
    goal: Goal,
    progress: GoalProgress,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (Goal, (Boolean) -> Unit) -> Unit,
) {
    val lastDay = minOf(today, GoalHistory.deadline(goal) ?: today)
    var dateInput by rememberSaveable(goal.id) { mutableStateOf(lastDay.format(goalDateFormatter)) }
    var amountInput by rememberSaveable(goal.id) { mutableStateOf("") }
    var originalDate by rememberSaveable(goal.id) { mutableStateOf<String?>(null) }
    var originalAmount by rememberSaveable(goal.id) { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val original = originalDate?.let { GoalProgressEntry(LocalDate.parse(it), originalAmount) }
    val date = parseGoalDate(dateInput)
    val amount = amountInput.toIntOrNull()?.takeIf { it > 0 }
    val invalidDate = date == null || date !in goal.startDate..lastDay
    val duplicate = goal.progressHistory.any { it.date == date && it.date != original?.date }
    val changed = original != null && original !in goal.progressHistory
    val points = remember(goal, today) { GoalHistory.points(goal, today) }
    val unit = goal.metricUnit ?: stringResource(R.string.goal_default_unit)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(R.string.goal_history_title)) },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(goal.title, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(
                        R.string.goal_progress_label,
                        formatGoalAmount(progress.numerator),
                        formatGoalAmount(progress.denominator),
                    ))
                }
                if (points.isNotEmpty()) {
                    item {
                        Text(stringResource(R.string.goal_history_graph, formatGoalAmount(points.last().total), unit))
                        GoalHistoryChart(points, goal.startDate, lastDay, goal.metricTarget)
                    }
                }
                item {
                    OutlinedTextField(
                        value = dateInput,
                        onValueChange = { dateInput = it },
                        enabled = !saving,
                        label = { Text(stringResource(R.string.goal_history_date)) },
                        supportingText = {
                            Text(stringResource(when {
                                invalidDate -> R.string.goal_history_date_invalid
                                duplicate -> R.string.goal_history_duplicate
                                else -> R.string.goal_date_format
                            }))
                        },
                        isError = invalidDate || duplicate,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        enabled = !saving,
                        label = { Text(stringResource(R.string.goal_history_amount)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = amountInput.isNotEmpty() && amount == null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (failed || changed) {
                    item {
                        Text(
                            stringResource(if (changed) R.string.goal_history_changed else R.string.goal_save_failed),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                items(goal.progressHistory.sortedByDescending { it.date }, key = { it.date.toEpochDay() }) { entry ->
                    TextButton(
                        enabled = !saving,
                        onClick = {
                            originalAmount = entry.amount
                            originalDate = entry.date.toString()
                            dateInput = entry.date.format(goalDateFormatter)
                            amountInput = entry.amount.toString()
                            failed = false
                            scope.launch { listState.animateScrollToItem(if (points.isEmpty()) 1 else 2) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(
                            R.string.goal_history_entry,
                            entry.date.format(goalDateFormatter),
                            formatGoalAmount(entry.amount),
                            unit,
                        ))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !saving && !invalidDate && !duplicate && !changed && amount != null,
                onClick = {
                    if (date == null || amount == null) return@Button
                    saving = true
                    failed = false
                    val entries = goal.progressHistory.filterNot { it.date == original?.date } +
                        GoalProgressEntry(date, amount)
                    onSave(goal.copy(progressHistory = entries)) { success ->
                        saving = false
                        failed = !success
                        if (success) {
                            originalDate = null
                            amountInput = ""
                            dateInput = lastDay.format(goalDateFormatter)
                        }
                    }
                },
            ) {
                Text(stringResource(
                    if (original == null) R.string.goal_history_add else R.string.goal_history_edit,
                ))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun GoalHistoryChart(
    points: List<GoalHistoryPoint>,
    startDate: LocalDate,
    endDate: LocalDate,
    target: Int,
) {
    val line = MaterialTheme.colorScheme.primary
    val baseline = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(88.dp)) {
        val inset = 4.dp.toPx()
        val width = (size.width - inset * 2).coerceAtLeast(0f)
        val height = (size.height - inset * 2).coerceAtLeast(0f)
        val bottom = size.height - inset
        val firstDay = startDate.toEpochDay()
        val span = endDate.toEpochDay() - firstDay
        val max = maxOf(points.last().total, target.toLong()).toDouble()
        drawLine(baseline, Offset(inset, bottom), Offset(inset + width, bottom))
        var previous: Offset? = null
        points.forEach { point ->
            val fraction = if (span == 0L) 0.5 else (point.date.toEpochDay() - firstDay).toDouble() / span
            val position = Offset(
                x = inset + width * fraction.toFloat(),
                y = bottom - height * (point.total / max).toFloat(),
            )
            previous?.let { drawLine(line, it, position, strokeWidth = 2.dp.toPx()) }
            drawCircle(line, radius = 3.dp.toPx(), center = position)
            previous = position
        }
    }
}
