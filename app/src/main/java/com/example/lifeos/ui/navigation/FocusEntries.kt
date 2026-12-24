package com.example.lifeos.ui.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.lifeos.ui.focus.FocusUiState
import com.example.lifeos.ui.screens.FocusScreen
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction

data class FocusActions(
    val start: (Long, Int, Int, Int) -> Unit,
    val pause: (Long) -> Unit,
    val resume: (Long) -> Unit,
    val stop: (Long) -> Unit,
    val advancePhase: (Long) -> Unit,
    val skipBreak: (Long) -> Unit,
)

internal fun EntryProviderScope<NavKey>.focusEntries(
    uiState: TaskUiState,
    focusState: FocusUiState,
    focusActions: FocusActions,
    navigator: Navigator,
    onAction: (TaskUserAction) -> Unit,
) {
    entry<FocusRoute> { key ->
        val focusTask = remember(
            key.taskId,
            uiState.activeTasks,
            uiState.tasksForSelectedDate,
            uiState.upcomingTasks,
            uiState.overdueTasks,
        ) {
            uiState.activeTasks.find { it.id == key.taskId }
                ?: uiState.tasksForSelectedDate.find { it.id == key.taskId }
                ?: uiState.upcomingTasks.find { it.id == key.taskId }
                ?: uiState.overdueTasks.find { it.id == key.taskId }
        }
        FocusScreen(
            task = focusTask,
            session = focusState.session?.takeIf { it.taskId == key.taskId },
            ready = focusState.ready,
            onStart = focusActions.start,
            onPause = focusActions.pause,
            onResume = focusActions.resume,
            onStop = focusActions.stop,
            onAdvancePhase = focusActions.advancePhase,
            onSkipBreak = focusActions.skipBreak,
            onLogMinutes = { taskId, minutes ->
                onAction(TaskUserAction.LogFocusMinutes(taskId, minutes))
            },
            preferences = uiState.preferences,
            onBack = dropUnlessResumed { navigator.goBack() },
            onComplete = { taskId, elapsedMinutes ->
                if (elapsedMinutes > 0) {
                    onAction(TaskUserAction.LogFocusMinutes(taskId, elapsedMinutes))
                }
                focusActions.stop(taskId)
                onAction(TaskUserAction.UpdateTaskCompletion(taskId, isCompleted = true))
                navigator.goBack()
            },
        )
    }
}
