package com.example.lifeos.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.example.lifeos.ui.HomeTab
import com.example.lifeos.ui.journal.JournalUserAction
import com.example.lifeos.ui.TaskEditorState
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction

@Composable
internal fun NavHostEffects(
    uiState: TaskUiState,
    editorState: TaskEditorState,
    resumableFocusTaskId: Long?,
    navigationState: NavigationState,
    navigator: Navigator,
    onAction: (TaskUserAction) -> Unit,
    onJournalAction: (JournalUserAction) -> Unit,
) {
    LaunchedEffect(uiState.pendingOpenToday) {
        if (uiState.pendingOpenToday) {
            navigator.navigate(TodayRoute)
            onAction(TaskUserAction.SetHomeTab(HomeTab.TODAY))
            onAction(TaskUserAction.ConsumeOpenToday)
        }
    }
    LaunchedEffect(uiState.pendingOpenFocusTaskId) {
        val taskId = uiState.pendingOpenFocusTaskId ?: return@LaunchedEffect
        navigator.navigate(FocusRoute(resumableFocusTaskId ?: taskId))
        onAction(TaskUserAction.ConsumeOpenFocus)
    }

    LaunchedEffect(uiState.pendingOpenJournal) {
        if (uiState.pendingOpenJournal) {
            onJournalAction(JournalUserAction.Show)
            onAction(TaskUserAction.ConsumeOpenJournal)
        }
    }

    LaunchedEffect(editorState.showTaskEditor, editorState.editingTask?.id) {
        syncTaskEditorRoute(editorState, navigationState, navigator, onAction)
    }
}

/** Opens or closes the editor route so that it matches [editorState]. */
internal fun syncTaskEditorRoute(
    editorState: TaskEditorState,
    navigationState: NavigationState,
    navigator: Navigator,
    onAction: (TaskUserAction) -> Unit,
) {
    val editorOnTop = navigationState.currentKey().isTaskEditor()
    when {
        editorState.showTaskEditor && !editorOnTop -> {
            navigator.popEditorIfPresent()
            val target = editorState.editingTask?.id?.let(::EditTaskRoute) ?: AddTaskRoute
            if (editorState.editingTask != null && !editorState.openedFromLifeReview &&
                navigationState.backStacks[navigationState.topLevelRoute]?.contains(SearchRoute) != true
            ) {
                navigator.navigate(CalendarRoute)
                onAction(TaskUserAction.SetHomeTab(HomeTab.CALENDAR))
            }
            navigator.navigate(target)
        }
        !editorState.showTaskEditor && editorOnTop -> {
            navigator.popEditorIfPresent()
        }
    }
}
