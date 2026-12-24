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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.ui.routine.PersonalRoutineEntry
import com.example.lifeos.domain.BackupFreshness
import com.example.lifeos.domain.BackupFreshnessStatus
import com.example.lifeos.domain.MedicationDoseCalculator
import com.example.lifeos.domain.NowSuggestion
import com.example.lifeos.domain.NowSuggestionRules
import com.example.lifeos.domain.TodayFocusFilter
import com.example.lifeos.domain.TodayFocusRules
import com.example.lifeos.domain.WeeklyDistributionPlanner
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.HealthHabitContext
import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.MedicationDoseStatus
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.RoutineSlot
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TodayHabitStatus
import com.example.lifeos.domain.model.TodayHub
import com.example.lifeos.domain.model.TodaySection
import com.example.lifeos.ui.TodayFocusState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun TodayHubSection(
    hub: TodayHub,
    categories: List<Category>,
    onToggleHabit: (Long) -> Unit,
    onOpenHabitCalendar: (Task) -> Unit,
    onTaskCompleted: (Long, Boolean) -> Unit,
    onTaskClick: (Task) -> Unit,
    onPromoteNote: (Long) -> Unit,
    onApplyRoutine: (RoutineSlot) -> Unit,
    onAddKind: (LifeItemKind) -> Unit,
    modifier: Modifier = Modifier,
    onPostponeTomorrow: (Task) -> Unit = {},
    onPostponeThisEvening: (Task) -> Unit = {},
    onPlanUndatedToday: (Task) -> Unit = {},
    onPlanUndatedTomorrow: (Task) -> Unit = {},
    onProcessUndatedInbox: (() -> Unit)? = null,
    onRescheduleOverdueToToday: () -> Unit = {},
    onRescheduleOverdueToTomorrow: () -> Unit = {},
    onOpenWeeklyDistribution: (() -> Unit)? = null,
    onMarkPersonContacted: (Long) -> Unit = {},
    onOpenPeople: () -> Unit = {},
    onOpenAssets: () -> Unit = {},
    onCreateMaintenanceReminder: (Long) -> Unit = {},
    onOpenJournal: () -> Unit = {},
    onOpenNotebooks: (() -> Unit)? = null,
    onOpenLifeReview: (() -> Unit)? = null,
    weeklyInsightTitle: String? = null,
    weeklyInsightBody: String? = null,
    rescheduleLines: List<String> = emptyList(),
    healthHabitContext: HealthHabitContext = HealthHabitContext(),
    onOpenBackup: () -> Unit = {},
    /** Veri varken yedek yok/eskiyse nazik hatırlatma. */
    showBackupReminder: Boolean = false,
    lastBackupAtEpochMillis: Long? = null,
    onPostponeBackupReminder: () -> Unit = {},
    onMuteBackupReminder: () -> Unit = {},
    onOpenPlaceOuting: (() -> Unit)? = null,
    showEveningWindDownCard: Boolean = false,
    onOpenEveningWindDown: () -> Unit = {},
    todayFocus: TodayFocusState? = null,
    onSaveTodayFocus: (LocalDate, List<Long>) -> Unit = { _, _ -> },
    sectionOrder: List<TodaySection> = TodaySection.defaultOrder,
    planningContent: @Composable () -> Unit = {},
) {
    val date = todayFocus?.date?.toEpochDay()
    var maxMinutes by rememberSaveable(date) { mutableStateOf<Int?>(null) }
    var maxEnergy by rememberSaveable(date) { mutableStateOf<String?>(null) }
    val filter = TodayFocusFilter(maxMinutes, maxEnergy)
    val relaxFilters = {
        maxMinutes = null
        maxEnergy = null
    }
    val openPrerequisites = todayFocus?.openPrerequisites ?: TodayFocusRules.openPrerequisites(
        hub.todayTasks + hub.overdueTasks,
        hub.todayTasks + hub.overdueTasks,
    )
    val suggestion = NowSuggestionRules.suggest(hub, todayFocus?.pinnedIds.orEmpty(), filter, openPrerequisites)
    val suggestedTask = suggestion as? NowSuggestion.OpenTask
    val hasOpenWork = hub.overdueTasks.isNotEmpty() ||
        hub.undatedInbox.isNotEmpty() ||
        hub.todayTasks.any { !it.isCompleted } ||
        hub.todayEvents.any { !it.isCompleted } ||
        hub.habits.any { it.needsCompletion }
    val showTodayDone = !showBackupReminder && !hasOpenWork

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        sectionOrder.forEach { section ->
            key(section) {
                when (section) {
                    TodaySection.PLANNING -> planningContent()
                    TodaySection.NOW -> {
                        if (suggestedTask == null) {
                            TodayNowSuggestionCard(
                                suggestion = suggestion,
                                hasBlockedTasks = openPrerequisites.isNotEmpty(),
                                onRelaxFilters = relaxFilters.takeIf { filter.isActive },
                                onOpenHabitCalendar = onOpenHabitCalendar,
                                onToggleHabit = onToggleHabit,
                            ) { onAddKind(LifeItemKind.TASK) }
                        }
                    }
                    TodaySection.BACKUP -> {
                        if (showBackupReminder) {
                            TodayBackupReminderCard(
                                lastBackupAtEpochMillis = lastBackupAtEpochMillis,
                                onOpenBackup = onOpenBackup,
                                onPostpone = onPostponeBackupReminder,
                                onMute = onMuteBackupReminder,
                            )
                        }
                    }
                    TodaySection.QUICK_ACTIONS -> {
                        TodayQuickActions(
                            onAddKind = onAddKind,
                            onApplyRoutine = onApplyRoutine,
                        )
                    }
                    TodaySection.ROUTINES -> {
                        PersonalRoutineEntry()
                    }
                    TodaySection.PLACE_OUTING -> {
                        if (onOpenPlaceOuting != null) {
                            TextButton(onClick = onOpenPlaceOuting) {
                                Text(stringResource(R.string.place_outing_title))
                            }
                        }
                    }
                    TodaySection.DONE -> {
                        if (showTodayDone) {
                            TodayHubCard(title = stringResource(R.string.today_done_title)) {
                                TodayBodyText(stringResource(R.string.today_done_body))
                                TextButton(onClick = onOpenJournal) {
                                    Text(stringResource(R.string.today_done_journal))
                                }
                            }
                        }
                    }
                    TodaySection.EVENING -> {
                        if (showEveningWindDownCard) {
                            TodayHubCard(title = stringResource(R.string.evening_wind_down_card_title)) {
                                TodayBodyText(stringResource(R.string.evening_wind_down_card_body))
                                TextButton(onClick = onOpenEveningWindDown) {
                                    Text(stringResource(R.string.evening_wind_down_card_action))
                                }
                            }
                        }
                    }
                    TodaySection.SUMMARY -> {
                        TodayLoadCard(
                            estimatedLoadMinutes = hub.estimatedLoadMinutes,
                            estimatedLoadTaskCount = hub.estimatedLoadTaskCount,
                            journal = hub.todayJournal,
                            onOpenJournal = onOpenJournal,
                            onOpenLifeReview = onOpenLifeReview,
                            weeklyInsightTitle = weeklyInsightTitle,
                            weeklyInsightBody = weeklyInsightBody,
                            rescheduleLines = rescheduleLines,
                            healthHabitContext = healthHabitContext,
                        )
                    }
                    TodaySection.OVERDUE -> {
                        TodayOverdueSection(
                            overdueTasks = hub.overdueTasks,
                            suggestedTaskId = suggestedTask?.takeIf { it.overdue }?.task?.id,
                            filter = filter,
                            openPrerequisites = openPrerequisites,
                            categories = categories,
                            onRescheduleOverdueToToday = onRescheduleOverdueToToday,
                            onRescheduleOverdueToTomorrow = onRescheduleOverdueToTomorrow,
                            onOpenWeeklyDistribution = onOpenWeeklyDistribution,
                            onTaskCompleted = onTaskCompleted,
                            onTaskClick = onTaskClick,
                            onPostponeTomorrow = onPostponeTomorrow,
                            onPostponeThisEvening = onPostponeThisEvening,
                        )
                    }
                    TodaySection.INBOX -> {
                        TodayUndatedInboxSection(
                            tasks = hub.undatedInbox,
                            categories = categories,
                            onTaskCompleted = onTaskCompleted,
                            onTaskClick = onTaskClick,
                            onPlanToday = onPlanUndatedToday,
                            onPlanTomorrow = onPlanUndatedTomorrow,
                            onProcessInbox = onProcessUndatedInbox,
                        )
                    }
                    TodaySection.CONTACT -> {
                        TodayContactSection(
                            people = hub.contactDuePeople,
                            onMarkPersonContacted = onMarkPersonContacted,
                            onOpenPeople = onOpenPeople,
                        )
                    }
                    TodaySection.MAINTENANCE -> {
                        TodayMaintenanceSection(
                            assets = hub.maintenanceDueAssets,
                            onOpenAssets = onOpenAssets,
                            onCreateMaintenanceReminder = onCreateMaintenanceReminder,
                        )
                    }
                    TodaySection.HABITS -> {
                        TodayHabitsSection(
                            habits = hub.habits,
                            categories = categories,
                            onToggleHabit = onToggleHabit,
                            onOpenHabitCalendar = onOpenHabitCalendar,
                            onTaskClick = onTaskClick,
                        )
                    }
                    TodaySection.TASKS_AND_EVENTS -> {
                        TodayTasksAndEventsSection(
                            tasks = hub.todayTasks,
                            events = hub.todayEvents,
                            todayFocus = todayFocus,
                            openPrerequisites = openPrerequisites,
                            filter = filter,
                            onMinutesChange = { maxMinutes = it },
                            onEnergyChange = { maxEnergy = it },
                            onRelaxFilters = relaxFilters,
                            onSaveTodayFocus = onSaveTodayFocus,
                            suggestedTaskId = suggestedTask?.takeUnless { it.overdue }?.task?.id,
                            categories = categories,
                            onTaskCompleted = onTaskCompleted,
                            onTaskClick = onTaskClick,
                            onPostponeTomorrow = onPostponeTomorrow,
                            onPostponeThisEvening = onPostponeThisEvening,
                        )
                    }
                    TodaySection.NOTEBOOKS -> {
                        if (onOpenNotebooks != null) {
                            TextButton(onClick = onOpenNotebooks) { Text(stringResource(R.string.notebooks_title)) }
                        }
                    }
                    TodaySection.NOTES -> {
                        TodayNotesSection(
                            notes = hub.inboxNotes,
                            categories = categories,
                            onPromoteNote = onPromoteNote,
                            onTaskClick = onTaskClick,
                        )
                    }
                    TodaySection.CONTEXT_REMINDERS -> {
                        TodayContextRemindersSection(
                            reminders = hub.contextReminders,
                            categories = categories,
                            onTaskClick = onTaskClick,
                            onTaskCompleted = onTaskCompleted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayQuickActions(
    onAddKind: (LifeItemKind) -> Unit,
    onApplyRoutine: (RoutineSlot) -> Unit,
) {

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

    Column(modifier = Modifier.fillMaxWidth()) {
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

@Composable
private fun TodayLoadCard(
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
private fun TodayOverdueSection(
    overdueTasks: List<Task>,
    suggestedTaskId: Long?,
    filter: TodayFocusFilter,
    openPrerequisites: Map<Long, List<Task>>,
    categories: List<Category>,
    onRescheduleOverdueToToday: () -> Unit,
    onRescheduleOverdueToTomorrow: () -> Unit,
    onOpenWeeklyDistribution: (() -> Unit)?,
    onTaskCompleted: (Long, Boolean) -> Unit,
    onTaskClick: (Task) -> Unit,
    onPostponeTomorrow: (Task) -> Unit,
    onPostponeThisEvening: (Task) -> Unit,
) {
    if (overdueTasks.isNotEmpty()) {
        TodayHubCard(
            title = stringResource(R.string.agenda_overdue, overdueTasks.size),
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
            val today = LocalDate.now()
            if (onOpenWeeklyDistribution != null &&
                overdueTasks.any { WeeklyDistributionPlanner.canDistribute(it, today) }
            ) {
                TextButton(onClick = onOpenWeeklyDistribution) {
                    Text(stringResource(R.string.weekly_distribution_title))
                }
            }
            overdueTasks.forEach { task ->
                TodayTaskRow(
                    task = task,
                    category = categories.find { (id) -> id == task.categoryId },
                    isSuggested = task.id == suggestedTaskId,
                    focusReason = if (task.id == suggestedTaskId) {
                        todayFocusReason(task, filter, pinned = false)
                    } else {
                        todayBlockedReason(openPrerequisites[task.id])
                    },
                    showDate = true,
                    onCompleted = { onTaskCompleted(task.id, !task.isCompleted) },
                    onClick = { onTaskClick(task) },
                    onPostponeTomorrow = { onPostponeTomorrow(task) },
                ) { onPostponeThisEvening(task) }
            }
        }
    }
}

@Composable
private fun TodayContactSection(
    people: List<Person>,
    onMarkPersonContacted: (Long) -> Unit,
    onOpenPeople: () -> Unit,
) {
    if (people.isNotEmpty()) {
        TodayHubBlock(
            title = stringResource(
                R.string.today_contact_due_title,
                people.size,
            ),
        ) {
            people.take(5).forEach { person ->
                ContactDueRow(
                    person = person,
                    onMarkContacted = { onMarkPersonContacted(person.id) },
                    onOpenPeople = onOpenPeople,
                )
            }
            if (people.size > 5) {
                TextButton(onClick = onOpenPeople) {
                    Text(stringResource(R.string.people_menu))
                }
            }
        }
    }
}

@Composable
private fun TodayMaintenanceSection(
    assets: List<Asset>,
    onOpenAssets: () -> Unit,
    onCreateMaintenanceReminder: (Long) -> Unit,
) {
    if (assets.isNotEmpty()) {
        TodayHubBlock(
            title = stringResource(
                R.string.today_maintenance_due_title,
                assets.size,
            ),
        ) {
            assets.take(5).forEach { asset ->
                MaintenanceDueRow(
                    asset = asset,
                    onOpenAssets = onOpenAssets,
                ) { onCreateMaintenanceReminder(asset.id) }
            }
            if (assets.size > 5) {
                TextButton(onClick = onOpenAssets) {
                    Text(stringResource(R.string.assets_menu))
                }
            }
        }
    }
}

@Composable
private fun TodayHabitsSection(
    habits: List<TodayHabitStatus>,
    categories: List<Category>,
    onToggleHabit: (Long) -> Unit,
    onOpenHabitCalendar: (Task) -> Unit,
    onTaskClick: (Task) -> Unit,
) {
    TodayHubBlock(
        title = stringResource(R.string.today_habits_title, habits.size),
    ) {
        if (habits.isEmpty()) {
            TodayBodyText(stringResource(R.string.today_habits_empty))
        } else {
            habits.forEach { status ->
                HabitRow(
                    status = status,
                    category = categories.find { (id) -> id == status.habit.categoryId },
                    onToggle = { onToggleHabit(status.habit.id) },
                    onOpenCalendar = { onOpenHabitCalendar(status.habit) },
                ) { onTaskClick(status.habit) }
            }
        }
    }
}

@Composable
private fun TodayTasksAndEventsSection(
    tasks: List<Task>,
    events: List<Task>,
    todayFocus: TodayFocusState?,
    openPrerequisites: Map<Long, List<Task>>,
    filter: TodayFocusFilter,
    onMinutesChange: (Int?) -> Unit,
    onEnergyChange: (String?) -> Unit,
    onRelaxFilters: () -> Unit,
    onSaveTodayFocus: (LocalDate, List<Long>) -> Unit,
    suggestedTaskId: Long?,
    categories: List<Category>,
    onTaskCompleted: (Long, Boolean) -> Unit,
    onTaskClick: (Task) -> Unit,
    onPostponeTomorrow: (Task) -> Unit,
    onPostponeThisEvening: (Task) -> Unit,
) {

    val openToday = tasks.filter { !it.isCompleted }
    val doneToday = tasks.filter { it.isCompleted }
    val date = todayFocus?.date?.toEpochDay()
    var showSelection by rememberSaveable(date) { mutableStateOf(false) }
    val eligible = todayFocus?.eligibleTasks ?: TodayFocusRules.eligibleTasks(tasks, openPrerequisites)
    val pinnedIds = todayFocus?.pinnedIds.orEmpty()
    val focusSplit = TodayFocusRules.split(openToday, eligible, pinnedIds, filter)

    if (showSelection && todayFocus != null) {
        TodayFocusSelectionDialog(
            tasks = eligible,
            suggestedSelection = focusSplit.focus.map(Task::id),
            onDismiss = { showSelection = false },
            onSave = { ids ->
                onSaveTodayFocus(todayFocus.date, ids)
                showSelection = false
            },
        )
    }
    TodayHubBlock(
        title = stringResource(
            R.string.today_focus_title,
            focusSplit.focus.size,
        ),
    ) {
        if (todayFocus != null) {
            TodayFocusFilters(
                filter = filter,
                onMinutesChange = onMinutesChange,
                onEnergyChange = onEnergyChange,
            )
            if (filter.isActive && focusSplit.focus.isEmpty()) {
                TodayBodyText(stringResource(R.string.today_focus_no_match))
                TextButton(onClick = onRelaxFilters) {
                    Text(stringResource(R.string.today_focus_relax))
                }
            }
            if (eligible.isNotEmpty() || pinnedIds.isNotEmpty()) {
                TextButton(onClick = { showSelection = true }) {
                    Text(stringResource(R.string.today_focus_manage))
                }
            }
        }
        if (tasks.isEmpty()) {
            TodayBodyText(stringResource(R.string.today_tasks_empty))
        } else {
            focusSplit.focus.forEach { task ->
                TodayTaskRow(
                    task = task,
                    category = categories.find { (id) -> id == task.categoryId },
                    isSuggested = task.id == suggestedTaskId,
                    focusReason = todayFocusReason(task, filter, task.id in pinnedIds),
                    onCompleted = { onTaskCompleted(task.id, !task.isCompleted) },
                    onClick = { onTaskClick(task) },
                    onPostponeTomorrow = { onPostponeTomorrow(task) },
                ) { onPostponeThisEvening(task) }
            }
            if (focusSplit.later.isNotEmpty()) {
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
                        focusReason = todayBlockedReason(openPrerequisites[task.id]),
                        onCompleted = {
                            onTaskCompleted(task.id, !task.isCompleted)
                        },
                        onClick = { onTaskClick(task) },
                        onPostponeTomorrow = { onPostponeTomorrow(task) },
                    ) { onPostponeThisEvening(task) }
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
        if (events.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            TodayGroupTitle(
                stringResource(R.string.today_events_title, events.size),
            )
            Spacer(modifier = Modifier.height(4.dp))
            events.forEach { task ->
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

@Composable
private fun TodayUndatedInboxSection(
    tasks: List<Task>,
    categories: List<Category>,
    onTaskCompleted: (Long, Boolean) -> Unit,
    onTaskClick: (Task) -> Unit,
    onPlanToday: (Task) -> Unit,
    onPlanTomorrow: (Task) -> Unit,
    onProcessInbox: (() -> Unit)?,
) {
    if (tasks.isEmpty()) return
    TodayHubBlock(
        title = stringResource(R.string.undated_inbox_section) + " · ${tasks.size}",
    ) {
        onProcessInbox?.let {
            TextButton(onClick = it) { Text(stringResource(R.string.inbox_process_open)) }
        }
        tasks.forEach { task ->
            val category = categories.find { it.id == task.categoryId }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onTaskClick(task) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = task.isCompleted,
                    onCheckedChange = { onTaskCompleted(task.id, it) },
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    category?.let {
                        Text(
                            text = it.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = stringResource(R.string.undated_inbox_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = { onPlanToday(task) }) {
                        Text(stringResource(R.string.undated_plan_today))
                    }
                    TextButton(onClick = { onPlanTomorrow(task) }) {
                        Text(stringResource(R.string.undated_plan_tomorrow))
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayNotesSection(
    notes: List<Task>,
    categories: List<Category>,
    onPromoteNote: (Long) -> Unit,
    onTaskClick: (Task) -> Unit,
) {
    if (notes.isNotEmpty()) {
        TodayHubBlock(
            title = stringResource(R.string.today_notes_title, notes.size),
        ) {
            notes.forEach { note ->
                NoteRow(
                    note = note,
                    category = categories.find { (id) -> id == note.categoryId },
                    onPromote = { onPromoteNote(note.id) },
                ) { onTaskClick(note) }
            }
        }
    }
}

@Composable
private fun TodayContextRemindersSection(
    reminders: List<Task>,
    categories: List<Category>,
    onTaskClick: (Task) -> Unit,
    onTaskCompleted: (Long, Boolean) -> Unit,
) {
    if (reminders.isNotEmpty()) {
        TodayHubBlock(
            title = stringResource(
                R.string.today_context_title,
                reminders.size,
            ),
        ) {
            reminders.forEach { reminder ->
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

@Composable
private fun TodayNowSuggestionCard(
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
private fun todayBlockedReason(prerequisites: List<Task>?): String? =
    prerequisites?.let { tasks ->
        stringResource(R.string.today_focus_blocked_by, tasks.joinToString { it.title })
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
    onToggle: () -> Unit,
    onOpenCalendar: () -> Unit,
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
        IconButton(
            onClick = onToggle,
            enabled = !status.isPaused && (status.needsCompletion || status.hasQuickCompletion || status.habit.isMedication),
        ) {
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
            if (status.isPaused) {
                Text(
                    stringResource(R.string.habit_pause_day),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            val medicationStatusLabel = if (status.habit.isMedication && !status.isDoneForToday) {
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
                }
                if (!status.isPaused) {
                    if (isNotEmpty()) append(" · ")
                    append("${status.completionCount}/${status.targetPerDay}")
                }
                if (status.streakDays > 0) {
                    if (isNotEmpty()) append(" · ")
                    append(stringResource(R.string.habit_streak_days, status.streakDays))
                }
                status.habit.doseLabel?.takeIf {
            status.habit.isMedication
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
        if (!status.habit.isMedication) {
            IconButton(onClick = onOpenCalendar) {
                Icon(Icons.Outlined.DateRange, contentDescription = stringResource(R.string.habit_calendar))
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
        if (note.decisionNote != null) return@Row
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
    isSuggested: Boolean = false,
    focusReason: String? = null,
    showDate: Boolean = false,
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
            if (isSuggested) {
                Text(
                    text = stringResource(R.string.today_now_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (task.isCompleted) {
                    TextDecoration.LineThrough
                } else {
                    TextDecoration.None
                },
            )
            val date = if (showDate) {
                task.date?.let { value ->
                    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                        .withLocale(LocalConfiguration.current.locales[0])
                    value.format(formatter)
                }
            } else {
                null
            }
            val meta = buildList {
                date?.let { add(it) }
                category?.let { add("${it.icon} ${it.name}") }
                if (!subtitleOverride.isNullOrBlank()) {
                    add(subtitleOverride)
                } else {
                    add(task.notificationTime.toString().take(5))
                }
                focusReason?.let(::add)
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
