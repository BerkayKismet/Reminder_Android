package com.example.lifeos.ui.screens

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.example.lifeos.R
import com.example.lifeos.ui.TaskUserMessage

@Composable
internal fun UserMessageEffect(
    userMessage: TaskUserMessage?,
    snackbarHostState: SnackbarHostState,
    onMessageShown: () -> Unit,
    onUndoDelete: () -> Unit = {},
    onDiscardUndoDelete: () -> Unit = {},
) {
    val resources = LocalResources.current
    val taskAddedMessage = stringResource(R.string.task_added_success)
    val taskFailedMessage = stringResource(R.string.task_add_failed)
    val taskUpdatedMessage = stringResource(R.string.task_updated_success)
    val taskUpdateFailedMessage = stringResource(R.string.task_update_failed)
    val taskDeletedMessage = stringResource(R.string.task_deleted)
    val occurrenceSkippedMessage = stringResource(R.string.occurrence_skipped)
    val taskCompletedMessage = stringResource(R.string.task_completed)
    val taskRestoredMessage = stringResource(R.string.task_restored)
    val templateSavedMessage = stringResource(R.string.template_saved)
    val undoLabel = stringResource(R.string.undo)
    val backupExportSuccess = stringResource(R.string.backup_export_success)
    val icsExportSuccess = stringResource(R.string.backup_export_ics_success)
    val backupFailed = stringResource(R.string.backup_failed)
    val backupWrongPassphrase = stringResource(R.string.backup_wrong_passphrase)
    val syncPushSuccess = stringResource(R.string.sync_push_success)
    val syncPullSuccess = stringResource(R.string.sync_pull_success)
    val syncSkipped = stringResource(R.string.sync_skipped)
    val syncEmpty = stringResource(R.string.sync_empty)
    val syncFailed = stringResource(R.string.sync_failed)
    val autoSyncPassphraseSaved =
        stringResource(R.string.settings_auto_sync_passphrase_saved)
    val autoSyncPassphraseCleared =
        stringResource(R.string.settings_auto_sync_passphrase_cleared)
    val webDavPasswordSaved = stringResource(R.string.settings_webdav_password_saved)
    val webDavPasswordCleared = stringResource(R.string.settings_webdav_password_cleared)
    val notificationPastMessage = stringResource(R.string.notification_past_time)
    val notificationPermissionDeniedMessage =
        stringResource(R.string.notification_permission_denied)
    val tasksArchivedMessage = stringResource(R.string.tasks_archived)
    val tasksUnarchivedMessage = stringResource(R.string.tasks_unarchived)
    val notePromotedMessage = stringResource(R.string.note_promoted_success)
    val notePromoteFailedMessage = stringResource(R.string.note_promote_failed)
    val routineAppliedNoneMessage = stringResource(R.string.routine_applied_none)
    val routineApplyFailedMessage = stringResource(R.string.routine_apply_failed)
    val starterAppliedMessage = stringResource(R.string.starter_applied)
    val starterApplyFailedMessage = stringResource(R.string.starter_apply_failed)
    val locationSavedMessage = stringResource(R.string.settings_location_saved)
    val locationPermissionNeededMessage =
        stringResource(R.string.settings_location_permission_needed)
    val maintenanceCreatedMessage = stringResource(R.string.maintenance_reminder_created)
    val maintenanceFailedMessage = stringResource(R.string.maintenance_reminder_failed)
    val billCreatedMessage = stringResource(R.string.bill_reminder_created)
    val billFailedMessage = stringResource(R.string.bill_reminder_failed)
    val projectSavedMessage = stringResource(R.string.project_saved)
    val projectSaveFailedMessage = stringResource(R.string.project_save_failed)
    val goalSavedMessage = stringResource(R.string.goal_saved)
    val goalSaveFailedMessage = stringResource(R.string.goal_save_failed)
    val journalSavedMessage = stringResource(R.string.journal_saved)
    val journalSaveFailedMessage = stringResource(R.string.journal_save_failed)
    val attachmentAddedMessage = stringResource(R.string.attachment_added)
    val attachmentAddFailedMessage = stringResource(R.string.attachment_add_failed)
    val sharedListCreatedMessage = stringResource(R.string.shared_list_created)
    val sharedListCreateFailedMessage = stringResource(R.string.shared_list_create_failed)
    val sharedListJoinedMessage = stringResource(R.string.shared_list_joined)
    val sharedListJoinFailedMessage = stringResource(R.string.shared_list_join_failed)
    val placeSavedMessage = stringResource(R.string.place_saved)
    val placeSaveFailedMessage = stringResource(R.string.place_save_failed)
    val calendarPermissionNeededMessage =
        stringResource(R.string.settings_calendar_permission_needed)
    val calendarSyncDisabledMessage = stringResource(R.string.settings_calendar_sync_disabled)
    val calendarSyncNoCalendarMessage = stringResource(R.string.settings_calendar_sync_no_calendar)
    val calendarSyncFailedMessage = stringResource(R.string.settings_calendar_sync_failed)
    val calendarSyncSuccessTemplate = stringResource(R.string.settings_calendar_sync_success)
    val expenseSavedMessage = stringResource(R.string.expense_saved)
    val expenseSaveFailedMessage = stringResource(R.string.expense_save_failed)
    val receiptOcrFailedMessage = stringResource(R.string.receipt_ocr_failed)
    val contactsImportFailedMessage = stringResource(R.string.contacts_import_failed)
    val contactsPermissionNeededMessage = stringResource(R.string.contacts_permission_needed)
    val peopleMergedMessage = stringResource(R.string.people_merged)
    val sharedListInviteRenewedMessage = stringResource(R.string.shared_list_invite_renewed)
    val sharedListInviteRenewFailedMessage =
        stringResource(R.string.shared_list_invite_renew_failed)

    userMessage?.let { message ->
        LaunchedEffect(message) {
            when (message) {
                is TaskUserMessage.TaskDeleted -> {
                    val text = if (message.count <= 1) {
                        taskDeletedMessage
                    } else {
                        resources.getQuantityString(
                            R.plurals.tasks_deleted,
                            message.count,
                            message.count,
                        )
                    }
                    val result = snackbarHostState.showSnackbar(
                        message = text,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onUndoDelete()
                    } else {
                        onDiscardUndoDelete()
                    }
                }
                TaskUserMessage.TaskCompleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = taskCompletedMessage,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onUndoDelete()
                    } else {
                        onDiscardUndoDelete()
                    }
                }
                TaskUserMessage.OccurrenceSkipped -> {
                    val result = snackbarHostState.showSnackbar(
                        message = occurrenceSkippedMessage,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onUndoDelete()
                    } else {
                        onDiscardUndoDelete()
                    }
                }
                else -> {
                    val text = when (message) {
                        TaskUserMessage.TaskAdded -> taskAddedMessage
                        is TaskUserMessage.QuickAddUnderstood -> {
                            if (message.titleOnly) {
                                resources.getString(R.string.quick_add_understood_title_only)
                            } else {
                                resources.getString(
                                    R.string.quick_add_understood,
                                    message.summary,
                                )
                            }
                        }
                        TaskUserMessage.TaskAddFailed -> taskFailedMessage
                        TaskUserMessage.TaskUpdated -> taskUpdatedMessage
                        TaskUserMessage.TaskUpdateFailed -> taskUpdateFailedMessage
                        TaskUserMessage.TaskRestored -> taskRestoredMessage
                        is TaskUserMessage.TaskRescheduled -> {
                            if (message.count <= 1) {
                                resources.getString(R.string.task_rescheduled)
                            } else {
                                resources.getQuantityString(
                                    R.plurals.tasks_rescheduled,
                                    message.count,
                                    message.count,
                                )
                            }
                        }
                        TaskUserMessage.TemplateSaved -> templateSavedMessage
                        TaskUserMessage.BackupExportSuccess -> backupExportSuccess
                        TaskUserMessage.IcsExportSuccess -> icsExportSuccess
                        is TaskUserMessage.IcsImportSuccess ->
                            resources.getQuantityString(
                                R.plurals.backup_import_ics_success,
                                message.count,
                                message.count,
                            )
                        is TaskUserMessage.BackupImportSuccess -> resources.getQuantityString(
                            R.plurals.backup_import_success,
                            message.count,
                            message.count,
                        )
                        TaskUserMessage.BackupFailed -> backupFailed
                        TaskUserMessage.BackupWrongPassphrase -> backupWrongPassphrase
                        TaskUserMessage.SyncPushSuccess -> syncPushSuccess
                        TaskUserMessage.SyncPullSuccess -> syncPullSuccess
                        TaskUserMessage.SyncSkipped -> syncSkipped
                        TaskUserMessage.SyncEmpty -> syncEmpty
                        TaskUserMessage.SyncFailed -> syncFailed
                        TaskUserMessage.AutoSyncPassphraseSaved -> autoSyncPassphraseSaved
                        TaskUserMessage.AutoSyncPassphraseCleared -> autoSyncPassphraseCleared
                        TaskUserMessage.WebDavPasswordSaved -> webDavPasswordSaved
                        TaskUserMessage.WebDavPasswordCleared -> webDavPasswordCleared
                        TaskUserMessage.NotificationPastTime -> notificationPastMessage
                        TaskUserMessage.NotificationPermissionDenied ->
                            notificationPermissionDeniedMessage
                        TaskUserMessage.TasksArchived -> tasksArchivedMessage
                        TaskUserMessage.TasksUnarchived -> tasksUnarchivedMessage
                        TaskUserMessage.NotePromoted -> notePromotedMessage
                        TaskUserMessage.NotePromoteFailed -> notePromoteFailedMessage
                        is TaskUserMessage.RoutineApplied -> {
                            if (message.createdCount <= 0) {
                                routineAppliedNoneMessage
                            } else {
                                resources.getString(
                                    R.string.routine_applied,
                                    message.createdCount,
                                )
                            }
                        }
                        TaskUserMessage.RoutineApplyFailed -> routineApplyFailedMessage
                        TaskUserMessage.StarterApplied -> starterAppliedMessage
                        TaskUserMessage.StarterApplyFailed -> starterApplyFailedMessage
                        TaskUserMessage.LocationSaved -> locationSavedMessage
                        TaskUserMessage.LocationPermissionNeeded ->
                            locationPermissionNeededMessage
                        TaskUserMessage.MaintenanceReminderCreated ->
                            maintenanceCreatedMessage
                        TaskUserMessage.MaintenanceReminderFailed ->
                            maintenanceFailedMessage
                        TaskUserMessage.BillReminderCreated -> billCreatedMessage
                        TaskUserMessage.BillReminderFailed -> billFailedMessage
                        TaskUserMessage.ProjectSaved -> projectSavedMessage
                        TaskUserMessage.ProjectSaveFailed -> projectSaveFailedMessage
                        TaskUserMessage.GoalSaved -> goalSavedMessage
                        TaskUserMessage.GoalSaveFailed -> goalSaveFailedMessage
                        TaskUserMessage.JournalSaved -> journalSavedMessage
                        TaskUserMessage.JournalSaveFailed -> journalSaveFailedMessage
                        TaskUserMessage.AttachmentAdded -> attachmentAddedMessage
                        TaskUserMessage.AttachmentAddFailed -> attachmentAddFailedMessage
                        TaskUserMessage.SharedListCreated -> sharedListCreatedMessage
                        TaskUserMessage.SharedListCreateFailed -> sharedListCreateFailedMessage
                        TaskUserMessage.SharedListJoined -> sharedListJoinedMessage
                        TaskUserMessage.SharedListJoinFailed -> sharedListJoinFailedMessage
                        TaskUserMessage.PlaceSaved -> placeSavedMessage
                        TaskUserMessage.PlaceSaveFailed -> placeSaveFailedMessage
                        TaskUserMessage.CalendarPermissionNeeded -> calendarPermissionNeededMessage
                        TaskUserMessage.CalendarSyncDisabled -> calendarSyncDisabledMessage
                        TaskUserMessage.CalendarSyncNoCalendar -> calendarSyncNoCalendarMessage
                        TaskUserMessage.CalendarSyncFailed -> calendarSyncFailedMessage
                        is TaskUserMessage.CalendarSyncSuccess -> calendarSyncSuccessTemplate.format(
                            message.pushed,
                            message.pulled,
                            message.updated,
                        )
                        TaskUserMessage.ExpenseSaved -> expenseSavedMessage
                        TaskUserMessage.ExpenseSaveFailed -> expenseSaveFailedMessage
                        TaskUserMessage.ReceiptOcrFailed -> receiptOcrFailedMessage
                        is TaskUserMessage.ContactsImportSuccess -> resources.getString(
                            R.string.contacts_import_success,
                            message.imported,
                            message.merges,
                        )
                        is TaskUserMessage.ContactsImportUndoSuccess -> resources.getString(
                            R.string.contacts_import_undo_success,
                            message.removed,
                        )
                        TaskUserMessage.ContactsImportFailed -> contactsImportFailedMessage
                        TaskUserMessage.ContactsPermissionNeeded ->
                            contactsPermissionNeededMessage
                        TaskUserMessage.PeopleMerged -> peopleMergedMessage
                        TaskUserMessage.SharedListInviteRenewed ->
                            sharedListInviteRenewedMessage
                        TaskUserMessage.SharedListInviteRenewFailed ->
                            sharedListInviteRenewFailedMessage
                        is TaskUserMessage.TodayBrief -> resources.getString(
                            R.string.today_brief_snackbar,
                            message.openTasks,
                            message.habitsDue,
                            message.overdue,
                            message.loadMinutes,
                        )
                    }
                    snackbarHostState.showSnackbar(text)
                }
            }
            onMessageShown()
        }
    }
}
