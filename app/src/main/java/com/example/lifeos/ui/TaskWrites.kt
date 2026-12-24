package com.example.lifeos.ui

import com.example.lifeos.domain.BuiltInRoutines
import com.example.lifeos.domain.BulkEditRules
import com.example.lifeos.domain.FocusHistoryRules
import com.example.lifeos.domain.MultilineAddMode
import com.example.lifeos.domain.MultilineAddRules
import com.example.lifeos.domain.QuickAddParseSummary
import com.example.lifeos.domain.QuickAddTaskCalculator
import com.example.lifeos.domain.QuickAddTextParser
import com.example.lifeos.domain.parseIgnoredCueKinds
import com.example.lifeos.domain.ShareCaptureInput
import com.example.lifeos.domain.ShareCaptureRules
import com.example.lifeos.domain.StagedShareAttachment
import com.example.lifeos.domain.WriteAttemptRules
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.HabitPause
import com.example.lifeos.domain.model.withHabitPause
import com.example.lifeos.domain.model.ProjectTaskColumn
import com.example.lifeos.domain.model.RoutineSlot
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.domain.repository.AttachmentRepository
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.PlaceRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.TaskTemplateRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.attachment.ContentAttachmentReader
import com.example.lifeos.domain.usecase.AddAttachmentParams
import com.example.lifeos.domain.usecase.AddAttachmentUseCase
import com.example.lifeos.domain.usecase.AddTaskParams
import com.example.lifeos.domain.usecase.AddTaskUseCase
import com.example.lifeos.domain.usecase.ApplyRoutineTemplateUseCase
import com.example.lifeos.domain.usecase.CopyTaskUseCase
import com.example.lifeos.domain.usecase.DeleteTaskUseCase
import com.example.lifeos.domain.usecase.PromoteNoteToTaskUseCase
import com.example.lifeos.domain.usecase.PlanBlockMove
import com.example.lifeos.domain.usecase.RescheduleTaskDateUseCase
import com.example.lifeos.domain.usecase.HabitAmountEdit
import com.example.lifeos.domain.usecase.ToggleHabitCompletionResult
import com.example.lifeos.domain.usecase.ToggleHabitCompletionUseCase
import com.example.lifeos.domain.usecase.ToggleSubTaskUseCase
import com.example.lifeos.domain.usecase.ToggleTaskCompletionUseCase
import com.example.lifeos.domain.usecase.ToggleCompletionResult
import com.example.lifeos.domain.usecase.SeriesEditConflict
import com.example.lifeos.domain.usecase.TaskPrerequisiteCycle
import com.example.lifeos.domain.usecase.UpdateTaskUseCase
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Yazma sonucu. ViewModel bunu UI state'e uygular; bu sınıf state tutmaz
 * (geri al anlık listesi hariç).
 */
data class TaskWriteOutcome(
    val message: TaskUserMessage? = null,
    val closeEditor: Boolean = false,
    val reloadDates: Boolean = false,
    val refreshStats: Boolean = false,
    val refreshWidget: Boolean = false,
    val syncGeofences: Boolean = false,
    val selectDate: LocalDate? = null,
    val blockedCompletion: Pair<Task, List<Task>>? = null,
    val exitSelection: Boolean = false,
    /** T10: kısmi hatada seçimde kalacak kimlikler ([exitSelection] yerine). */
    val retainSelectionIds: Set<Long>? = null,
    val forceManualSort: Boolean = false,
    val createdTaskId: Long? = null,
)

/** T3: paylaşım staging sonucu. */
data class ShareCaptureStageResult(
    val draft: ShareCaptureEditorDraft,
    val droppedUnreadable: Boolean,
)

/**
 * Görev ekleme, güncelleme, silme ve toplu seçim yazmaları.
 */
class TaskWrites @Inject constructor(
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    private val personRepository: PersonRepository,
    private val placeRepository: PlaceRepository,
    private val addTaskUseCase: AddTaskUseCase,
    private val updateTaskUseCase: UpdateTaskUseCase,
    private val deleteTaskUseCase: DeleteTaskUseCase,
    private val toggleTaskCompletionUseCase: ToggleTaskCompletionUseCase,
    private val toggleSubTaskUseCase: ToggleSubTaskUseCase,
    private val toggleHabitCompletionUseCase: ToggleHabitCompletionUseCase,
    private val promoteNoteToTaskUseCase: PromoteNoteToTaskUseCase,
    private val applyRoutineTemplateUseCase: ApplyRoutineTemplateUseCase,
    private val copyTaskUseCase: CopyTaskUseCase,
    private val rescheduleTaskDateUseCase: RescheduleTaskDateUseCase,
    private val addAttachmentUseCase: AddAttachmentUseCase,
    private val attachmentRepository: AttachmentRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val taskTemplateRepository: TaskTemplateRepository,
    private val contentAttachmentReader: ContentAttachmentReader,
    private val schedule: TaskScheduleCommands,
) {
    private var pendingUndoTasks: List<Task> = emptyList()
    private var pendingCompletionUndo: Task? = null
    /** Ekleme yarıda kaldıysa aynı formla yeniden denemede update (S3). */
    private var pendingFailedAddFingerprint: String? = null
    private var pendingFailedAddTaskId: Long? = null

    suspend fun toggleHabit(habitId: Long, date: LocalDate): TaskWriteOutcome =
        afterHabitWrite(toggleHabitCompletionUseCase(habitId, date), date)

    suspend fun editHabitAmount(habitId: Long, date: LocalDate, edit: HabitAmountEdit): TaskWriteOutcome =
        afterHabitWrite(toggleHabitCompletionUseCase.editAmount(habitId, date, edit), date)

    suspend fun setHabitPause(habitId: Long, pause: HabitPause?): TaskWriteOutcome {
        val habit = taskRepository.withTaskTransaction {
            val current = requireNotNull(taskRepository.getTaskById(habitId))
            current.withHabitPause(pause, LocalDate.now()).also { taskRepository.updateTask(it) }
        }
        val message = try {
            if (habit.hasNotification) schedule.schedule(habit)
            null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            TaskUserMessage.TaskUpdatedAlarmSyncFailed
        }
        return TaskWriteOutcome(message = message, refreshStats = true, refreshWidget = true)
    }

    private fun afterHabitWrite(result: ToggleHabitCompletionResult, date: LocalDate): TaskWriteOutcome {
        val (habit, isDoneForDate) = result
        var message: TaskUserMessage? = null
        if (habit != null && habit.hasNotification && date == LocalDate.now()) {
            try {
                if (isDoneForDate) {
                    schedule.cancel(habit.id)
                } else if (!habit.isArchived) {
                    schedule.schedule(habit)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                message = TaskUserMessage.TaskUpdatedAlarmSyncFailed
            }
        }
        return TaskWriteOutcome(message = message, refreshStats = true, refreshWidget = true)
    }

    suspend fun promoteNote(noteId: Long, date: LocalDate): TaskWriteOutcome {
        return runCatching {
            promoteNoteToTaskUseCase(noteId, date) ?: error("note missing")
        }.fold(
            onSuccess = { _ ->
                TaskWriteOutcome(
                    message = TaskUserMessage.NotePromoted,
                    reloadDates = true,
                    refreshStats = true,
                    refreshWidget = true,
                )
            },
        ) { TaskWriteOutcome(message = TaskUserMessage.NotePromoteFailed) }
    }

    suspend fun applyRoutine(
        slot: RoutineSlot,
        date: LocalDate,
        fallbackCategoryId: Long?,
    ): TaskWriteOutcome {
        return runCatching {
            val template = BuiltInRoutines.bySlot(slot)
            val result = applyRoutineTemplateUseCase(
                template = template,
                date = date,
                fallbackCategoryId = fallbackCategoryId,
            )
            val scheduled = result.created.filter { it.hasNotification && !it.isCompleted }
            if (scheduled.isNotEmpty()) {
                schedule.scheduleAll(scheduled)
            }
            TaskWriteOutcome(
                message = TaskUserMessage.RoutineApplied(result.created.size),
                reloadDates = true,
                refreshStats = true,
                refreshWidget = true,
            )
        }.getOrElse {
            TaskWriteOutcome(message = TaskUserMessage.RoutineApplyFailed)
        }
    }

    /**
     * Paylaşım URI'larını hemen okur (geçici izin kaybolmadan).
     * Okunamayanlar düşer; metin/başlıkla devam edilir.
     */
    suspend fun stageIncomingShare(input: ShareCaptureInput): ShareCaptureStageResult? {
        val planned = ShareCaptureRules.plan(input) ?: return null
        val staged = mutableListOf<StagedShareAttachment>()
        val readableUris = mutableSetOf<String>()
        for (stream in planned.pendingAttachments) {
            val read = contentAttachmentReader.read(
                uri = stream.uri,
                mimeType = stream.mimeType,
                displayName = stream.displayName,
            )
            if (read == null) continue
            readableUris += stream.uri
            staged += StagedShareAttachment(
                displayName = read.displayName,
                mimeType = read.mimeType,
                bytes = read.bytes,
            )
        }
        val continued = ShareCaptureRules.continueWithoutUnreadables(planned, readableUris)
        return ShareCaptureStageResult(
            draft = ShareCaptureEditorDraft(
                title = continued.title,
                description = continued.description,
                stagedAttachments = staged,
            ),
            droppedUnreadable = ShareCaptureRules.hasDroppedAttachments(planned, continued),
        )
    }

    suspend fun add(
        form: AddTaskForm,
        date: LocalDate?,
        stagedAttachments: List<StagedShareAttachment> = emptyList(),
    ): TaskWriteOutcome {
        val fingerprint = WriteAttemptRules.taskFingerprint(
            title = form.title,
            date = date,
            kind = form.kind,
            categoryId = form.categoryId,
        )
        var touchedTaskId: Long? = null
        return try {
            val tasksToSchedule: List<Task>
            val reloadDates: Boolean
            if (WriteAttemptRules.matchesPending(
                    pendingFingerprint = pendingFailedAddFingerprint,
                    pendingTaskId = pendingFailedAddTaskId,
                    currentFingerprint = fingerprint,
                )
            ) {
                val pendingId = pendingFailedAddTaskId!!
                val existing = taskRepository.getTaskById(pendingId)
                if (existing != null) {
                    touchedTaskId = existing.id
                    val params = form.toUpdateTaskParams(existing).copy(date = existing.date)
                    val result = updateTaskUseCase(params)
                    tasksToSchedule = result.tasksToSchedule
                    reloadDates = result.newOccurrences.isNotEmpty()
                } else {
                    clearPendingFailedAdd()
                    val result = addTaskUseCase(form.toAddTaskParams(date))
                    touchedTaskId = result.primary.id
                    tasksToSchedule = result.tasksToSchedule
                    reloadDates = true
                }
            } else {
                val result = addTaskUseCase(form.toAddTaskParams(date))
                touchedTaskId = result.primary.id
                tasksToSchedule = result.tasksToSchedule
                reloadDates = true
            }
            val taskId = requireNotNull(touchedTaskId)
            var attachmentFailed = false
            for (staged in stagedAttachments) {
                val attached = addAttachmentUseCase(
                    AddAttachmentParams(
                        displayName = staged.displayName,
                        mimeType = staged.mimeType,
                        bytes = staged.bytes,
                        taskId = taskId,
                    ),
                )
                if (attached == null) attachmentFailed = true
            }
            val scheduleMessage = if (form.hasNotification && tasksToSchedule.isNotEmpty()) {
                schedule.messageFor(schedule.scheduleAll(tasksToSchedule))
            } else {
                TaskUserMessage.TaskAdded
            }
            val message = if (attachmentFailed) {
                TaskUserMessage.AttachmentAddFailed
            } else {
                scheduleMessage
            }
            clearPendingFailedAdd()
            TaskWriteOutcome(
                message = message,
                closeEditor = true,
                reloadDates = reloadDates,
                refreshStats = true,
                refreshWidget = true,
                syncGeofences = true,
                createdTaskId = taskId,
            )
        } catch (cycle: TaskPrerequisiteCycle) {
            TaskWriteOutcome(message = TaskUserMessage.PrerequisiteCycle(cycle.taskTitle, cycle.prerequisiteTitle))
        } catch (_: Throwable) {
            if (touchedTaskId != null) {
                pendingFailedAddFingerprint = fingerprint
                pendingFailedAddTaskId = touchedTaskId
            }
            // closeEditor=false: form ve taslak korunur (S3).
            TaskWriteOutcome(message = TaskUserMessage.TaskAddFailed)
        }
    }

    suspend fun update(form: AddTaskForm, existing: Task): TaskWriteOutcome {
        if (form.seriesScope == null) {
            schedule.cancel(existing.id)
            schedule.cancelGeofence(existing.id)
        }
        val result = try {
            updateTaskUseCase(form.toUpdateTaskParams(existing))
        } catch (_: SeriesEditConflict) {
            return TaskWriteOutcome(message = TaskUserMessage.SeriesEditConflict)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            if (form.seriesScope == null &&
                (existing.hasNotification || existing.contextReminderPolicy.locationFallbackAt != null) &&
                !existing.isCompleted && !existing.isArchived
            ) {
                try {
                    schedule.schedule(existing)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // The persisted record is still available for the next alarm sync.
                }
            }
            return if (failure is TaskPrerequisiteCycle) {
                TaskWriteOutcome(
                    message = TaskUserMessage.PrerequisiteCycle(failure.taskTitle, failure.prerequisiteTitle),
                    syncGeofences = form.seriesScope == null,
                )
            } else {
                TaskWriteOutcome(message = TaskUserMessage.TaskUpdateFailed)
            }
        }

        val message = try {
            if (form.seriesScope != null) {
                schedule.cancelAll(result.changedIds)
                schedule.cancelGeofences(result.changedIds)
            }
            schedule.messageFor(
                results = schedule.scheduleAll(result.tasksToSchedule),
                success = TaskUserMessage.TaskUpdated,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            TaskUserMessage.TaskUpdatedAlarmSyncFailed
        }
        return TaskWriteOutcome(
            message = message,
            closeEditor = true,
            reloadDates = form.seriesScope != null || result.newOccurrences.isNotEmpty(),
            refreshStats = true,
            refreshWidget = true,
            syncGeofences = true,
        )
    }

    suspend fun updateCompletion(
        taskId: Long,
        isCompleted: Boolean,
        forceBlocked: Boolean,
        completedBy: String? = null,
    ): TaskWriteOutcome {
        val before = if (isCompleted) taskRepository.getTaskById(taskId) else null
        val result = toggleTaskCompletionUseCase(
            taskId = taskId,
            isCompleted = isCompleted,
            forceBlocked = forceBlocked,
            completedBy = completedBy,
        )
        return completionOutcome(before, result, isCompleted)
    }

    suspend fun moveProjectTask(
        projectId: Long,
        taskId: Long,
        column: ProjectTaskColumn,
        resolveResponse: Boolean,
    ): TaskWriteOutcome {
        val move = try {
            toggleTaskCompletionUseCase.moveProjectTask(projectId, taskId, column, resolveResponse)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return TaskWriteOutcome(message = TaskUserMessage.TaskUpdateFailed)
        } ?: return TaskWriteOutcome(message = TaskUserMessage.TaskUpdateFailed)

        val result = move.completion
        return try {
            if (move.previous.isCompleted != result.isCompleted || result.isBlocked || result.reopenConflict) {
                completionOutcome(move.previous, result, column == ProjectTaskColumn.DONE)
            } else {
                if (move.cancelFollowUp) schedule.cancel(taskId)
                TaskWriteOutcome(refreshStats = true, refreshWidget = true)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            TaskWriteOutcome(
                message = TaskUserMessage.TaskUpdatedAlarmSyncFailed,
                reloadDates = result.successor != null || result.removedSuccessorId != null,
                refreshStats = true,
                refreshWidget = true,
            )
        }
    }

    private fun completionOutcome(
        before: Task?,
        result: ToggleCompletionResult,
        isCompleted: Boolean,
    ): TaskWriteOutcome {
        if (result.isBlocked && (result.task != null)) {
            return TaskWriteOutcome(blockedCompletion = result.task to result.blockingTasks)
        }
        if (result.reopenConflict) return TaskWriteOutcome(message = TaskUserMessage.RepeatReopenConflict)
        syncCompletionSchedule(result)
        if (isCompleted && result.isCompleted && (before != null) && !before.isCompleted) {
            pendingUndoTasks = emptyList()
            pendingCompletionUndo = before
            return TaskWriteOutcome(
                message = TaskUserMessage.TaskCompleted,
                reloadDates = result.successor != null,
                refreshStats = true,
                refreshWidget = true,
            )
        }
        if (!isCompleted) {
            pendingCompletionUndo = null
        }
        return TaskWriteOutcome(reloadDates = result.removedSuccessorId != null, refreshStats = true, refreshWidget = true)
    }

    private fun syncCompletionSchedule(result: ToggleCompletionResult) {
        schedule.syncAfterCompletion(result.task, result.isCompleted)
        result.removedSuccessorId?.let(schedule::cancel)
        result.successor?.takeIf { it.hasNotification }?.let(schedule::schedule)
    }

    suspend fun copyToDate(taskId: Long, targetDate: LocalDate): TaskWriteOutcome {
        val copied = copyTaskUseCase(taskId, targetDate) ?: return TaskWriteOutcome(
            message = TaskUserMessage.TaskCopyFailed,
        )
        syncAlarmsAfterReschedule(listOf(copied))
        return TaskWriteOutcome(
            message = TaskUserMessage.TaskCopied,
            reloadDates = true,
            refreshStats = true,
            refreshWidget = true,
            syncGeofences = true,
            selectDate = targetDate,
            createdTaskId = copied.id,
        )
    }

    suspend fun reschedule(taskId: Long, targetDate: LocalDate): TaskWriteOutcome {
        val existing = taskRepository.getTaskById(taskId) ?: return TaskWriteOutcome()
        if (existing.date == targetDate) return TaskWriteOutcome()
        val updated = rescheduleTaskDateUseCase(taskId, targetDate) ?: return TaskWriteOutcome()
        syncAlarmsAfterReschedule(listOf(updated))
        return TaskWriteOutcome(
            message = TaskUserMessage.TaskRescheduled(),
            reloadDates = true,
            refreshStats = true,
            refreshWidget = true,
            syncGeofences = true,
        )
    }

    fun weeklyDistributionApplied(tasks: List<Task>): TaskWriteOutcome =
        planPlacementsApplied(tasks, TaskUserMessage.WeeklyDistributionApplied(tasks.size))

    fun dayRecoveryApplied(tasks: List<Task>): TaskWriteOutcome =
        planPlacementsApplied(tasks, TaskUserMessage.DayRecoveryApplied(tasks.size))

    private fun planPlacementsApplied(tasks: List<Task>, message: TaskUserMessage): TaskWriteOutcome {
        syncAlarmsAfterReschedule(tasks)
        return TaskWriteOutcome(
            message = message,
            reloadDates = true,
            refreshStats = true,
            refreshWidget = true,
            syncGeofences = true,
        )
    }

    suspend fun movePlanBlock(
        taskId: Long,
        date: LocalDate,
        time: LocalTime,
        expectedTask: Task? = null,
    ): TaskWriteOutcome {
        val move = rescheduleTaskDateUseCase.movePlanBlock(taskId, date, time, expectedTask)
        return when {
            move != null -> planBlockMoved(move)
            expectedTask != null -> TaskWriteOutcome(message = TaskUserMessage.TaskUpdateFailed)
            else -> TaskWriteOutcome()
        }
    }

    fun planBlockMoved(move: PlanBlockMove): TaskWriteOutcome =
        applyPlanBlockSchedule(move.after, TaskUserMessage.PlanBlockMoved(move))

    suspend fun undoPlanBlockMove(move: PlanBlockMove): TaskWriteOutcome {
        val restored = rescheduleTaskDateUseCase.undoPlanBlockMove(move)
            ?: return TaskWriteOutcome(message = TaskUserMessage.TaskUpdateFailed)
        return applyPlanBlockSchedule(restored, TaskUserMessage.PlanBlockMoveReverted)
    }

    private fun applyPlanBlockSchedule(task: Task, message: TaskUserMessage): TaskWriteOutcome {
        syncAlarmsAfterReschedule(listOf(task))
        return TaskWriteOutcome(
            message = message,
            reloadDates = true,
            refreshStats = true,
            refreshWidget = true,
            syncGeofences = true,
        )
    }

    suspend fun movePreparationToEvening(task: Task): TaskWriteOutcome {
        val move = try {
            rescheduleTaskDateUseCase.movePreparationToEvening(task)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } ?: return TaskWriteOutcome(message = TaskUserMessage.TaskUpdateFailed)

        if (move.before.date != move.after.date && move.after.hasNotification) {
            syncAlarmsAfterReschedule(listOf(move.after))
        }
        return TaskWriteOutcome(
            message = TaskUserMessage.TaskRescheduled(),
            reloadDates = true,
            refreshStats = true,
            refreshWidget = true,
            syncGeofences = true,
        )
    }

    suspend fun rescheduleThisEvening(taskId: Long): TaskWriteOutcome {
        val updated = rescheduleTaskDateUseCase.toThisEvening(taskId) ?: return TaskWriteOutcome()
        syncAlarmsAfterReschedule(listOf(updated))
        return TaskWriteOutcome(
            message = TaskUserMessage.TaskRescheduled(),
            reloadDates = true,
            refreshStats = true,
            refreshWidget = true,
            syncGeofences = true,
        )
    }

    suspend fun rescheduleManyThisEvening(ids: Collection<Long>): TaskWriteOutcome {
        if (ids.isEmpty()) return TaskWriteOutcome()
        val succeeded = mutableListOf<Task>()
        val failedIds = linkedSetOf<Long>()
        ids.forEach { id ->
            val existing = taskRepository.getTaskById(id)
            if ((existing == null) || !BulkEditRules.canMoveDate(existing)) {
                failedIds += id
                return@forEach
            }
            runCatching { rescheduleTaskDateUseCase.toThisEvening(id) }
                .onSuccess { updated ->
                    if (updated != null) {
                        succeeded += updated
                    } else {
                        failedIds += id
                    }
                }
                .onFailure { failedIds += id }
        }
        return bulkMoveOutcome(
            succeeded = succeeded,
            failedIds = failedIds,
            syncAlarms = true,
        )
    }

    suspend fun rescheduleMany(ids: Collection<Long>, targetDate: LocalDate): TaskWriteOutcome {
        if (ids.isEmpty()) return TaskWriteOutcome()
        val succeeded = mutableListOf<Task>()
        val failedIds = linkedSetOf<Long>()
        ids.forEach { id ->
            val existing = taskRepository.getTaskById(id)
            if ((existing == null) || !BulkEditRules.canMoveDate(existing)) {
                failedIds += id
                return@forEach
            }
            if (existing.date == targetDate) {
                succeeded += existing
                return@forEach
            }
            runCatching { rescheduleTaskDateUseCase(id, targetDate) }
                .onSuccess { updated ->
                    if (updated != null) {
                        succeeded += updated
                    } else {
                        failedIds += id
                    }
                }
                .onFailure { failedIds += id }
        }
        return bulkMoveOutcome(
            succeeded = succeeded,
            failedIds = failedIds,
            syncAlarms = true,
        )
    }

    /** T10: seçilenleri alana (kategoriye) taşı. */
    suspend fun moveSelectedToCategory(
        ids: Collection<Long>,
        categoryId: Long,
    ): TaskWriteOutcome {
        if (ids.isEmpty()) return TaskWriteOutcome()
        val categories = categoryRepository.getAllCategoriesSync()
        if (categories.none { it.id == categoryId }) {
            return TaskWriteOutcome(
                message = TaskUserMessage.BulkEditFailed,
                retainSelectionIds = ids.toSet(),
            )
        }
        val succeeded = mutableListOf<Task>()
        val failedIds = linkedSetOf<Long>()
        ids.forEach { id ->
            val existing = taskRepository.getTaskById(id)
            if ((existing == null) || !BulkEditRules.canMoveCategory(existing)) {
                failedIds += id
                return@forEach
            }
            if (existing.categoryId == categoryId) {
                succeeded += existing
                return@forEach
            }
            runCatching {
                taskRepository.updateTask(existing.copy(categoryId = categoryId))
                existing.copy(categoryId = categoryId)
            }
                .onSuccess { succeeded += it }
                .onFailure { failedIds += id }
        }
        return bulkMoveOutcome(
            succeeded = succeeded,
            failedIds = failedIds,
            syncAlarms = false,
        )
    }

    /** T10: seçilenleri projeye taşı; [projectId] null ise bağı kaldırır. */
    suspend fun moveSelectedToProject(
        ids: Collection<Long>,
        projectId: Long?,
    ): TaskWriteOutcome {
        if (ids.isEmpty()) return TaskWriteOutcome()
        val succeeded = mutableListOf<Task>()
        val failedIds = linkedSetOf<Long>()
        ids.forEach { id ->
            val existing = taskRepository.getTaskById(id)
            if ((existing == null) || !BulkEditRules.canMoveProject(existing)) {
                failedIds += id
                return@forEach
            }
            if (existing.projectId == projectId) {
                succeeded += existing
                return@forEach
            }
            runCatching {
                taskRepository.updateTask(existing.copy(projectId = projectId))
                existing.copy(projectId = projectId)
            }
                .onSuccess { succeeded += it }
                .onFailure { failedIds += id }
        }
        return bulkMoveOutcome(
            succeeded = succeeded,
            failedIds = failedIds,
            syncAlarms = false,
        )
    }

    private fun bulkMoveOutcome(
        succeeded: List<Task>,
        failedIds: Set<Long>,
        syncAlarms: Boolean,
    ): TaskWriteOutcome {
        val result = BulkEditRules.BatchResult(
            succeededIds = succeeded.map { it.id }.toSet(),
            failedIds = failedIds,
        )
        if (result.isEmpty) return TaskWriteOutcome()
        if (syncAlarms && succeeded.isNotEmpty()) {
            syncAlarmsAfterReschedule(succeeded)
        }
        val message = when {
            result.hasFailure && result.hasSuccess -> TaskUserMessage.BulkEditPartial(
                succeededCount = result.succeededIds.size,
                failedCount = result.failedIds.size,
            )
            result.hasFailure -> TaskUserMessage.BulkEditFailed
            else -> TaskUserMessage.BulkEditMoved(result.succeededIds.size)
        }
        return when (val selection = BulkEditRules.selectionAfterBatch(result)) {
            BulkEditRules.SelectionAfterBatch.Unchanged -> TaskWriteOutcome(message = message)
            BulkEditRules.SelectionAfterBatch.Exit -> TaskWriteOutcome(
                message = message,
                exitSelection = true,
                reloadDates = true,
                refreshStats = true,
                refreshWidget = true,
                syncGeofences = syncAlarms,
            )
            is BulkEditRules.SelectionAfterBatch.Retain -> TaskWriteOutcome(
                message = message,
                retainSelectionIds = selection.ids,
                reloadDates = result.hasSuccess,
                refreshStats = result.hasSuccess,
                refreshWidget = result.hasSuccess,
                syncGeofences = syncAlarms && result.hasSuccess,
            )
        }
    }

    suspend fun toggleStarred(taskId: Long): TaskWriteOutcome {
        val task = taskRepository.getTaskById(taskId) ?: return TaskWriteOutcome()
        taskRepository.updateTask(task.copy(isStarred = !task.isStarred))
        return TaskWriteOutcome(refreshWidget = true)
    }

    /** X2: odak oturumu dakikalarını göreve ekler. */
    suspend fun logFocusMinutes(taskId: Long, minutes: Int): TaskWriteOutcome {
        if (!FocusHistoryRules.shouldOfferSave(minutes)) return TaskWriteOutcome()
        val task = taskRepository.getTaskById(taskId) ?: return TaskWriteOutcome()
        if (task.isInTrash) return TaskWriteOutcome()
        val total = FocusHistoryRules.applyLoggedMinutes(task.loggedMinutes, minutes)
        taskRepository.updateTask(task.copy(loggedMinutes = total))
        return TaskWriteOutcome(
            message = TaskUserMessage.FocusTimeLogged(
                sessionMinutes = minutes,
                totalLoggedMinutes = total,
                estimatedMinutes = task.estimatedMinutes,
            ),
            refreshWidget = true,
        )
    }

    suspend fun reorder(orderedIds: List<Long>): TaskWriteOutcome {
        if (orderedIds.isEmpty()) return TaskWriteOutcome()
        taskRepository.reorderTasks(orderedIds)
        return TaskWriteOutcome(forceManualSort = true, refreshWidget = true)
    }

    suspend fun updateSubTask(
        taskId: Long,
        subTaskId: String,
        isCompleted: Boolean,
    ): TaskWriteOutcome {
        val result = toggleSubTaskUseCase(taskId, subTaskId, isCompleted)
        val task = result.task ?: return TaskWriteOutcome()
        if (result.isBlocked) {
            return TaskWriteOutcome(blockedCompletion = task to result.blockingTasks)
        }
        val completion = result.completion ?: return TaskWriteOutcome()
        if (completion.reopenConflict) return TaskWriteOutcome(message = TaskUserMessage.RepeatReopenConflict)
        syncCompletionSchedule(completion)
        return TaskWriteOutcome(
            reloadDates = completion.successor != null || completion.removedSuccessorId != null,
            refreshStats = true,
            refreshWidget = true,
        )
    }

    suspend fun quickAdd(
        title: String,
        date: LocalDate,
        notificationTime: LocalTime?,
        selectedDate: LocalDate,
        ignoredCueKinds: Set<String> = emptySet(),
    ): TaskWriteOutcome {
        if (title.isBlank()) return TaskWriteOutcome()
        val now = LocalDateTime.now()
        val ignored = parseIgnoredCueKinds(ignoredCueKinds)
        val parseSummary = QuickAddParseSummary.fromParsed(
            QuickAddTextParser.parse(
                title.trim(),
                today = now.toLocalDate(),
                ignoredKinds = ignored,
            ),
            ignoredKinds = ignored,
        )
        val params = QuickAddTaskCalculator.plan(
            rawTitle = title,
            selectedDate = date,
            explicitNotificationTime = notificationTime,
            preferences = userPreferencesRepository.preferencesFlow.first(),
            categories = categoryRepository.getAllCategoriesSync(),
            people = personRepository.getAllPeople().filterNot { it.isArchived },
            places = placeRepository.getAllPlaces().filterNot { it.isArchived },
            now = now,
            ignoredKinds = ignored,
        ) ?: return TaskWriteOutcome()
        return runCatching {
            val result = addTaskUseCase(params)
            schedule.scheduleAll(result.tasksToSchedule)
            val dateChanged = params.date != selectedDate
            val understood = TaskUserMessage.QuickAddUnderstood(
                summary = parseSummary.summaryLine().ifBlank { params.title },
                titleOnly = !parseSummary.hasCues,
            )
            TaskWriteOutcome(
                message = understood,
                reloadDates = !dateChanged,
                refreshStats = true,
                refreshWidget = true,
                syncGeofences = true,
                selectDate = params.date?.takeIf { dateChanged },
            )
        }.getOrElse {
            TaskWriteOutcome(message = TaskUserMessage.TaskAddFailed)
        }
    }

    /**
     * T2: önizlenen satırları ayrı görevler veya tek kontrol listesi olarak kaydeder.
     * Boş satırlar zaten [lines] dışındadır; kısmi hata başarılı kayıtları korur.
     */
    suspend fun multilineAdd(
        lines: List<String>,
        mode: MultilineAddMode,
        date: LocalDate,
        notificationTime: LocalTime?,
        selectedDate: LocalDate,
    ): TaskWriteOutcome {
        val usable = lines.map { it.trim() }.filter { it.isNotEmpty() }
        if (usable.isEmpty()) return TaskWriteOutcome()
        val preferences = userPreferencesRepository.preferencesFlow.first()
        val categories = categoryRepository.getAllCategoriesSync()
        val people = personRepository.getAllPeople().filterNot { it.isArchived }
        val places = placeRepository.getAllPlaces().filterNot { it.isArchived }
        val now = LocalDateTime.now()

        return when (mode) {
            MultilineAddMode.SEPARATE_TASKS -> {
                var created = 0
                var anyScheduled = false
                var lastDate: LocalDate? = null
                for (title in usable) {
                    val params = QuickAddTaskCalculator.plan(
                        rawTitle = title,
                        selectedDate = date,
                        explicitNotificationTime = notificationTime,
                        preferences = preferences,
                        categories = categories,
                        people = people,
                        places = places,
                        now = now,
                    ) ?: continue
                    runCatching {
                        val result = addTaskUseCase(params)
                        schedule.scheduleAll(result.tasksToSchedule)
                        if (result.tasksToSchedule.isNotEmpty()) anyScheduled = true
                        created++
                        lastDate = params.date
                    }
                }
                if (created == 0) {
                    TaskWriteOutcome(message = TaskUserMessage.TaskAddFailed)
                } else {
                    val dateChanged = lastDate != null && lastDate != selectedDate
                    TaskWriteOutcome(
                        message = TaskUserMessage.MultilineAddCreated(
                            createdCount = created,
                            asChecklist = false,
                        ),
                        reloadDates = !dateChanged,
                        refreshStats = true,
                        refreshWidget = true,
                        syncGeofences = anyScheduled,
                        selectDate = lastDate?.takeIf { dateChanged },
                    )
                }
            }
            MultilineAddMode.CHECKLIST -> {
                val plan = MultilineAddRules.planChecklist(usable)
                    ?: return TaskWriteOutcome()
                val params = QuickAddTaskCalculator.plan(
                    rawTitle = plan.title,
                    selectedDate = date,
                    explicitNotificationTime = notificationTime,
                    preferences = preferences,
                    categories = categories,
                    people = people,
                    places = places,
                    now = now,
                )?.copy(subtasks = plan.subtasks)
                    ?: return TaskWriteOutcome(message = TaskUserMessage.TaskAddFailed)
                runCatching {
                    val result = addTaskUseCase(params)
                    schedule.scheduleAll(result.tasksToSchedule)
                    val dateChanged = params.date != selectedDate
                    TaskWriteOutcome(
                        message = TaskUserMessage.MultilineAddCreated(
                            createdCount = 1,
                            asChecklist = true,
                        ),
                        reloadDates = !dateChanged,
                        refreshStats = true,
                        refreshWidget = true,
                        syncGeofences = true,
                        selectDate = params.date?.takeIf { dateChanged },
                    )
                }.getOrElse {
                    TaskWriteOutcome(message = TaskUserMessage.TaskAddFailed)
                }
            }
        }
    }

    suspend fun applyAssistantTemplate(templateId: String, date: LocalDate): TaskWriteOutcome {
        val template = taskTemplateRepository.templatesFlow.first()
            .find { it.id == templateId }
            ?: return TaskWriteOutcome()
        val preferences = userPreferencesRepository.preferencesFlow.first()
        val categories = categoryRepository.getAllCategoriesSync()
        val categoryId = template.categoryId
            ?.takeIf { id -> categories.any { it.id == id } }
            ?: preferences.defaultCategoryId?.takeIf { id -> categories.any { it.id == id } }
            ?: categories.firstOrNull()?.id
            ?: return TaskWriteOutcome()
        return runCatching {
            val result = addTaskUseCase(
                AddTaskParams(
                    title = template.title,
                    description = template.description,
                    date = date,
                    isRepeating = template.isRepeating,
                    repeatInterval = template.repeatInterval,
                    repeatType = template.repeatType,
                    repeatOptions = template.repeatOptions,
                    notificationTime = preferences.defaultNotificationTime,
                    hasNotification = template.hasNotification,
                    remindBeforeOffsets = template.remindBeforeOffsets.ifEmpty {
                        listOf(preferences.defaultRemindBeforeMinutes)
                    },
                    categoryId = categoryId,
                    isStarred = template.isStarred,
                    kind = LifeItemKind.TASK,
                    subtasks = template.subtaskTitles.map { SubTask(title = it) },
                ),
            )
            schedule.scheduleAll(result.tasksToSchedule)
            TaskWriteOutcome(
                message = TaskUserMessage.TaskAdded,
                reloadDates = true,
                refreshStats = true,
                refreshWidget = true,
            )
        }.getOrElse {
            TaskWriteOutcome(message = TaskUserMessage.TaskAddFailed)
        }
    }

    suspend fun delete(task: Task): TaskWriteOutcome {
        pendingCompletionUndo = null
        pendingUndoTasks = listOf(task)
        val ids = deleteTaskUseCase.deleteOccurrence(task)
        schedule.cancelAll(ids)
        schedule.cancelGeofences(ids)
        return deleted(count = 1)
    }

    /** Tekrarlayan occurrence: bu seferi atla (seriyi silmez). */
    suspend fun skipOccurrence(task: Task): TaskWriteOutcome {
        pendingCompletionUndo = null
        pendingUndoTasks = listOf(task.copy(isSkipped = false))
        val ids = deleteTaskUseCase.skipOccurrence(task)
        schedule.cancelAll(ids)
        schedule.cancelGeofences(ids)
        return TaskWriteOutcome(
            message = TaskUserMessage.OccurrenceSkipped,
            reloadDates = true,
            refreshStats = true,
            refreshWidget = true,
            syncGeofences = true,
        )
    }

    suspend fun deleteCompletely(task: Task): TaskWriteOutcome {
        pendingCompletionUndo = null
        val seriesId = task.seriesId ?: task.id
        val snapshot = taskRepository.getTasksBySeriesId(seriesId).ifEmpty { listOf(task) }
        pendingUndoTasks = snapshot
        val deletedIds = deleteTaskUseCase.deleteCompletely(task)
        schedule.cancelAll(deletedIds)
        schedule.cancelGeofences(deletedIds)
        return deleted(count = snapshot.size.coerceAtLeast(1))
    }

    fun discardUndo() {
        pendingUndoTasks = emptyList()
        pendingCompletionUndo = null
    }

    suspend fun undo(): TaskWriteOutcome {
        val completion = pendingCompletionUndo
        if (completion != null) {
            pendingCompletionUndo = null
            pendingUndoTasks = emptyList()
            val outcome = updateCompletion(
                taskId = completion.id,
                isCompleted = false,
                forceBlocked = true,
            )
            return outcome.copy(message = outcome.message ?: TaskUserMessage.TaskRestored)
        }
        val snapshot = pendingUndoTasks
        if (snapshot.isEmpty()) return TaskWriteOutcome()
        pendingUndoTasks = emptyList()
        snapshot.forEach { task ->
            taskRepository.restoreTask(task.copy(deletedAt = null))
        }
        schedule.reschedule(
            snapshot.filter {
                it.hasNotification && !it.isCompleted && !it.isArchived
            },
        )
        return TaskWriteOutcome(
            message = TaskUserMessage.TaskRestored,
            reloadDates = true,
            refreshStats = true,
            refreshWidget = true,
            syncGeofences = true,
        )
    }

    suspend fun completeSelected(ids: Set<Long>): TaskWriteOutcome {
        if (ids.isEmpty()) return TaskWriteOutcome()
        var blocked: Pair<Task, List<Task>>? = null
        var createdSuccessor = false
        ids.forEach { taskId ->
            val result = toggleTaskCompletionUseCase(taskId, isCompleted = true)
            if (result.isBlocked && (result.task != null)) {
                if (blocked == null) {
                    blocked = result.task to result.blockingTasks
                }
                return@forEach
            }
            syncCompletionSchedule(result)
            createdSuccessor = createdSuccessor || result.successor != null
        }
        return TaskWriteOutcome(
            exitSelection = true,
            reloadDates = createdSuccessor,
            refreshStats = true,
            refreshWidget = true,
            blockedCompletion = blocked,
            syncGeofences = true,
        )
    }

    suspend fun setSelectedArchived(ids: Set<Long>, archived: Boolean): TaskWriteOutcome {
        if (ids.isEmpty()) return TaskWriteOutcome()
        ids.forEach { id ->
            val task = taskRepository.getTaskById(id) ?: return@forEach
            if (task.isArchived == archived) return@forEach
            taskRepository.updateTaskArchived(id, archived)
            if (archived) {
                schedule.cancel(id)
                schedule.cancelGeofence(id)
            } else if (task.hasNotification && !task.isCompleted) {
                schedule.schedule(task.copy(isArchived = false))
            }
        }
        return TaskWriteOutcome(
            message = if (archived) {
                TaskUserMessage.TasksArchived
            } else {
                TaskUserMessage.TasksUnarchived
            },
            exitSelection = true,
            reloadDates = true,
            refreshStats = true,
            refreshWidget = true,
            syncGeofences = true,
        )
    }

    suspend fun deleteSelected(ids: Set<Long>, knownTasks: List<Task>): TaskWriteOutcome {
        if (ids.isEmpty()) return TaskWriteOutcome()
        val tasksById = knownTasks.associateBy { it.id }
        val snapshot = mutableListOf<Task>()
        val deletedIds = mutableListOf<Long>()
        ids.forEach { id ->
            val task = tasksById[id] ?: taskRepository.getTaskById(id) ?: return@forEach
            snapshot += task
            deletedIds += deleteTaskUseCase.deleteOccurrence(task)
        }
        pendingCompletionUndo = null
        pendingUndoTasks = snapshot
        schedule.cancelAll(deletedIds)
        schedule.cancelGeofences(deletedIds)
        return deleted(count = snapshot.size.coerceAtLeast(1)).copy(exitSelection = true)
    }

    suspend fun addAttachment(action: TaskUserAction.AddAttachmentFromUri): TaskWriteOutcome {
        return runCatching {
            val read = contentAttachmentReader.read(
                uri = action.uri.toString(),
                mimeType = action.mimeType,
                displayName = action.displayName,
            ) ?: return@runCatching null
            addAttachmentUseCase(
                AddAttachmentParams(
                    displayName = read.displayName,
                    mimeType = read.mimeType,
                    bytes = read.bytes,
                    taskId = action.taskId,
                    personId = action.personId,
                    assetId = action.assetId,
                    projectId = action.projectId,
                ),
            )
        }.fold(
            onSuccess = { attachment ->
                if (attachment != null) {
                    TaskWriteOutcome(message = TaskUserMessage.AttachmentAdded)
                } else {
                    TaskWriteOutcome(message = TaskUserMessage.AttachmentAddFailed)
                }
            },
        ) { TaskWriteOutcome(message = TaskUserMessage.AttachmentAddFailed) }
    }

    suspend fun saveVoiceNote(taskId: Long, displayName: String, bytes: ByteArray): Boolean {
        val task = taskRepository.getTaskById(taskId)
        if (task?.kind != LifeItemKind.NOTE || task.deletedAt != null) return false
        return addAttachmentUseCase(
            AddAttachmentParams(
                displayName = displayName,
                mimeType = "audio/mp4",
                bytes = bytes,
                taskId = taskId,
            ),
        ) != null
    }

    suspend fun deleteAttachment(attachmentId: Long): TaskWriteOutcome {
        val attachment = attachmentRepository.getAttachmentById(attachmentId)
            ?: return TaskWriteOutcome()
        attachmentRepository.deleteAttachment(attachment)
        return TaskWriteOutcome()
    }

    suspend fun saveTemplate(name: String, form: AddTaskForm): TaskWriteOutcome {
        val trimmedName = name.trim().ifBlank { form.title.trim() }
        if (trimmedName.isEmpty() || form.title.isBlank()) return TaskWriteOutcome()
        taskTemplateRepository.saveTemplate(
            TaskTemplate(
                id = UUID.randomUUID().toString(),
                name = trimmedName,
                title = form.title.trim(),
                description = form.description.trim(),
                isStarred = form.isStarred,
                categoryId = form.categoryId,
                hasNotification = form.hasNotification,
                remindBeforeOffsets = form.remindBeforeOffsets,
                isRepeating = form.isRepeating,
                repeatType = form.repeatType,
                repeatOptions = form.repeatOptions,
                repeatInterval = form.repeatInterval,
                subtaskTitles = form.subtasks
                    .asSequence()
                    .map { it.title.trim() }
                    .filter { it.isNotEmpty() }
                    .toList(),
            ),
        )
        return TaskWriteOutcome(message = TaskUserMessage.TemplateSaved)
    }

    private fun syncAlarmsAfterReschedule(tasks: Collection<Task>) {
        tasks.forEach { task ->
            schedule.cancel(task.id)
            if (task.hasNotification && !task.isCompleted && !task.isArchived) {
                schedule.schedule(task)
            }
        }
    }

    private fun clearPendingFailedAdd() {
        pendingFailedAddFingerprint = null
        pendingFailedAddTaskId = null
    }

    private fun deleted(count: Int): TaskWriteOutcome = TaskWriteOutcome(
        message = TaskUserMessage.TaskDeleted(count),
        reloadDates = true,
        refreshStats = true,
        refreshWidget = true,
    )
}
