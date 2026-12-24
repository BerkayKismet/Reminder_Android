package com.example.lifeos.ui

import com.example.lifeos.domain.WorkDay
import com.example.lifeos.domain.WorkWindow
import com.example.lifeos.domain.MultilineAddMode
import com.example.lifeos.domain.ShareCaptureInput
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.HabitPause
import com.example.lifeos.domain.model.RoutineSlot
import com.example.lifeos.domain.model.SavedView
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectTaskColumn
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskEditorDraft
import com.example.lifeos.domain.usecase.SaveDecisionNoteRequest
import com.example.lifeos.domain.TaskPlanningRules.Suggestion
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import com.example.lifeos.domain.usecase.HabitAmountEdit
import com.example.lifeos.domain.usecase.InboxTaskPlacement
import java.time.YearMonth

enum class DecisionNoteSaveStatus { SAVED, FAILED, CONFLICT }

/**
 * UI → ViewModel kullanıcı aksiyonları (Google UDF).
 * Geçici mesajlar [TaskUiState.userMessage]; tüketince [UserMessageShown].
 */
sealed interface TaskUserAction {
    data class SaveDecisionNote(
        val request: SaveDecisionNoteRequest,
        val onResult: (DecisionNoteSaveStatus) -> Unit,
    ) : TaskUserAction

    data object UserMessageShown : TaskUserAction

    data object AppResumed : TaskUserAction

    data class SplitTaskWork(
        val taskId: Long,
        val start: LocalDate,
        val count: Int,
        val estimatedMinutes: Int,
        val onResult: (Boolean) -> Unit,
    ) : TaskUserAction

    data class MutePlanningSuggestion(
        val taskId: Long,
        val suggestion: Suggestion,
        val onResult: (Boolean) -> Unit,
    ) : TaskUserAction

    data class ApplyAlternateTaskTime(
        val task: Task,
        val slot: LocalDateTime,
        val onResult: (Boolean) -> Unit,
    ) : TaskUserAction

    data class SaveTodayFocus(val date: LocalDate, val taskIds: List<Long>) : TaskUserAction

    data class NotificationCapabilityChanged(
        val notificationsGranted: Boolean,
        val exactAlarmsAllowed: Boolean,
    ) : TaskUserAction

    data class OpenTaskFromNotification(val taskId: Long) : TaskUserAction
    data class OpenReminder(val taskId: Long) : TaskUserAction
    data class SetReminder(val timeMillis: Long) : TaskUserAction
    data object CloseReminder : TaskUserAction

    data class MonthChanged(val yearMonth: YearMonth) : TaskUserAction
    data class SelectDate(val date: LocalDate) : TaskUserAction
    data class SetHomeTab(val tab: HomeTab) : TaskUserAction
    data class SetPlanPane(val pane: PlanPane) : TaskUserAction
    data class SearchQueryChanged(val query: String) : TaskUserAction
    /** T9: sonuç yokken daraltan filtreleri tek hamlede kaldır. */
    data object ClearNarrowingFilters : TaskUserAction
    data object OpenLifeReview : TaskUserAction
    data object CloseLifeReview : TaskUserAction
    data class OpenGoalSession(val goalId: Long) : TaskUserAction
    data object CloseGoalSession : TaskUserAction
    data class ScheduleGoalSession(val start: LocalDateTime) : TaskUserAction
    data object StartLifeReviewQueue : TaskUserAction
    data object ShowLifeReviewReport : TaskUserAction
    data object EditLifeReviewItem : TaskUserAction
    data class AdvanceLifeReview(val key: String) : TaskUserAction
    data object FinishLifeReview : TaskUserAction

    data class ToggleCategoryFilter(val categoryId: Long) : TaskUserAction
    data object ClearCategoryFilter : TaskUserAction
    /** T6: etiket filtresi (çoklu seçim = AND). */
    data class ToggleTagFilter(val tag: String) : TaskUserAction
    data object ClearTagFilter : TaskUserAction
    /** T6: [from] etiketini [into] ile birleştir; kayıt çoğalmaz. */
    data class MergeTags(val from: String, val into: String) : TaskUserAction
    data class SetProjectFilter(val projectId: Long?) : TaskUserAction
    data class SetGtdStatusFilter(val status: GtdStatus?) : TaskUserAction
    data object ToggleStarredFilter : TaskUserAction
    data object ToggleArchivedFilter : TaskUserAction
    data class SetSortOrder(val order: TaskSortOrder) : TaskUserAction
    data object ToggleHideCompleted : TaskUserAction
    data class SetItemKindFilter(val kind: LifeItemKind?) : TaskUserAction
    /** T7: yer filtresi (tekrar tıklanınca temizlenir). */
    data class SetPlaceKeyFilter(val placeKey: String?) : TaskUserAction
    /** T7: süre üst sınırı; aynı değere tekrar tıklanınca temizlenir. */
    data class SetMaxEstimatedMinutesFilter(val minutes: Int?) : TaskUserAction
    /** T7: mevcut filtreleri adlandırıp sabitle. */
    data class SaveCurrentView(val name: String) : TaskUserAction
    data class ApplySavedView(val view: SavedView) : TaskUserAction
    data class DeleteSavedView(val viewId: String) : TaskUserAction
    data object ClearSavedViewSelection : TaskUserAction

    data object ShowTaskEditor : TaskUserAction
    data class ShowProjectWaitingEditor(val project: Project) : TaskUserAction
    data class MoveProjectTask(
        val projectId: Long,
        val taskId: Long,
        val column: ProjectTaskColumn,
        val resolveResponse: Boolean = false,
    ) : TaskUserAction
    /** T3: sistem paylaşımından düzenlenebilir taslak. */
    data class CaptureIncomingShare(val input: ShareCaptureInput) : TaskUserAction
    data class ExpandQuickAdd(val draft: QuickAddDraft) : TaskUserAction
    data class ShowTaskEditorForKind(val kind: LifeItemKind) : TaskUserAction
    data class ShowEditTaskDialog(val task: Task) : TaskUserAction
    data class ToggleHabitCompletion(val habitId: Long) : TaskUserAction
    data class SetHabitPause(
        val habitId: Long,
        val pause: HabitPause?,
        val onResult: (Boolean) -> Unit,
    ) : TaskUserAction
    data class EditHabitAmount(
        val habitId: Long,
        val date: LocalDate,
        val edit: HabitAmountEdit,
        val onResult: (Boolean) -> Unit,
    ) : TaskUserAction
    data class PromoteNoteToTask(val noteId: Long) : TaskUserAction
    data class ApplyRoutine(val slot: RoutineSlot) : TaskUserAction
    data object HideTaskEditor : TaskUserAction
    data class SaveTaskDraft(val draft: TaskEditorDraft) : TaskUserAction
    data object DiscardTaskDraft : TaskUserAction
    data object ResumeTaskDraft : TaskUserAction
    data class AddTask(val form: AddTaskForm) : TaskUserAction
    data class UpdateTask(val form: AddTaskForm) : TaskUserAction
    data class SaveTaskTemplate(val name: String, val form: AddTaskForm) : TaskUserAction
    data class QuickAddTask(
        val title: String,
        val date: LocalDate,
        val notificationTime: LocalTime?,
        /** T4: chip ile geri alınan ipucu türleri ([QuickAddCueKind] adları). */
        val ignoredCueKinds: Set<String> = emptySet(),
    ) : TaskUserAction
    /** T2: önizlenen çok satırlı eklemeyi kaydet. */
    data class ConfirmMultilineAdd(
        val lines: List<String>,
        val mode: MultilineAddMode,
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
        val completedBy: String? = null,
    ) : TaskUserAction
    /** X2: odak oturumu süresini göreve işle. */
    data class LogFocusMinutes(
        val taskId: Long,
        val minutes: Int,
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

    /** T5: kaydı yeni tarihe alt görevleriyle kopyala (kaynak değişmez). */
    data class CopyTaskToDate(
        val taskId: Long,
        val targetDate: LocalDate,
    ) : TaskUserAction

    /** Tek jest: görevi yarına / bugüne / +N güne kaydır (form açılmaz). */
    data class ProcessInboxTask(
        val task: Task,
        val title: String,
        val description: String,
        val placement: InboxTaskPlacement,
    ) : TaskUserAction

    data object ResetInboxWrite : TaskUserAction

    data class RescheduleTask(
        val taskId: Long,
        val targetDate: LocalDate,
    ) : TaskUserAction
    data class MovePlanBlock(
        val taskId: Long,
        val date: LocalDate,
        val time: LocalTime,
        val expectedTask: Task? = null,
    ) : TaskUserAction
    data class UndoPlanBlockMove(val move: com.example.lifeos.domain.usecase.PlanBlockMove) : TaskUserAction
    data class MovePreparationToEvening(val task: Task) : TaskUserAction
    data class RescheduleTaskThisEvening(val taskId: Long) : TaskUserAction
    data class SetWorkWindows(
        val day: WorkDay,
        val windows: List<WorkWindow>?,
        val onResult: (Boolean) -> Unit,
    ) : TaskUserAction
    data class SetPlanDailyCapacity(val minutes: Int) : TaskUserAction
    data object OpenWeeklyDistribution : TaskUserAction
    data object CloseWeeklyDistribution : TaskUserAction
    data object EditWeeklyDistribution : TaskUserAction
    data class PreviewWeeklyDistribution(val selectedIds: Set<Long>) : TaskUserAction
    data object ApplyWeeklyDistribution : TaskUserAction
    data class OpenDayRecovery(val date: LocalDate) : TaskUserAction
    data object CloseDayRecovery : TaskUserAction
    data class ToggleDayRecoveryTask(val taskId: Long) : TaskUserAction
    data object RefreshDayRecovery : TaskUserAction
    data object ApplyDayRecovery : TaskUserAction
    data object RescheduleOverdueToToday : TaskUserAction
    data object RescheduleOverdueToTomorrow : TaskUserAction
    data object RescheduleSelectedToToday : TaskUserAction
    data object RescheduleSelectedToTomorrow : TaskUserAction
    data object RescheduleSelectedToThisEvening : TaskUserAction
    /** T10: seçilenleri istediğin tarihe taşı. */
    data class MoveSelectedToDate(val targetDate: LocalDate) : TaskUserAction
    /** T10: seçilenleri alana (kategoriye) taşı. */
    data class MoveSelectedToCategory(val categoryId: Long) : TaskUserAction
    /** T10: seçilenleri projeye taşı; null = proje bağını kaldır. */
    data class MoveSelectedToProject(val projectId: Long?) : TaskUserAction

    data class EnterSelectionMode(val taskId: Long? = null) : TaskUserAction
    data object ExitSelectionMode : TaskUserAction
    data class ToggleTaskSelection(val taskId: Long) : TaskUserAction
    data object SelectAllVisibleTasks : TaskUserAction
    data object ClearTaskSelection : TaskUserAction
    data object CompleteSelectedTasks : TaskUserAction
    data object ArchiveSelectedTasks : TaskUserAction
    data class SetNoteArchived(val id: Long, val archived: Boolean) : TaskUserAction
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
