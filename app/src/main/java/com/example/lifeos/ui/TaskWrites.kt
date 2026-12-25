package com.example.lifeos.ui

import com.example.lifeos.domain.BuiltInRoutines
import com.example.lifeos.domain.FocusHistoryRules
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.ProjectTaskColumn
import com.example.lifeos.domain.model.RoutineSlot
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.domain.MultilineAddMode
import com.example.lifeos.domain.MultilineAddRules
import com.example.lifeos.domain.parseIgnoredCueKinds
import com.example.lifeos.domain.QuickAddParseSummary
import com.example.lifeos.domain.QuickAddTaskCalculator
import com.example.lifeos.domain.QuickAddTextParser
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.PlaceRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.TaskTemplateRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.StagedShareAttachment
import com.example.lifeos.domain.usecase.AddAttachmentParams
import com.example.lifeos.domain.usecase.AddAttachmentUseCase
import com.example.lifeos.domain.usecase.AddTaskParams
import com.example.lifeos.domain.usecase.AddTaskUseCase
import com.example.lifeos.domain.usecase.ApplyRoutineTemplateUseCase
import com.example.lifeos.domain.usecase.CopyTaskUseCase
import com.example.lifeos.domain.usecase.DeleteTaskUseCase
import com.example.lifeos.domain.usecase.PlanBlockMove
import com.example.lifeos.domain.usecase.PromoteNoteToTaskUseCase
import com.example.lifeos.domain.usecase.RescheduleTaskDateUseCase
import com.example.lifeos.domain.usecase.SeriesEditConflict
import com.example.lifeos.domain.usecase.TaskPrerequisiteCycle
import com.example.lifeos.domain.usecase.ToggleCompletionResult
import com.example.lifeos.domain.usecase.ToggleSubTaskUseCase
import com.example.lifeos.domain.usecase.ToggleTaskCompletionUseCase
import com.example.lifeos.domain.usecase.UpdateTaskUseCase
import com.example.lifeos.domain.WriteAttemptRules
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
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
 * Tek görev ekleme, güncelleme, silme ve geri alma yazmaları.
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
    private val promoteNoteToTaskUseCase: PromoteNoteToTaskUseCase,
    private val applyRoutineTemplateUseCase: ApplyRoutineTemplateUseCase,
    private val copyTaskUseCase: CopyTaskUseCase,
    private val rescheduleTaskDateUseCase: RescheduleTaskDateUseCase,
    private val addAttachmentUseCase: AddAttachmentUseCase,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val taskTemplateRepository: TaskTemplateRepository,
    private val schedule: TaskScheduleCommands,
    private val undoStore: TaskUndoStore,
) {
    /** Ekleme yarıda kaldıysa aynı formla yeniden denemede update (S3). */
    private var pendingFailedAddFingerprint: String? = null
    private var pendingFailedAddTaskId: Long? = null

    suspend fun promoteNote(noteId: Long, date: LocalDate): TaskWriteOutcome {
        return runCatchingCancellable {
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
        return runCatchingCancellable {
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
        } catch (cancelled: CancellationException) {
            throw cancelled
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
        schedule.syncCompletionResult(result)
        if (isCompleted && result.isCompleted && (before != null) && !before.isCompleted) {
            undoStore.holdCompleted(before)
            return TaskWriteOutcome(
                message = TaskUserMessage.TaskCompleted,
                reloadDates = result.successor != null,
                refreshStats = true,
                refreshWidget = true,
            )
        }
        if (!isCompleted) {
            undoStore.clearCompleted()
        }
        return TaskWriteOutcome(reloadDates = result.removedSuccessorId != null, refreshStats = true, refreshWidget = true)
    }

    suspend fun copyToDate(taskId: Long, targetDate: LocalDate): TaskWriteOutcome {
        val copied = copyTaskUseCase(taskId, targetDate) ?: return TaskWriteOutcome(
            message = TaskUserMessage.TaskCopyFailed,
        )
        schedule.resyncAfterReschedule(listOf(copied))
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
        schedule.resyncAfterReschedule(listOf(updated))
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
        schedule.resyncAfterReschedule(tasks)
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
        schedule.resyncAfterReschedule(listOf(task))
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
            schedule.resyncAfterReschedule(listOf(move.after))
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
        schedule.resyncAfterReschedule(listOf(updated))
        return TaskWriteOutcome(
            message = TaskUserMessage.TaskRescheduled(),
            reloadDates = true,
            refreshStats = true,
            refreshWidget = true,
            syncGeofences = true,
        )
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
        schedule.syncCompletionResult(completion)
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
        return runCatchingCancellable {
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
                    runCatchingCancellable {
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
                runCatchingCancellable {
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
        return runCatchingCancellable {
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
        undoStore.holdDeleted(listOf(task))
        val ids = deleteTaskUseCase.deleteOccurrence(task)
        schedule.cancelAll(ids)
        schedule.cancelGeofences(ids)
        return taskDeletedOutcome(count = 1)
    }

    /** Tekrarlayan occurrence: bu seferi atla (seriyi silmez). */
    suspend fun skipOccurrence(task: Task): TaskWriteOutcome {
        undoStore.holdDeleted(listOf(task.copy(isSkipped = false)))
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
        undoStore.clearCompleted()
        val seriesId = task.seriesId ?: task.id
        val snapshot = taskRepository.getTasksBySeriesId(seriesId).ifEmpty { listOf(task) }
        undoStore.holdDeleted(snapshot)
        val deletedIds = deleteTaskUseCase.deleteCompletely(task)
        schedule.cancelAll(deletedIds)
        schedule.cancelGeofences(deletedIds)
        return taskDeletedOutcome(count = snapshot.size.coerceAtLeast(1))
    }

    fun discardUndo() {
        undoStore.clear()
    }

    suspend fun undo(): TaskWriteOutcome {
        // Kayıt ancak yazma başarılı olunca silinir; hata sonrası yeniden denenebilir.
        val completion = undoStore.completedTask
        if (completion != null) {
            return runCatchingCancellable {
                val outcome = updateCompletion(
                    taskId = completion.id,
                    isCompleted = false,
                    forceBlocked = true,
                )
                undoStore.clear()
                outcome.copy(message = outcome.message ?: TaskUserMessage.TaskRestored)
            }.getOrElse { undoFailedOutcome() }
        }
        val snapshot = undoStore.deletedTasks
        if (snapshot.isEmpty()) return TaskWriteOutcome()
        runCatchingCancellable {
            taskRepository.withTaskTransaction {
                snapshot.forEach { task ->
                    taskRepository.restoreTask(task.copy(deletedAt = null))
                }
            }
        }.onFailure { return undoFailedOutcome() }
        undoStore.clear()
        val alarmsSynced = runCatchingCancellable {
            schedule.reschedule(
                snapshot.filter {
                    it.hasNotification && !it.isCompleted && !it.isArchived
                },
            )
        }.isSuccess
        return TaskWriteOutcome(
            message = if (alarmsSynced) {
                TaskUserMessage.TaskRestored
            } else {
                TaskUserMessage.TaskUpdatedAlarmSyncFailed
            },
            reloadDates = true,
            refreshStats = true,
            refreshWidget = true,
            syncGeofences = true,
        )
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

    private fun undoFailedOutcome(): TaskWriteOutcome = TaskWriteOutcome(
        message = TaskUserMessage.UndoFailed,
        reloadDates = true,
        refreshStats = true,
        refreshWidget = true,
        syncGeofences = true,
    )

    private fun clearPendingFailedAdd() {
        pendingFailedAddFingerprint = null
        pendingFailedAddTaskId = null
    }
}
