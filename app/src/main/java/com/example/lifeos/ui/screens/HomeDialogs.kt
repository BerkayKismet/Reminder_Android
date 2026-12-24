package com.example.lifeos.ui.screens

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.lifeos.R
import com.example.lifeos.domain.EveningPreparation
import com.example.lifeos.domain.EveningWindDownRules
import com.example.lifeos.domain.PlaceOutingRules
import com.example.lifeos.domain.UndatedInboxRules
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.HomeTab
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.ui.components.EveningWindDownDialog
import com.example.lifeos.ui.components.LifeReviewDialog
import com.example.lifeos.ui.components.PlaceOutingDialog
import com.example.lifeos.ui.journal.JournalUserAction
import com.example.lifeos.ui.settings.SettingsUserAction
import java.time.LocalDate

/** Ana ekranda başka bileşenlerin açtığı diyalogların görünürlüğü. */
internal class HomeDialogState(
    habitCalendarId: MutableState<Long?>,
    placeOuting: MutableState<Boolean>,
    inboxProcessing: MutableState<Boolean>,
    eveningWindDown: MutableState<Boolean>,
) {
    var habitCalendarId by habitCalendarId
    var showPlaceOuting by placeOuting
    var showInboxProcessing by inboxProcessing
    var showEveningWindDown by eveningWindDown
}

@Composable
internal fun rememberHomeDialogState(): HomeDialogState {
    val habitCalendarId = rememberSaveable { mutableStateOf<Long?>(null) }
    val placeOuting = rememberSaveable { mutableStateOf(false) }
    val inboxProcessing = rememberSaveable { mutableStateOf(false) }
    val eveningWindDown = rememberSaveable { mutableStateOf(false) }
    return remember(habitCalendarId, placeOuting, inboxProcessing, eveningWindDown) {
        HomeDialogState(habitCalendarId, placeOuting, inboxProcessing, eveningWindDown)
    }
}

/** Akşam hazırlıkları; hem Bugün kartı hem kapanış diyaloğu kullanır. */
internal class EveningPreparationState(
    val today: LocalDate,
    val all: List<EveningPreparation>,
    val visible: List<EveningPreparation>,
    val onSkip: (Long) -> Unit,
)

@Composable
internal fun rememberEveningPreparationState(activeTasks: List<Task>): EveningPreparationState {
    val today = LocalDate.now()
    val preparations = remember(activeTasks, today) {
        EveningWindDownRules.preparations(activeTasks, today)
    }
    var skippedIds by rememberSaveable(today.toEpochDay()) { mutableStateOf(longArrayOf()) }
    return EveningPreparationState(
        today = today,
        all = preparations,
        visible = preparations.filter { it.task.id !in skippedIds },
        onSkip = { skippedIds += it },
    )
}

/** Akşam listesindeki açık işler; hazırlık olarak gösterilenler tekrar edilmez. */
internal fun eveningOpenTasks(
    overdue: List<Task>,
    today: List<Task>,
    preparationIds: Set<Long>,
): List<Task> =
    (overdue + today).filter { !it.isCompleted && it.id !in preparationIds }

@Composable
internal fun HomeDialogs(
    uiState: TaskUiState,
    catalog: CatalogUiState,
    homeTab: HomeTab,
    dialogs: HomeDialogState,
    evening: EveningPreparationState,
    snackbarHostState: SnackbarHostState,
    onAction: (TaskUserAction) -> Unit,
    onSettingsAction: (SettingsUserAction) -> Unit,
    onJournalAction: (JournalUserAction) -> Unit,
    onOpenEditTask: (Task) -> Unit,
) {
    HabitCalendarHost(
        habitId = dialogs.habitCalendarId,
        uiState = uiState,
        catalog = catalog,
        onAction = onAction,
        onDismiss = { dialogs.habitCalendarId = null },
    )
    PlaceOutingHost(
        visible = homeTab == HomeTab.TODAY && dialogs.showPlaceOuting,
        activeTasks = uiState.activeTasks,
        catalog = catalog,
        onOpenRecord = {
            dialogs.showPlaceOuting = false
            onOpenEditTask(it)
        },
        onDismiss = { dialogs.showPlaceOuting = false },
    )
    if (homeTab == HomeTab.TODAY && dialogs.showInboxProcessing) {
        InboxProcessingHost(
            uiState = uiState,
            catalog = catalog,
            onAction = onAction,
            onClose = { dialogs.showInboxProcessing = false },
        )
    }
    uiState.weeklyDistribution?.takeIf { homeTab == HomeTab.TODAY }?.let { state ->
        WeeklyDistributionDialog(
            overdueTasks = uiState.todayHub.overdueTasks,
            dailyCapacityMinutes = uiState.planDailyCapacityMinutes,
            state = state,
            onAction = onAction,
        )
    }
    UserMessageEffect(
        userMessage = uiState.userMessage,
        snackbarHostState = snackbarHostState,
        onMessageShown = { onAction(TaskUserAction.UserMessageShown) },
        onUndoPlanBlockMove = { onAction(TaskUserAction.UndoPlanBlockMove(it)) },
        onUndoDelete = { onAction(TaskUserAction.UndoDelete) },
    ) {
        onAction(TaskUserAction.DiscardUndoDelete)
    }
    BlockedCompletionDialog(uiState.pendingBlockedCompletion, onAction)
    LifeReviewDialog(
        state = uiState.lifeReview,
        categories = catalog.categories,
        onAction = onAction,
    )
    if (dialogs.showEveningWindDown) {
        EveningWindDownHost(
            uiState = uiState,
            evening = evening,
            onAction = onAction,
            onSettingsAction = onSettingsAction,
            onJournalAction = onJournalAction,
            onClose = { dialogs.showEveningWindDown = false },
        )
    }
}

@Composable
private fun HabitCalendarHost(
    habitId: Long?,
    uiState: TaskUiState,
    catalog: CatalogUiState,
    onAction: (TaskUserAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val habit = uiState.todayHub.habits.firstOrNull { it.habit.id == habitId }?.habit ?: return
    HabitCalendarDialog(
        habit = habit,
        logs = catalog.habitCompletions,
        onDismiss = onDismiss,
        onPauseChange = { pause, onResult ->
            onAction(TaskUserAction.SetHabitPause(habit.id, pause, onResult))
        },
        onEdit = { date, edit, onResult ->
            onAction(TaskUserAction.EditHabitAmount(habit.id, date, edit, onResult))
        },
    )
}

/** Seçilen yer ve hazırlıklar diyalog kapansa da korunur; bu yüzden her zaman çağrılır. */
@Composable
private fun PlaceOutingHost(
    visible: Boolean,
    activeTasks: List<Task>,
    catalog: CatalogUiState,
    onOpenRecord: (Task) -> Unit,
    onDismiss: () -> Unit,
) {
    var placeKey by rememberSaveable { mutableStateOf<String?>(null) }
    var preparationIds by rememberSaveable { mutableStateOf(longArrayOf()) }
    if (!visible) return
    val places = catalog.places.filterNot { it.isArchived }
    val selectedKey = places.firstOrNull { it.key == placeKey }?.key ?: places.firstOrNull()?.key
    val today = LocalDate.now()
    val outing = remember(activeTasks, selectedKey, preparationIds, today) {
        PlaceOutingRules.build(activeTasks, selectedKey, preparationIds.toSet(), today)
    }
    PlaceOutingDialog(
        places = places,
        selectedPlaceKey = selectedKey,
        outing = outing,
        onSelectPlace = { placeKey = it },
        onSetPreparation = { id, selected ->
            val ids = preparationIds.toSet()
            preparationIds = (if (selected) ids + id else ids - id).toLongArray()
        },
        onOpenRecord = onOpenRecord,
        onDismiss = onDismiss,
    )
}

@Composable
private fun InboxProcessingHost(
    uiState: TaskUiState,
    catalog: CatalogUiState,
    onAction: (TaskUserAction) -> Unit,
    onClose: () -> Unit,
) {
    val queue = remember(uiState.todayHub.undatedInbox) {
        UndatedInboxRules.processingQueue(uiState.todayHub.undatedInbox)
    }
    InboxProcessingDialog(
        queue = queue,
        projects = catalog.projects,
        people = catalog.people,
        writeState = uiState.inboxWrite,
        onAction = onAction,
        onClose = onClose,
    )
}

@Composable
private fun EveningWindDownHost(
    uiState: TaskUiState,
    evening: EveningPreparationState,
    onAction: (TaskUserAction) -> Unit,
    onSettingsAction: (SettingsUserAction) -> Unit,
    onJournalAction: (JournalUserAction) -> Unit,
    onClose: () -> Unit,
) {
    val openTasks = eveningOpenTasks(
        overdue = uiState.todayHub.overdueTasks,
        today = uiState.todayHub.todayTasks,
        preparationIds = evening.all.mapTo(mutableSetOf()) { it.task.id },
    )
    val tomorrow = evening.today.plusDays(1)
    fun dismissForToday() {
        onClose()
        onSettingsAction(
            SettingsUserAction.DismissEveningWindDown(LocalDate.now().toEpochDay()),
        )
    }
    EveningWindDownDialog(
        openTasks = openTasks,
        preparations = evening.visible,
        onMovePreparation = { onAction(TaskUserAction.MovePreparationToEvening(it)) },
        onSkipPreparation = { evening.onSkip(it.id) },
        onPostponeAllTomorrow = {
            openTasks.forEach { task ->
                onAction(TaskUserAction.RescheduleTask(taskId = task.id, targetDate = tomorrow))
            }
            dismissForToday()
        },
        onPostponeTaskTomorrow = { task ->
            onAction(TaskUserAction.RescheduleTask(taskId = task.id, targetDate = tomorrow))
        },
        onOpenJournal = {
            onClose()
            onJournalAction(JournalUserAction.Show)
        },
        onDismissForToday = ::dismissForToday,
    )
}

@Composable
internal fun BlockedCompletionDialog(
    pending: Pair<Task, List<Task>>?,
    onAction: (TaskUserAction) -> Unit,
) {
    pending?.let { [task, blockers] ->
        AlertDialog(
            onDismissRequest = { onAction(TaskUserAction.CancelBlockedCompletion) },
            title = { Text(stringResource(R.string.blocked_completion_title)) },
            text = {
                Text(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    text = stringResource(
                        R.string.blocked_completion_body,
                        task.title,
                        blockers.joinToString("\n") { it.title },
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = { onAction(TaskUserAction.ConfirmBlockedCompletion) }) {
                    Text(stringResource(R.string.blocked_completion_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(TaskUserAction.CancelBlockedCompletion) }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}
