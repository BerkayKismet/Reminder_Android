package com.example.lifeos.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.BackupFreshness
import com.example.lifeos.domain.BackupFreshnessStatus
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

    TodayCollapsibleCard(title = stringResource(R.string.today_load_title)) {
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
    /** Null ise öneri, önkoşul bekleyen görevleri açıklar. */
    habit: Task?,
    onOpenHabitCalendar: (Task) -> Unit,
    onToggleHabit: (Long) -> Unit,
) {
    TodayHubCard(title = stringResource(R.string.today_now_title)) {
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
        } else {
            TodayBodyText(stringResource(R.string.today_now_blocked))
        }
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
    val title = stringResource(R.string.today_backup_remind_title)
    TodayHubCard(
        title = title,
        trailing = {
            TodayMenuButton(
                contentDescription = stringResource(R.string.task_actions, title),
                actions = listOf(
                    stringResource(R.string.today_backup_remind_postpone) to onPostpone,
                    stringResource(R.string.today_backup_remind_mute) to onMute,
                ),
            )
        },
    ) {
        TodayBodyText(body)
        TextButton(onClick = onOpenBackup) {
            Text(stringResource(R.string.today_backup_remind_action))
        }
    }
}

@Composable
internal fun TodayHubCard(
    title: String,
    modifier: Modifier = Modifier,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppSurface(modifier = modifier, contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TodayGroupTitle(text = title, color = titleColor, modifier = Modifier.weight(1f))
            trailing?.invoke()
        }
        Spacer(modifier = Modifier.height(8.dp))
        content()
    }
}

/** İkincil bölümler kapalı başlar; başlık ne beklediğini tek satırda söyler. */
@Composable
internal fun TodayCollapsibleCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val state = stringResource(if (expanded) R.string.section_expanded else R.string.section_collapsed)
    AppSurface(modifier = modifier, contentPadding = 0.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { expanded = !expanded }
                .semantics { stateDescription = state }
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TodayGroupTitle(text = title, modifier = Modifier.weight(1f))
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (expanded) {
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                content = content,
            )
        }
    }
}

@Composable
internal fun TodayMenuButton(
    contentDescription: String,
    actions: List<Pair<String, () -> Unit>>,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TodayActionsMenu(expanded, actions) { expanded = false }
    }
}

@Composable
internal fun TodayActionsMenu(
    expanded: Boolean,
    actions: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
    ) {
        actions.forEach { action ->
            DropdownMenuItem(
                text = { Text(action.first) },
                onClick = {
                    onDismiss()
                    action.second()
                },
            )
        }
    }
}

@Composable
internal fun TodayToolChip(label: String, onClick: () -> Unit) {
    AssistChip(onClick = onClick, label = { Text(label) })
}

@Composable
internal fun TodayGroupTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Text(
        text = text,
        modifier = modifier.semantics { heading() },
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
