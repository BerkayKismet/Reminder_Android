package com.example.lifeos.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.BackupFreshness
import com.example.lifeos.domain.BackupFreshnessStatus
import com.example.lifeos.domain.MedicationDoseCalculator
import com.example.lifeos.domain.NowSuggestion
import com.example.lifeos.domain.NowSuggestionRules
import com.example.lifeos.domain.TodayFocusRules
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.HealthHabitContext
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.MedicationDoseStatus
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.RoutineSlot
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TodayHabitStatus
import com.example.lifeos.domain.model.TodayHub

@Composable
fun TodayHubSection(
    hub: TodayHub,
    categories: List<Category>,
    onToggleHabit: (Long) -> Unit,
    onTaskCompleted: (Long, Boolean) -> Unit,
    onTaskClick: (Task) -> Unit,
    onPromoteNote: (Long) -> Unit,
    onApplyRoutine: (RoutineSlot) -> Unit,
    onAddKind: (LifeItemKind) -> Unit,
    modifier: Modifier = Modifier,
    onPostponeTomorrow: (Task) -> Unit = {},
    onPostponeThisEvening: (Task) -> Unit = {},
    onRescheduleOverdueToToday: () -> Unit = {},
    onRescheduleOverdueToTomorrow: () -> Unit = {},
    onMarkPersonContacted: (Long) -> Unit = {},
    onOpenPeople: () -> Unit = {},
    onOpenAssets: () -> Unit = {},
    onCreateMaintenanceReminder: (Long) -> Unit = {},
    onOpenJournal: () -> Unit = {},
    weeklyInsightTitle: String? = null,
    weeklyInsightBody: String? = null,
    rescheduleLines: List<String> = emptyList(),
    healthHabitContext: HealthHabitContext = HealthHabitContext(),
    /** Basit mod veya kullanıcı tercihi: ikincil şeritleri gizle. */
    urgentOnly: Boolean = false,
    onUrgentOnlyChange: (Boolean) -> Unit = {},
    /** İlk hafta: dialog yerine yaparak 3 adım. */
    showLearnByDoing: Boolean = false,
    learnAddDone: Boolean = false,
    learnCompleteDone: Boolean = false,
    learnBackupDone: Boolean = false,
    onLearnSkip: () -> Unit = {},
    /** Hiç aktif öğe yokken ilk 3 adım kartı. */
    showStarterGuide: Boolean = false,
    onOpenBackup: () -> Unit = {},
    /** Veri varken yedek yok/eskiyse nazik hatırlatma. */
    showBackupReminder: Boolean = false,
    lastBackupAtEpochMillis: Long? = null,
    onPostponeBackupReminder: () -> Unit = {},
    onMuteBackupReminder: () -> Unit = {},
    showEveningWindDownCard: Boolean = false,
    onOpenEveningWindDown: () -> Unit = {},
    /** OCR / Health / doz gibi derinlik; kapalıyken Bugün sade. */
    advancedLifeToolsEnabled: Boolean = false,
    onApplyStarterSetup: () -> Unit = {},
) {
    val showSecondary = !urgentOnly
    var showMoreChips by rememberSaveable { mutableStateOf(value = false) }
    var showLoadDetails by rememberSaveable { mutableStateOf(value = false) }
    var showLaterTasks by rememberSaveable { mutableStateOf(value = false) }
    val hasOpenWork = hub.overdueTasks.isNotEmpty() ||
        hub.todayTasks.any { !it.isCompleted } ||
        hub.todayEvents.any { !it.isCompleted } ||
        hub.habits.any { !it.isDoneForToday }
    val showTodayDone =
        !showLearnByDoing && !showStarterGuide && !showBackupReminder && !hasOpenWork
    val kindActions = listOf(
        LifeItemKind.TASK to R.string.kind_task,
        LifeItemKind.HABIT to R.string.kind_habit,
        LifeItemKind.EVENT to R.string.kind_event,
        LifeItemKind.NOTE to R.string.kind_note,
        LifeItemKind.REMINDER to R.string.kind_reminder,
    )
    val routineActions = listOf(
        RoutineSlot.MORNING to R.string.routine_morning,
        RoutineSlot.EVENING to R.string.routine_evening,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                TodayActionChip(
                    label = stringResource(
                        if (urgentOnly) {
                            R.string.today_show_all_chip
                        } else {
                            R.string.today_urgent_only_chip
                        },
                    ),
                    onClick = { onUrgentOnlyChange(!urgentOnly) },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        TodayNowSuggestionCard(
            suggestion = NowSuggestionRules.suggest(hub),
            onOpenTask = onTaskClick,
            onToggleHabit = onToggleHabit,
        ) { onAddKind(LifeItemKind.TASK) }

        if (showLearnByDoing) {
            TodayLearnByDoingCard(
                addDone = learnAddDone,
                completeDone = learnCompleteDone,
                backupDone = learnBackupDone,
                onAdd = { onAddKind(LifeItemKind.TASK) },
                onOpenBackup = onOpenBackup,
                onSkip = onLearnSkip,
            )
        } else if (showStarterGuide) {
            TodayStarterGuideCard(
                onApplyStarter = onApplyStarterSetup,
                onAddTask = { onAddKind(LifeItemKind.TASK) },
                onAddHabit = { onAddKind(LifeItemKind.HABIT) },
                onOpenBackup = onOpenBackup,
            )
        } else if (showBackupReminder) {
            TodayBackupReminderCard(
                lastBackupAtEpochMillis = lastBackupAtEpochMillis,
                onOpenBackup = onOpenBackup,
                onPostpone = onPostponeBackupReminder,
                onMute = onMuteBackupReminder,
            )
        }

        if (showSecondary) {
            Column(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    onClick = { showMoreChips = !showMoreChips },
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    Text(
                        stringResource(
                            if (showMoreChips) {
                                R.string.add_task_fewer_options
                            } else {
                                R.string.today_more_chips
                            },
                        ),
                    )
                }
                if (showMoreChips) {
                    Text(
                        text = stringResource(R.string.today_quick_add_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 10.dp),
                    ) {
                        items(kindActions, key = { [kind, _] -> kind.name }) { [kind, labelRes] ->
                            TodayActionChip(
                                label = stringResource(labelRes),
                                onClick = { onAddKind(kind) },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        items(routineActions, key = { [slot, _] -> slot.name }) { [slot, labelRes] ->
                            TodayActionChip(
                                label = stringResource(labelRes),
                                onClick = { onApplyRoutine(slot) },
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                labelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                }
            }
        }

        if (showTodayDone) {
            TodayHubCard(title = stringResource(R.string.today_done_title)) {
                TodayBodyText(stringResource(R.string.today_done_body))
                TextButton(onClick = onOpenJournal) {
                    Text(stringResource(R.string.today_done_journal))
                }
            }
        }

        if (showEveningWindDownCard) {
            TodayHubCard(title = stringResource(R.string.evening_wind_down_card_title)) {
                TodayBodyText(stringResource(R.string.evening_wind_down_card_body))
                TextButton(onClick = onOpenEveningWindDown) {
                    Text(stringResource(R.string.evening_wind_down_card_action))
                }
            }
        }

        TodayHubCard(title = stringResource(R.string.today_load_title)) {
            if (hub.estimatedLoadTaskCount > 0) {
                TodayBodyText(
                    stringResource(
                        R.string.today_load_summary,
                        hub.estimatedLoadMinutes,
                        hub.estimatedLoadTaskCount,
                    ),
                )
            } else {
                TodayBodyText(stringResource(R.string.today_load_empty))
            }

            TextButton(
                onClick = { showLoadDetails = !showLoadDetails },
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Text(
                    stringResource(
                        if (showLoadDetails) {
                            R.string.add_task_fewer_options
                        } else {
                            R.string.today_load_details
                        },
                    ),
                )
            }

            if (showSecondary && showLoadDetails) {
                Spacer(modifier = Modifier.height(12.dp))
                TodayGroupTitle(stringResource(R.string.today_journal_title))
                Spacer(modifier = Modifier.height(6.dp))
                val journal = hub.todayJournal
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
            }

            if (advancedLifeToolsEnabled && healthHabitContext.enabled) {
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

        if (hub.overdueTasks.isNotEmpty()) {
            TodayHubCard(
                title = stringResource(R.string.agenda_overdue, hub.overdueTasks.size),
                titleColor = MaterialTheme.colorScheme.error,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = onRescheduleOverdueToToday) {
                        Text(stringResource(R.string.reschedule_all_today))
                    }
                    TextButton(onClick = onRescheduleOverdueToTomorrow) {
                        Text(stringResource(R.string.reschedule_all_tomorrow))
                    }
                }
                hub.overdueTasks.forEach { task ->
                    TodayTaskRow(
                        task = task,
                        category = categories.find { (id) -> id == task.categoryId },
                        onCompleted = { onTaskCompleted(task.id, !task.isCompleted) },
                        onClick = { onTaskClick(task) },
                        onPostponeTomorrow = { onPostponeTomorrow(task) },
                    ) { onPostponeThisEvening(task) }
                }
            }
        }

        if (showSecondary && hub.contactDuePeople.isNotEmpty()) {
            TodayHubBlock(
                title = stringResource(
                    R.string.today_contact_due_title,
                    hub.contactDuePeople.size,
                ),
            ) {
                hub.contactDuePeople.take(5).forEach { person ->
                    ContactDueRow(
                        person = person,
                        onMarkContacted = { onMarkPersonContacted(person.id) },
                        onOpenPeople = onOpenPeople,
                    )
                }
                if (hub.contactDuePeople.size > 5) {
                    TextButton(onClick = onOpenPeople) {
                        Text(stringResource(R.string.people_menu))
                    }
                }
            }
        }

        if (showSecondary && hub.maintenanceDueAssets.isNotEmpty()) {
            TodayHubBlock(
                title = stringResource(
                    R.string.today_maintenance_due_title,
                    hub.maintenanceDueAssets.size,
                ),
            ) {
                hub.maintenanceDueAssets.take(5).forEach { asset ->
                    MaintenanceDueRow(
                        asset = asset,
                        onOpenAssets = onOpenAssets,
                    ) { onCreateMaintenanceReminder(asset.id) }
                }
                if (hub.maintenanceDueAssets.size > 5) {
                    TextButton(onClick = onOpenAssets) {
                        Text(stringResource(R.string.assets_menu))
                    }
                }
            }
        }

        TodayHubBlock(
            title = stringResource(R.string.today_habits_title, hub.habits.size),
        ) {
            if (hub.habits.isEmpty()) {
                TodayBodyText(stringResource(R.string.today_habits_empty))
            } else {
                hub.habits.forEach { status ->
                    HabitRow(
                        status = status,
                        category = categories.find { (id) -> id == status.habit.categoryId },
                        showMedicationDetails = advancedLifeToolsEnabled,
                        onToggle = { onToggleHabit(status.habit.id) },
                    ) { onTaskClick(status.habit) }
                }
            }
        }

        run {
            val openToday = hub.todayTasks.filter { !it.isCompleted }
            val doneToday = hub.todayTasks.filter { it.isCompleted }
            val focusSplit = TodayFocusRules.split(openToday)
            TodayHubBlock(
                title = stringResource(
                    R.string.today_focus_title,
                    focusSplit.focus.size,
                ),
            ) {
                if (hub.todayTasks.isEmpty()) {
                    TodayBodyText(stringResource(R.string.today_tasks_empty))
                } else {
                    focusSplit.focus.forEach { task ->
                        TodayTaskRow(
                            task = task,
                            category = categories.find { (id) -> id == task.categoryId },
                            onCompleted = { onTaskCompleted(task.id, !task.isCompleted) },
                            onClick = { onTaskClick(task) },
                            onPostponeTomorrow = { onPostponeTomorrow(task) },
                        ) { onPostponeThisEvening(task) }
                    }
                    if (focusSplit.later.isNotEmpty()) {
                        TextButton(
                            onClick = { showLaterTasks = !showLaterTasks },
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            Text(
                                stringResource(
                                    if (showLaterTasks) {
                                        R.string.today_later_hide
                                    } else {
                                        R.string.today_later_show
                                    },
                                ),
                            )
                        }
                        if (showLaterTasks) {
                            TodayGroupTitle(
                                stringResource(
                                    R.string.today_later_title,
                                    focusSplit.later.size,
                                ),
                            )
                            focusSplit.later.forEach { task ->
                                TodayTaskRow(
                                    task = task,
                                    category = categories.find { (id) -> id == task.categoryId },
                                    onCompleted = {
                                        onTaskCompleted(task.id, !task.isCompleted)
                                    },
                                    onClick = { onTaskClick(task) },
                                    onPostponeTomorrow = { onPostponeTomorrow(task) },
                                ) { onPostponeThisEvening(task) }
                            }
                        }
                    }
                    doneToday.forEach { task ->
                        TodayTaskRow(
                            task = task,
                            category = categories.find { (id) -> id == task.categoryId },
                            onCompleted = { onTaskCompleted(task.id, !task.isCompleted) },
                            onClick = { onTaskClick(task) },
                        )
                    }
                }
                if (hub.todayEvents.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    TodayGroupTitle(
                        stringResource(R.string.today_events_title, hub.todayEvents.size),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    hub.todayEvents.forEach { task ->
                        TodayTaskRow(
                            task = task,
                            category = categories.find { (id) -> id == task.categoryId },
                            onCompleted = { onTaskCompleted(task.id, !task.isCompleted) },
                            onClick = { onTaskClick(task) },
                        )
                    }
                }
            }
        }

        if (showSecondary && hub.inboxNotes.isNotEmpty()) {
            TodayHubBlock(
                title = stringResource(R.string.today_notes_title, hub.inboxNotes.size),
            ) {
                hub.inboxNotes.forEach { note ->
                    NoteRow(
                        note = note,
                        category = categories.find { (id) -> id == note.categoryId },
                        onPromote = { onPromoteNote(note.id) },
                    ) { onTaskClick(note) }
                }
            }
        }

        if (showSecondary && hub.contextReminders.isNotEmpty()) {
            TodayHubBlock(
                title = stringResource(
                    R.string.today_context_title,
                    hub.contextReminders.size,
                ),
            ) {
                hub.contextReminders.forEach { reminder ->
                    val contextSubtitle = when (reminder.contextTrigger) {
                        ContextTriggerType.WIFI -> reminder.wifiSsid
                        ContextTriggerType.BLUETOOTH -> reminder.bluetoothName
                        ContextTriggerType.ARRIVE,
                        ContextTriggerType.EXIT,
                        -> reminder.placeLabel
                        ContextTriggerType.NONE -> null
                    }
                    TodayTaskRow(
                        task = reminder,
                        category = categories.find { (id) -> id == reminder.categoryId },
                        subtitleOverride = contextSubtitle,
                        onCompleted = { onTaskCompleted(reminder.id, !reminder.isCompleted) },
                        onClick = { onTaskClick(reminder) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayNowSuggestionCard(
    suggestion: NowSuggestion,
    onOpenTask: (Task) -> Unit,
    onToggleHabit: (Long) -> Unit,
    onAdd: () -> Unit,
) {
    val [body, actionLabel, action] = when (suggestion) {
        is NowSuggestion.OpenTask -> Triple(
            stringResource(
                if (suggestion.overdue) {
                    R.string.today_now_overdue
                } else {
                    R.string.today_now_task
                },
                suggestion.task.title,
            ),
            stringResource(R.string.today_now_open),
        ) { onOpenTask(suggestion.task) }
        is NowSuggestion.ToggleHabit -> Triple(
            stringResource(R.string.today_now_habit, suggestion.habit.title),
            stringResource(R.string.today_now_complete),
        ) { onToggleHabit(suggestion.habit.id) }
        NowSuggestion.AddSomething -> Triple(
            stringResource(R.string.today_now_empty),
            stringResource(R.string.today_now_add),
            onAdd,
        )
    }
    TodayHubCard(title = stringResource(R.string.today_now_title)) {
        TodayBodyText(body)
        TextButton(onClick = action) {
            Text(actionLabel)
        }
    }
}

@Composable
private fun TodayLearnByDoingCard(
    addDone: Boolean,
    completeDone: Boolean,
    backupDone: Boolean,
    onAdd: () -> Unit,
    onOpenBackup: () -> Unit,
    onSkip: () -> Unit,
) {
    TodayHubCard(title = stringResource(R.string.today_learn_title)) {
        TodayBodyText(stringResource(R.string.today_learn_body))
        Spacer(modifier = Modifier.height(8.dp))
        LearnStepRow(
            label = stringResource(R.string.today_learn_step_add),
            done = addDone,
            onClick = onAdd,
        )
        LearnStepRow(
            label = stringResource(R.string.today_learn_step_complete),
            done = completeDone,
        ) {}
        LearnStepRow(
            label = stringResource(R.string.today_learn_step_backup),
            done = backupDone,
            onClick = onOpenBackup,
        )
        TextButton(onClick = onSkip) {
            Text(stringResource(R.string.today_learn_skip))
        }
    }
}

@Composable
private fun LearnStepRow(
    label: String,
    done: Boolean,
    onClick: () -> Unit,
) {
    val text = if (done) {
        "$label · ${stringResource(R.string.today_learn_step_done)}"
    } else {
        label
    }
    TextButton(
        onClick = onClick,
        enabled = !done,
    ) {
        Text(text)
    }
}

@Composable
private fun TodayStarterGuideCard(
    onApplyStarter: () -> Unit,
    onAddTask: () -> Unit,
    onAddHabit: () -> Unit,
    onOpenBackup: () -> Unit,
) {
    TodayHubCard(title = stringResource(R.string.today_starter_title)) {
        TodayBodyText(stringResource(R.string.today_starter_body))
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(onClick = onApplyStarter) {
            Text(stringResource(R.string.today_starter_apply))
        }
        TextButton(onClick = onAddTask) {
            Text(stringResource(R.string.today_starter_step_task))
        }
        TextButton(onClick = onAddHabit) {
            Text(stringResource(R.string.today_starter_step_habit))
        }
        TextButton(onClick = onOpenBackup) {
            Text(stringResource(R.string.today_starter_step_backup))
        }
    }
}

@Composable
private fun TodayBackupReminderCard(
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
private fun TodayHubCard(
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
private fun TodayHubBlock(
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
private fun TodayActionChip(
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
private fun TodayGroupTitle(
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
private fun TodayBodyText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun HabitRow(
    status: TodayHabitStatus,
    category: Category?,
    showMedicationDetails: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (status.isDoneForToday) 0.62f else 1f }
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onToggle) {
            Icon(
                imageVector = if (status.isDoneForToday) {
                    Icons.Outlined.CheckCircle
                } else {
                    Icons.Outlined.RadioButtonUnchecked
                },
                contentDescription = stringResource(R.string.habit_toggle_cd),
                tint = if (status.isDoneForToday) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = status.habit.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (status.isDoneForToday) {
                    TextDecoration.LineThrough
                } else {
                    TextDecoration.None
                },
            )
            val medicationStatusLabel = if (
        showMedicationDetails &&
        status.habit.isMedication &&
        !status.isDoneForToday
    ) {
                when (MedicationDoseCalculator.status(status)) {
                    MedicationDoseStatus.UPCOMING ->
                        stringResource(R.string.medication_status_upcoming)
                    MedicationDoseStatus.DUE ->
                        stringResource(R.string.medication_status_due)
                    MedicationDoseStatus.MISSED ->
                        stringResource(R.string.medication_status_missed)
                    MedicationDoseStatus.TAKEN ->
                        stringResource(R.string.medication_status_taken)
                    MedicationDoseStatus.NONE -> ""
                }
            } else {
                ""
            }
            val subtitle = buildString {
                category?.let { append(it.icon); append(' '); append(it.name) }
                if (status.hasWeeklyTarget) {
                    if (isNotEmpty()) append(" · ")
                    append(
                        stringResource(
                            R.string.habit_week_progress,
                            status.weekDaysDone,
                            status.targetPerWeek,
                        ),
                    )
                    if (status.isWeekGoalMet) {
                        append(" · ")
                        append(stringResource(R.string.habit_week_goal_met))
                    }
                } else {
                    if (isNotEmpty()) append(" · ")
                    append("${status.completionCount}/${status.targetPerDay}")
                }
                if (status.streakDays > 0) {
                    if (isNotEmpty()) append(" · ")
                    append(stringResource(R.string.habit_streak_days, status.streakDays))
                }
                status.habit.doseLabel?.takeIf {
            showMedicationDetails && status.habit.isMedication
        }?.let { dose ->
                    if (isNotEmpty()) append(" · ")
                    append(dose)
                }
                if (medicationStatusLabel.isNotEmpty()) {
                    if (isNotEmpty()) append(" · ")
                    append(medicationStatusLabel)
                }
            }
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun NoteRow(
    note: Task,
    category: Category?,
    onPromote: () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = note.title,
                style = MaterialTheme.typography.bodyLarge,
            )
            val meta = buildList {
                category?.let { add("${it.icon} ${it.name}") }
                if (note.description.isNotBlank()) {
                    add(note.description.take(48))
                }
            }.joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = onPromote) {
            Icon(
                imageVector = Icons.Outlined.TaskAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(stringResource(R.string.note_promote_to_task))
        }
    }
}

@Composable
private fun ContactDueRow(
    person: Person,
    onMarkContacted: () -> Unit,
    onOpenPeople: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenPeople)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = person.displayName,
                style = MaterialTheme.typography.bodyLarge,
            )
            person.relationLabel?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = onMarkContacted) {
            Text(stringResource(R.string.person_mark_contacted))
        }
    }
}

@Composable
private fun MaintenanceDueRow(
    asset: Asset,
    onOpenAssets: () -> Unit,
    onCreateReminder: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenAssets)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = asset.displayName,
                style = MaterialTheme.typography.bodyLarge,
            )
            asset.nextMaintenanceAt?.let { next ->
                Text(
                    text = next.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = onCreateReminder) {
            Text(stringResource(R.string.asset_create_maintenance))
        }
    }
}

@Composable
private fun TodayTaskRow(
    task: Task,
    category: Category?,
    onCompleted: () -> Unit,
    onClick: () -> Unit,
    subtitleOverride: String? = null,
    onPostponeTomorrow: (() -> Unit)? = null,
    onPostponeThisEvening: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (task.isCompleted) 0.62f else 1f }
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onCompleted) {
            Icon(
                imageVector = if (task.isCompleted) {
                    Icons.Outlined.CheckCircle
                } else {
                    Icons.Outlined.RadioButtonUnchecked
                },
                contentDescription = stringResource(R.string.notification_complete),
                tint = if (task.isCompleted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (task.isCompleted) {
                    TextDecoration.LineThrough
                } else {
                    TextDecoration.None
                },
            )
            val meta = buildList {
                category?.let { add("${it.icon} ${it.name}") }
                if (!subtitleOverride.isNullOrBlank()) {
                    add(subtitleOverride)
                } else {
                    add(task.notificationTime.toString().take(5))
                }
            }.joinToString(" · ")
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!task.isCompleted &&
            ((onPostponeThisEvening != null) || (onPostponeTomorrow != null))
        ) {
            Column(horizontalAlignment = Alignment.End) {
                onPostponeThisEvening?.let { postponeEvening ->
                    TextButton(onClick = postponeEvening) {
                        Text(stringResource(R.string.reschedule_this_evening))
                    }
                }
                onPostponeTomorrow?.let { postponeTomorrow ->
                    TextButton(onClick = postponeTomorrow) {
                        Text(stringResource(R.string.reschedule_tomorrow))
                    }
                }
            }
        }
    }
}
