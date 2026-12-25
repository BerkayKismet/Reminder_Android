package com.example.lifeos.ui

/**
 * Geçici kullanıcı mesajı — Google UDF: ViewModel event’i state güncellemesi olarak taşır.
 * UI stringResource ile çevirir; gösterince [TaskUserAction.UserMessageShown] gönderir.
 */
sealed interface TaskUserMessage {
    data object TaskAdded : TaskUserMessage
    /** QuickAdd parse özeti — ne anlaşıldığını gösterir. */
    data class QuickAddUnderstood(val summary: String, val titleOnly: Boolean) : TaskUserMessage
    /** T2 çok satırlı ekleme sonucu. */
    data class MultilineAddCreated(
        val createdCount: Int,
        val asChecklist: Boolean,
    ) : TaskUserMessage
    data object TaskAddFailed : TaskUserMessage
    data object TaskUpdated : TaskUserMessage
    data object TaskUpdateFailed : TaskUserMessage
    data object TaskUpdatedAlarmSyncFailed : TaskUserMessage
    data object SeriesEditConflict : TaskUserMessage
    data class PrerequisiteCycle(val taskTitle: String, val prerequisiteTitle: String) : TaskUserMessage
    data object RepeatReopenConflict : TaskUserMessage
    data class TaskDeleted(val count: Int = 1) : TaskUserMessage
    data object OccurrenceSkipped : TaskUserMessage
    data object TaskRestored : TaskUserMessage
    data object UndoFailed : TaskUserMessage
    data object TaskCompleted : TaskUserMessage
    data class PlanBlockMoved(val move: com.example.lifeos.domain.usecase.PlanBlockMove) : TaskUserMessage
    data object PlanBlockMoveReverted : TaskUserMessage
    data class WeeklyDistributionApplied(val count: Int) : TaskUserMessage
    data class DayRecoveryApplied(val count: Int) : TaskUserMessage
    data class TaskRescheduled(val count: Int = 1) : TaskUserMessage
    /** T10 toplu düzenleme. */
    data class BulkEditMoved(val count: Int) : TaskUserMessage
    data class BulkEditPartial(
        val succeededCount: Int,
        val failedCount: Int,
    ) : TaskUserMessage
    data object BulkEditFailed : TaskUserMessage
    /** T5 kayıt kopyalama. */
    data object TaskCopied : TaskUserMessage
    data object TaskCopyFailed : TaskUserMessage
    /** T6 etiket birleştirme. */
    data class TagsMerged(val affectedCount: Int, val into: String) : TaskUserMessage
    data object TagsMergeFailed : TaskUserMessage
    /** T7 kayıtlı görünüm. */
    data object SavedViewSaved : TaskUserMessage
    data object SavedViewSaveFailed : TaskUserMessage
    data object LifeReviewLoadFailed : TaskUserMessage
    data object SavedViewDeleted : TaskUserMessage
    data object TemplateSaved : TaskUserMessage
    data object TemplateSaveFailed : TaskUserMessage
    data object TemplateDuplicated : TaskUserMessage
    data object TemplateDeleted : TaskUserMessage
    data object BackupExportSuccess : TaskUserMessage
    data object IcsExportSuccess : TaskUserMessage
    data class IcsImportSuccess(val count: Int) : TaskUserMessage
    data class BackupImportSuccess(val count: Int) : TaskUserMessage
    data class BackupRecoverySuccess(val records: Int, val attachments: Int) : TaskUserMessage
    data object BackupFailed : TaskUserMessage
    data object DeviceCheckFailed : TaskUserMessage
    data object FocusSaveFailed : TaskUserMessage
    data object TodayFocusSaveFailed : TaskUserMessage
    /** X2: oturum süresi göreve işlendi. */
    data class FocusTimeLogged(
        val sessionMinutes: Int,
        val totalLoggedMinutes: Int,
        val estimatedMinutes: Int?,
    ) : TaskUserMessage
    data object BackupWrongPassphrase : TaskUserMessage
    data object SyncPushSuccess : TaskUserMessage
    data object SyncPullSuccess : TaskUserMessage
    data object SyncSkipped : TaskUserMessage
    data object SyncEmpty : TaskUserMessage
    data object SyncFailed : TaskUserMessage
    data object SyncConnectionOk : TaskUserMessage
    data object SyncConnectionBroken : TaskUserMessage
    data object AutoSyncPassphraseSaved : TaskUserMessage
    data object AutoSyncPassphraseCleared : TaskUserMessage
    data object WebDavPasswordSaved : TaskUserMessage
    data object WebDavPasswordCleared : TaskUserMessage
    data object NotificationPastTime : TaskUserMessage
    data object NotificationPermissionDenied : TaskUserMessage
    data object TasksArchived : TaskUserMessage
    data object TasksUnarchived : TaskUserMessage
    data object NotePromoted : TaskUserMessage
    data object NotePromoteFailed : TaskUserMessage
    data class RoutineApplied(val createdCount: Int) : TaskUserMessage
    data object RoutineApplyFailed : TaskUserMessage
    data object LocationSaved : TaskUserMessage
    data object LocationPermissionNeeded : TaskUserMessage
    data object MaintenanceReminderCreated : TaskUserMessage
    data object MaintenanceReminderFailed : TaskUserMessage
    data object BillReminderCreated : TaskUserMessage
    data object BillReminderFailed : TaskUserMessage
    data object ProjectSaved : TaskUserMessage
    data object ProjectSaveFailed : TaskUserMessage
    data object GoalSaved : TaskUserMessage
    data object GoalSaveFailed : TaskUserMessage
    data object JournalSaved : TaskUserMessage
    data object JournalSaveFailed : TaskUserMessage
    data object AttachmentAdded : TaskUserMessage
    data object AttachmentAddFailed : TaskUserMessage
    /** T3: paylaşılan dosya okunamadı; metin/başlıkla devam. */
    data object ShareAttachmentUnreadable : TaskUserMessage
    data object StorageInspectFailed : TaskUserMessage
    data object StorageCleanupFailed : TaskUserMessage
    data class StorageCleanupSuccess(val deletedCount: Int) : TaskUserMessage
    data object SharedListCreated : TaskUserMessage
    data object SharedListCreateFailed : TaskUserMessage
    data object SharedListJoined : TaskUserMessage
    data object SharedListJoinFailed : TaskUserMessage
    data object PlaceSaved : TaskUserMessage
    data object PlaceSaveFailed : TaskUserMessage
    data object CalendarPermissionNeeded : TaskUserMessage
    data object CalendarSyncDisabled : TaskUserMessage
    data object CalendarSyncNoCalendar : TaskUserMessage
    data object CalendarSyncFailed : TaskUserMessage
    data class CalendarSyncSuccess(
        val pushed: Int,
        val pulled: Int,
        val updated: Int,
    ) : TaskUserMessage
    data class TodayBrief(
        val openTasks: Int,
        val habitsDue: Int,
        val overdue: Int,
        val loadMinutes: Int,
    ) : TaskUserMessage
    data object ExpenseSaved : TaskUserMessage
    data object ExpenseSaveFailed : TaskUserMessage
    data object ReceiptOcrFailed : TaskUserMessage
    data class ContactsImportSuccess(val imported: Int, val merges: Int) : TaskUserMessage
    data class ContactsImportUndoSuccess(val removed: Int) : TaskUserMessage
    data object ContactsImportFailed : TaskUserMessage
    data object ContactsPermissionNeeded : TaskUserMessage
    data object PeopleMerged : TaskUserMessage
    data object SharedListInviteRenewed : TaskUserMessage
    data object SharedListInviteRenewFailed : TaskUserMessage
}
