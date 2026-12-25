package com.example.lifeos.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.NowSuggestion
import com.example.lifeos.domain.NowSuggestionRules
import com.example.lifeos.domain.TodayFocusFilter
import com.example.lifeos.domain.TodayFocusRules
import com.example.lifeos.domain.WeeklyDistributionPlanner
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.HealthHabitContext
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.RoutineSlot
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TodayHabitStatus
import com.example.lifeos.domain.model.TodayHub
import com.example.lifeos.domain.model.TodaySection
import com.example.lifeos.ui.TodayFocusState
import com.example.lifeos.ui.routine.PersonalRoutineEntry
import java.time.LocalDate

/** Geciken listesi bundan uzunsa kalanı tek düğmenin arkasında durur. */
private const val OVERDUE_PREVIEW_COUNT = 3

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
    val suggestedHabit = (suggestion as? NowSuggestion.ToggleHabit)?.habit
    val waitsForPrerequisites = suggestion is NowSuggestion.AddSomething &&
        !filter.isActive &&
        openPrerequisites.isNotEmpty()
    val hasOpenWork = hub.overdueTasks.isNotEmpty() ||
        hub.undatedInbox.isNotEmpty() ||
        hub.todayTasks.any { !it.isCompleted } ||
        hub.todayEvents.any { !it.isCompleted } ||
        hub.habits.any { it.needsCompletion }
    val showTodayDone = !showBackupReminder && !hasOpenWork

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        sectionOrder.forEach { section ->
            key(section) {
                when (section) {
                    TodaySection.PLANNING -> planningContent()
                    TodaySection.NOW -> {
                        if (suggestedHabit != null || waitsForPrerequisites) {
                            TodayNowSuggestionCard(
                                habit = suggestedHabit,
                                onOpenHabitCalendar = onOpenHabitCalendar,
                                onToggleHabit = onToggleHabit,
                            )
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
                    TodaySection.TOOLS -> {
                        TodayTools(
                            onApplyRoutine = onApplyRoutine,
                            onOpenPlaceOuting = onOpenPlaceOuting,
                            onOpenNotebooks = onOpenNotebooks,
                        )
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
private fun TodayTools(
    onApplyRoutine: (RoutineSlot) -> Unit,
    onOpenPlaceOuting: (() -> Unit)?,
    onOpenNotebooks: (() -> Unit)?,
) {
    TodayCollapsibleCard(title = stringResource(R.string.today_section_tools)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TodayToolChip(stringResource(R.string.routine_morning)) { onApplyRoutine(RoutineSlot.MORNING) }
            TodayToolChip(stringResource(R.string.routine_evening)) { onApplyRoutine(RoutineSlot.EVENING) }
            PersonalRoutineEntry()
            onOpenPlaceOuting?.let { TodayToolChip(stringResource(R.string.place_outing_title), it) }
            onOpenNotebooks?.let { TodayToolChip(stringResource(R.string.notebooks_title), it) }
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
    if (overdueTasks.isEmpty()) return
    var showAll by rememberSaveable { mutableStateOf(false) }
    // Önerilen görev kısaltılmış listede de görünür kalsın.
    val ordered = overdueTasks.sortedByDescending { it.id == suggestedTaskId }
    val visible = if (showAll) ordered else ordered.take(OVERDUE_PREVIEW_COUNT)
    TodayHubCard(
        title = stringResource(R.string.agenda_overdue, overdueTasks.size),
        titleColor = MaterialTheme.colorScheme.error,
        trailing = {
            OverdueRescheduleMenu(
                overdueTasks = overdueTasks,
                onRescheduleOverdueToToday = onRescheduleOverdueToToday,
                onRescheduleOverdueToTomorrow = onRescheduleOverdueToTomorrow,
                onOpenWeeklyDistribution = onOpenWeeklyDistribution,
            )
        },
    ) {
        visible.forEach { task ->
            TodayTaskRow(
                task = task,
                category = categories.find { it.id == task.categoryId },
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
        if (overdueTasks.size > OVERDUE_PREVIEW_COUNT) {
            TextButton(onClick = { showAll = !showAll }) {
                Text(
                    if (showAll) {
                        stringResource(R.string.today_show_less)
                    } else {
                        stringResource(R.string.today_show_all, overdueTasks.size)
                    },
                )
            }
        }
    }
}

@Composable
private fun OverdueRescheduleMenu(
    overdueTasks: List<Task>,
    onRescheduleOverdueToToday: () -> Unit,
    onRescheduleOverdueToTomorrow: () -> Unit,
    onOpenWeeklyDistribution: (() -> Unit)?,
) {
    var expanded by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val actions = buildList {
        add(stringResource(R.string.reschedule_all_today) to onRescheduleOverdueToToday)
        add(stringResource(R.string.reschedule_all_tomorrow) to onRescheduleOverdueToTomorrow)
        if (onOpenWeeklyDistribution != null &&
            overdueTasks.any { WeeklyDistributionPlanner.canDistribute(it, today) }
        ) {
            add(stringResource(R.string.weekly_distribution_title) to onOpenWeeklyDistribution)
        }
    }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(stringResource(R.string.today_overdue_plan))
        }
        TodayActionsMenu(expanded, actions) { expanded = false }
    }
}

@Composable
private fun TodayContactSection(
    people: List<Person>,
    onMarkPersonContacted: (Long) -> Unit,
    onOpenPeople: () -> Unit,
) {
    if (people.isEmpty()) return
    TodayCollapsibleCard(title = stringResource(R.string.today_contact_due_title, people.size)) {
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

@Composable
private fun TodayMaintenanceSection(
    assets: List<Asset>,
    onOpenAssets: () -> Unit,
    onCreateMaintenanceReminder: (Long) -> Unit,
) {
    if (assets.isEmpty()) return
    TodayCollapsibleCard(title = stringResource(R.string.today_maintenance_due_title, assets.size)) {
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

@Composable
private fun TodayHabitsSection(
    habits: List<TodayHabitStatus>,
    categories: List<Category>,
    onToggleHabit: (Long) -> Unit,
    onOpenHabitCalendar: (Task) -> Unit,
    onTaskClick: (Task) -> Unit,
) {
    if (habits.isEmpty()) return
    TodayHubCard(title = stringResource(R.string.today_habits_title, habits.size)) {
        habits.forEach { status ->
            HabitRow(
                status = status,
                category = categories.find { it.id == status.habit.categoryId },
                onToggle = { onToggleHabit(status.habit.id) },
                onOpenCalendar = { onOpenHabitCalendar(status.habit) },
            ) { onTaskClick(status.habit) }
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
    var showFocusOptions by rememberSaveable(date) { mutableStateOf(false) }
    var showDone by rememberSaveable(date) { mutableStateOf(false) }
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
    TodayHubCard(
        title = stringResource(R.string.today_focus_title, focusSplit.focus.size),
        trailing = if (todayFocus == null) null else {
            {
                IconButton(onClick = { showFocusOptions = !showFocusOptions }) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = stringResource(R.string.today_focus_options),
                        tint = if (showFocusOptions || filter.isActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        },
    ) {
        if (todayFocus != null) {
            // Etkin sınır gizli kalmasın: liste neden kısaldı sorusu hep yanıtlı olsun.
            if (showFocusOptions || filter.isActive) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TodayFocusFilters(
                        filter = filter,
                        onMinutesChange = onMinutesChange,
                        onEnergyChange = onEnergyChange,
                    )
                    if (eligible.isNotEmpty() || pinnedIds.isNotEmpty()) {
                        TextButton(onClick = { showSelection = true }) {
                            Text(stringResource(R.string.today_focus_manage))
                        }
                    }
                }
            }
            if (filter.isActive && focusSplit.focus.isEmpty()) {
                TodayBodyText(stringResource(R.string.today_focus_no_match))
                TextButton(onClick = onRelaxFilters) {
                    Text(stringResource(R.string.today_focus_relax))
                }
            }
        }
        if (tasks.isEmpty()) {
            TodayBodyText(stringResource(R.string.today_tasks_empty))
        }
        focusSplit.focus.forEach { task ->
            TodayTaskRow(
                task = task,
                category = categories.find { it.id == task.categoryId },
                isSuggested = task.id == suggestedTaskId,
                focusReason = todayFocusReason(task, filter, task.id in pinnedIds),
                onCompleted = { onTaskCompleted(task.id, !task.isCompleted) },
                onClick = { onTaskClick(task) },
                onPostponeTomorrow = { onPostponeTomorrow(task) },
            ) { onPostponeThisEvening(task) }
        }
        if (events.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            TodaySubgroupTitle(stringResource(R.string.today_events_title, events.size))
            events.forEach { task ->
                TodayTaskRow(
                    task = task,
                    category = categories.find { it.id == task.categoryId },
                    onCompleted = { onTaskCompleted(task.id, !task.isCompleted) },
                    onClick = { onTaskClick(task) },
                )
            }
        }
        if (focusSplit.later.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            TodaySubgroupTitle(stringResource(R.string.today_later_title, focusSplit.later.size))
            focusSplit.later.forEach { task ->
                TodayTaskRow(
                    task = task,
                    category = categories.find { it.id == task.categoryId },
                    focusReason = todayBlockedReason(openPrerequisites[task.id]),
                    onCompleted = { onTaskCompleted(task.id, !task.isCompleted) },
                    onClick = { onTaskClick(task) },
                    onPostponeTomorrow = { onPostponeTomorrow(task) },
                ) { onPostponeThisEvening(task) }
            }
        }
        if (doneToday.isNotEmpty()) {
            TextButton(onClick = { showDone = !showDone }) {
                Text(
                    stringResource(
                        if (showDone) R.string.today_hide_completed else R.string.today_show_completed,
                        doneToday.size,
                    ),
                )
            }
            if (showDone) {
                doneToday.forEach { task ->
                    TodayTaskRow(
                        task = task,
                        category = categories.find { it.id == task.categoryId },
                        onCompleted = { onTaskCompleted(task.id, !task.isCompleted) },
                        onClick = { onTaskClick(task) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TodaySubgroupTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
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
    TodayCollapsibleCard(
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
                }
                TodayMenuButton(
                    contentDescription = stringResource(R.string.task_actions, task.title),
                    actions = listOf(
                        stringResource(R.string.undated_plan_today) to { onPlanToday(task) },
                        stringResource(R.string.undated_plan_tomorrow) to { onPlanTomorrow(task) },
                    ),
                )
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
    if (notes.isEmpty()) return
    TodayCollapsibleCard(title = stringResource(R.string.today_notes_title, notes.size)) {
        notes.forEach { note ->
            NoteRow(
                note = note,
                category = categories.find { it.id == note.categoryId },
                onPromote = { onPromoteNote(note.id) },
            ) { onTaskClick(note) }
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
    if (reminders.isEmpty()) return
    TodayCollapsibleCard(title = stringResource(R.string.today_context_title, reminders.size)) {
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
                category = categories.find { it.id == reminder.categoryId },
                subtitleOverride = contextSubtitle,
                onCompleted = { onTaskCompleted(reminder.id, !reminder.isCompleted) },
                onClick = { onTaskClick(reminder) },
            )
        }
    }
}

@Composable
private fun todayBlockedReason(prerequisites: List<Task>?): String? =
    prerequisites?.let { tasks ->
        stringResource(R.string.today_focus_blocked_by, tasks.joinToString { it.title })
    }
