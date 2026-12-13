package com.example.lifeos.ui

/**
 * Geçici kullanıcı mesajı — Google UDF: ViewModel event’i state güncellemesi olarak taşır.
 * UI stringResource ile çevirir; gösterince [TaskUserAction.UserMessageShown] gönderir.
 */
sealed interface TaskUserMessage {
    data object TaskAdded : TaskUserMessage
    /** QuickAdd parse özeti — ne anlaşıldığını gösterir. */
    data class QuickAddUnderstood(val summary: String, val titleOnly: Boolean) : TaskUserMessage
    data object TaskAddFailed : TaskUserMessage
    data object TaskUpdated : TaskUserMessage
    data object TaskUpdateFailed : TaskUserMessage
    data class TaskDeleted(val count: Int = 1) : TaskUserMessage
    data object OccurrenceSkipped : TaskUserMessage
    data object TaskRestored : TaskUserMessage
    data object TaskCompleted : TaskUserMessage
    data class TaskRescheduled(val count: Int = 1) : TaskUserMessage
    data object TemplateSaved : TaskUserMessage
    data object BackupExportSuccess : TaskUserMessage
    data object IcsExportSuccess : TaskUserMessage
    data class IcsImportSuccess(val count: Int) : TaskUserMessage
    data class BackupImportSuccess(val count: Int) : TaskUserMessage
    data object BackupFailed : TaskUserMessage
    data object BackupWrongPassphrase : TaskUserMessage
    data object SyncPushSuccess : TaskUserMessage
    data object SyncPullSuccess : TaskUserMessage
    data object SyncSkipped : TaskUserMessage
    data object SyncEmpty : TaskUserMessage
    data object SyncFailed : TaskUserMessage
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
    data object StarterApplied : TaskUserMessage
    data object StarterApplyFailed : TaskUserMessage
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
