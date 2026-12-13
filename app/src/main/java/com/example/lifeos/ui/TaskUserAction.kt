package com.example.lifeos.ui

import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RoutineSlot
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

/**
 * UI → ViewModel kullanıcı aksiyonları (Google UDF).
 * Geçici mesajlar [TaskUiState.userMessage]; tüketince [UserMessageShown].
 */
sealed interface TaskUserAction {
    data object UserMessageShown : TaskUserAction

    data object AppResumed : TaskUserAction

    data class NotificationCapabilityChanged(
        val notificationsGranted: Boolean,
        val exactAlarmsAllowed: Boolean,
    ) : TaskUserAction

    data class OpenTaskFromNotification(val taskId: Long) : TaskUserAction

    data class MonthChanged(val yearMonth: YearMonth) : TaskUserAction
    data class SelectDate(val date: LocalDate) : TaskUserAction
    data class SetHomeTab(val tab: HomeTab) : TaskUserAction
    data class SetPlanPane(val pane: PlanPane) : TaskUserAction
    data class SearchQueryChanged(val query: String) : TaskUserAction
    data object OpenCommandPalette : TaskUserAction
    data object CloseCommandPalette : TaskUserAction
    data object OpenLifeReview : TaskUserAction
    data object CloseLifeReview : TaskUserAction

    data class ToggleCategoryFilter(val categoryId: Long) : TaskUserAction
    data object ClearCategoryFilter : TaskUserAction
    data class SetProjectFilter(val projectId: Long?) : TaskUserAction
    data class SetGtdStatusFilter(val status: GtdStatus?) : TaskUserAction
    data object ToggleStarredFilter : TaskUserAction
    data object ToggleArchivedFilter : TaskUserAction
    data class SetSortOrder(val order: TaskSortOrder) : TaskUserAction
    data object ToggleHideCompleted : TaskUserAction
    data class SetItemKindFilter(val kind: LifeItemKind?) : TaskUserAction

    data object ShowTaskEditor : TaskUserAction
    data class ShowTaskEditorForKind(val kind: LifeItemKind) : TaskUserAction
    data class ShowEditTaskDialog(val task: Task) : TaskUserAction
    data class ToggleHabitCompletion(val habitId: Long) : TaskUserAction
    data class PromoteNoteToTask(val noteId: Long) : TaskUserAction
    data class ApplyRoutine(val slot: RoutineSlot) : TaskUserAction
    data object ApplyStarterSetup : TaskUserAction
    data object HideTaskEditor : TaskUserAction
    data class AddTask(val form: AddTaskForm) : TaskUserAction
    data class UpdateTask(val form: AddTaskForm) : TaskUserAction
    data class SaveTaskTemplate(val name: String, val form: AddTaskForm) : TaskUserAction
    data class QuickAddTask(
        val title: String,
        val date: LocalDate,
        val notificationTime: LocalTime?,
    ) : TaskUserAction
    data class ApplyAssistantTemplate(val templateId: String) : TaskUserAction
    data object RequestTodayBrief : TaskUserAction
    data object RequestOpenJournal : TaskUserAction
    data object RequestOpenFocus : TaskUserAction
    data object ConsumeOpenToday : TaskUserAction
    data object ConsumeOpenJournal : TaskUserAction
    data object ConsumeOpenFocus : TaskUserAction

    data class UpdateTaskCompletion(
        val taskId: Long,
        val isCompleted: Boolean,
        val forceBlocked: Boolean = false,
    ) : TaskUserAction
    data object CancelBlockedCompletion : TaskUserAction
    data object ConfirmBlockedCompletion : TaskUserAction
    data class ToggleTaskStarred(val taskId: Long) : TaskUserAction
    data class ReorderTasks(val orderedIds: List<Long>) : TaskUserAction
    data class UpdateSubTaskCompletion(
        val taskId: Long,
        val subTaskId: String,
        val isCompleted: Boolean
    ) : TaskUserAction
    data class DeleteTask(val task: Task) : TaskUserAction
    data class SkipOccurrence(val task: Task) : TaskUserAction
    data class DeleteTaskCompletely(val task: Task) : TaskUserAction
    data object UndoDelete : TaskUserAction
    data object DiscardUndoDelete : TaskUserAction

    /** Tek jest: görevi yarına / bugüne / +N güne kaydır (form açılmaz). */
    data class RescheduleTask(
        val taskId: Long,
        val targetDate: LocalDate,
    ) : TaskUserAction
    data class RescheduleTaskThisEvening(val taskId: Long) : TaskUserAction
    data object RescheduleOverdueToToday : TaskUserAction
    data object RescheduleOverdueToTomorrow : TaskUserAction
    data object RescheduleSelectedToToday : TaskUserAction
    data object RescheduleSelectedToTomorrow : TaskUserAction
    data object RescheduleSelectedToThisEvening : TaskUserAction

    data class EnterSelectionMode(val taskId: Long? = null) : TaskUserAction
    data object ExitSelectionMode : TaskUserAction
    data class ToggleTaskSelection(val taskId: Long) : TaskUserAction
    data object SelectAllVisibleTasks : TaskUserAction
    data object ClearTaskSelection : TaskUserAction
    data object CompleteSelectedTasks : TaskUserAction
    data object ArchiveSelectedTasks : TaskUserAction
    data object UnarchiveSelectedTasks : TaskUserAction
    data object DeleteSelectedTasks : TaskUserAction

    data class AddAttachmentFromUri(
        val uri: android.net.Uri,
        val displayName: String? = null,
        val mimeType: String? = null,
        val taskId: Long? = null,
        val personId: Long? = null,
        val assetId: Long? = null,
        val projectId: Long? = null,
    ) : TaskUserAction
    data class DeleteAttachment(val attachmentId: Long) : TaskUserAction
}
