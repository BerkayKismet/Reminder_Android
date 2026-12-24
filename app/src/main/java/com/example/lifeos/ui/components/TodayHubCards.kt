package com.example.lifeos.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.BackupFreshness
import com.example.lifeos.domain.BackupFreshnessStatus
import com.example.lifeos.domain.NowSuggestion
import com.example.lifeos.domain.model.HealthHabitContext
import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.model.Task

@Composable
internal fun TodayLoadCard(
    estimatedLoadMinutes: Int,
    estimatedLoadTaskCount: Int,
    journal: JournalEntry?,
    onOpenJournal: () -> Unit,
    onOpenLifeReview: (() -> Unit)?,
    weeklyInsightTitle: String?,
    weeklyInsightBody: String?,
    rescheduleLines: List<String>,
    healthHabitContext: HealthHabitContext,
) {

    TodayHubCard(title = stringResource(R.string.today_load_title)) {
        if (estimatedLoadTaskCount > 0) {
            TodayBodyText(
                stringResource(
                    R.string.today_load_summary,
                    estimatedLoadMinutes,
                    estimatedLoadTaskCount,
                ),
            )
        } else {
            TodayBodyText(stringResource(R.string.today_load_empty))
        }

        Spacer(modifier = Modifier.height(12.dp))
        TodayGroupTitle(stringResource(R.string.today_journal_title))
        Spacer(modifier = Modifier.height(6.dp))
        if ((journal == null) || journal.body.isBlank()) {
            TodayBodyText(stringResource(R.string.today_journal_empty))
            TextButton(
                onClick = onOpenJournal,
                modifier = Modifier.padding(top = 2.dp),
            ) {
                Text(stringResource(R.string.today_journal_write))
            }
        } else {
            Text(
                text = journal.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenJournal),
            )
            TextButton(
                onClick = onOpenJournal,
                modifier = Modifier.padding(top = 2.dp),
            ) {
                Text(stringResource(R.string.today_journal_edit))
            }
        }

        if (weeklyInsightBody != null) {
            Spacer(modifier = Modifier.height(12.dp))
            TodayGroupTitle(
                weeklyInsightTitle ?: stringResource(R.string.weekly_insight_title),
            )
            Spacer(modifier = Modifier.height(6.dp))
            TodayBodyText(weeklyInsightBody)
            if (rescheduleLines.isEmpty()) {
                Text(
                    text = stringResource(R.string.reschedule_insight_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            } else {
                Text(
                    text = stringResource(R.string.reschedule_insight_title),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 6.dp),
                )
                rescheduleLines.forEach { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (weeklyInsightBody != null && onOpenLifeReview != null) {
            TextButton(onClick = onOpenLifeReview) {
                Text(stringResource(R.string.life_review_menu))
            }
        }

        if (healthHabitContext.enabled) {
            val healthLine = when {
                healthHabitContext.permissionNeeded ->
                    stringResource(R.string.today_health_permission)
                healthHabitContext.stepsToday != null -> {
                    val steps = healthHabitContext.stepsToday.toInt()
                    pluralStringResource(
                        R.plurals.today_health_steps,
                        steps,
                        steps,
                    )
                }
                else -> null
            }
            healthLine?.let { line ->
                Spacer(modifier = Modifier.height(10.dp))
                TodayBodyText(line)
            }
        }
    }
}

@Composable
internal fun TodayNowSuggestionCard(
    suggestion: NowSuggestion,
    hasBlockedTasks: Boolean,
    onRelaxFilters: (() -> Unit)?,
    onOpenHabitCalendar: (Task) -> Unit,
    onToggleHabit: (Long) -> Unit,
    onAdd: () -> Unit,
) {
    val habit = (suggestion as? NowSuggestion.ToggleHabit)?.habit
    TodayHubCard(title = stringResource(R.string.today_now_title)) {
        if (onRelaxFilters != null) {
            TodayBodyText(stringResource(R.string.today_focus_no_match))
            TextButton(onClick = onRelaxFilters) {
                Text(stringResource(R.string.today_focus_relax))
            }
        }
        if (habit != null) {
            TodayBodyText(stringResource(R.string.today_now_habit, habit.title))
            Row {
                TextButton(onClick = { onOpenHabitCalendar(habit) }) {
                    Text(stringResource(R.string.today_now_open))
                }
                TextButton(onClick = { onToggleHabit(habit.id) }) {
                    Text(stringResource(R.string.today_now_complete))
                }
            }
        } else if (onRelaxFilters == null) {
            if (hasBlockedTasks) {
                TodayBodyText(stringResource(R.string.today_now_blocked))
            } else {
                TodayBodyText(stringResource(R.string.today_now_empty))
                TextButton(onClick = onAdd) {
                    Text(stringResource(R.string.today_now_add))
                }
            }
        }
    }
}

@Composable
internal fun TodayStarterCard(
    showExamples: Boolean,
    onAddTask: () -> Unit,
    onShowExamples: () -> Unit,
    onRemoveExamples: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TodayHubCard(title = stringResource(R.string.today_starter_title), modifier = modifier) {
        if (showExamples) {
            TodayBodyText(stringResource(R.string.today_starter_examples_body))
            TodayStarterExample(stringResource(R.string.today_starter_example_task))
            TodayStarterExample(stringResource(R.string.today_starter_example_habit))
        }
        Button(onClick = onAddTask) {
            Text(stringResource(R.string.today_starter_add_task))
        }
        if (showExamples) {
            TextButton(onClick = onRemoveExamples) {
                Text(stringResource(R.string.today_starter_remove_examples))
            }
        } else {
            TextButton(onClick = onShowExamples) {
                Text(stringResource(R.string.today_starter_show_examples))
            }
        }
    }
}

@Composable
private fun TodayStarterExample(title: String) {
    var checked by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { checked = it },
            )
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(text = title, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun TodayBackupReminderCard(
    lastBackupAtEpochMillis: Long?,
    onOpenBackup: () -> Unit,
    onPostpone: () -> Unit,
    onMute: () -> Unit,
) {
    val body = when (BackupFreshness.status(lastBackupAtEpochMillis)) {
        BackupFreshnessStatus.NEVER ->
            stringResource(R.string.today_backup_remind_never)
        BackupFreshnessStatus.STALE ->
            stringResource(
                R.string.today_backup_remind_stale,
                BackupStatusLabels.formatBackupDate(checkNotNull(lastBackupAtEpochMillis)),
            )
        BackupFreshnessStatus.FRESH -> return
    }
    TodayHubCard(title = stringResource(R.string.today_backup_remind_title)) {
        TodayBodyText(body)
        TextButton(onClick = onOpenBackup) {
            Text(stringResource(R.string.today_backup_remind_action))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TextButton(onClick = onPostpone) {
                Text(stringResource(R.string.today_backup_remind_postpone))
            }
            TextButton(onClick = onMute) {
                Text(stringResource(R.string.today_backup_remind_mute))
            }
        }
    }
}

@Composable
internal fun TodayHubCard(
    title: String,
    modifier: Modifier = Modifier,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppSurface(modifier = modifier, contentPadding = 16.dp) {
        TodayGroupTitle(text = title, color = titleColor)
        Spacer(modifier = Modifier.height(8.dp))
        content()
    }
}

@Composable
internal fun TodayHubBlock(
    title: String,
    modifier: Modifier = Modifier,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        TodayGroupTitle(text = title, color = titleColor)
        Spacer(modifier = Modifier.height(6.dp))
        content()
    }
}

@Composable
internal fun TodayActionChip(
    label: String,
    onClick: () -> Unit,
    containerColor: Color,
    labelColor: Color,
) {
    AssistChip(
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
            )
        },
        shape = MaterialTheme.shapes.small,
        colors = AssistChipDefaults.assistChipColors(
            containerColor = containerColor,
            labelColor = labelColor,
        ),
        border = AssistChipDefaults.assistChipBorder(
            enabled = true,
            borderColor = Color.Transparent,
        ),
    )
}

@Composable
internal fun TodayGroupTitle(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = color,
    )
}

@Composable
internal fun TodayBodyText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
