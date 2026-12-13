package com.example.lifeos.ui

import com.example.lifeos.domain.BuiltInRoutines
import com.example.lifeos.domain.QuickAddParseSummary
import com.example.lifeos.domain.QuickAddTaskCalculator
import com.example.lifeos.domain.QuickAddTextParser
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatType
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
import com.example.lifeos.domain.usecase.DeleteTaskUseCase
import com.example.lifeos.domain.usecase.PromoteNoteToTaskUseCase
import com.example.lifeos.domain.usecase.RescheduleTaskDateUseCase
import com.example.lifeos.domain.usecase.ToggleHabitCompletionUseCase
import com.example.lifeos.domain.usecase.ToggleSubTaskUseCase
import com.example.lifeos.domain.usecase.ToggleTaskCompletionUseCase
import com.example.lifeos.domain.usecase.UpdateTaskUseCase
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID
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
    val blockedCompletion: Pair<Task, Task>? = null,
    val exitSelection: Boolean = false,
    val forceManualSort: Boolean = false,
    val refreshEditorAttachments: Boolean = false,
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

    suspend fun toggleHabit(habitId: Long, date: LocalDate): TaskWriteOutcome {
        val (habit, isDoneForDate) = toggleHabitCompletionUseCase(habitId, date)
        if ((habit != null) && habit.hasNotification && (date == LocalDate.now())) {
            if (isDoneForDate) {
                schedule.cancel(habit.id)
            } else if (!habit.isArchived) {
                schedule.schedule(habit)
            }
        }
        return TaskWriteOutcome(refreshStats = true, refreshWidget = true)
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

    suspend fun applyStarterSetup(
        date: LocalDate,
        fallbackCategoryId: Long?,
    ): TaskWriteOutcome {
        return runCatching {
            val categories = categoryRepository.getAllCategoriesSync()
            val categoryId = fallbackCategoryId
                ?.takeIf { id -> categories.any { it.id == id } }
                ?: categories.firstOrNull()?.id
                ?: return TaskWriteOutcome(message = TaskUserMessage.StarterApplyFailed)
            val prefs = userPreferencesRepository.preferencesFlow.first()
            addTaskUseCase(
                AddTaskParams(
                    title = "Su iç",
                    description = "",
                    date = date,
                    isRepeating = false,
                    repeatInterval = 0,
                    repeatType = RepeatType.NONE,
                    notificationTime = prefs.defaultNotificationTime,
                    hasNotification = false,
                    remindBeforeOffsets = listOf(0),
                    categoryId = categoryId,
                    kind = LifeItemKind.HABIT,
                    habitTargetPerDay = 1,
                ),
            )
            val task = addTaskUseCase(
                AddTaskParams(
                    title = "Bugün yapılacak bir şey seç",
                    description = "",
                    date = date,
                    isRepeating = false,
                    repeatInterval = 0,
                    repeatType = RepeatType.NONE,
                    notificationTime = prefs.defaultNotificationTime,
                    hasNotification = true,
                    remindBeforeOffsets = listOf(prefs.defaultRemindBeforeMinutes),
                    categoryId = categoryId,
                    kind = LifeItemKind.TASK,
                ),
            ).primary
            if (task.hasNotification && !task.isCompleted) {
                schedule.scheduleAll(listOf(task))
            }
            TaskWriteOutcome(
                message = TaskUserMessage.StarterApplied,
                reloadDates = true,
                refreshStats = true,
                refreshWidget = true,
            )
        }.getOrElse {
            TaskWriteOutcome(message = TaskUserMessage.StarterApplyFailed)
        }
    }

    suspend fun add(form: AddTaskForm, date: LocalDate): TaskWriteOutcome {
        return runCatching {
            val result = addTaskUseCase(form.toAddTaskParams(date))
            val message = if (form.hasNotification) {
                schedule.messageFor(schedule.scheduleAll(result.tasksToSchedule))
            } else {
                TaskUserMessage.TaskAdded
            }
            TaskWriteOutcome(
                message = message,
                closeEditor = true,
                reloadDates = true,
                refreshStats = true,
                refreshWidget = true,
                syncGeofences = true,
            )
        }.getOrElse {
            TaskWriteOutcome(message = TaskUserMessage.TaskAddFailed)
        }
    }

    suspend fun update(form: AddTaskForm, existing: Task): TaskWriteOutcome {
        return runCatching {
            schedule.cancel(existing.id)
            schedule.cancelGeofence(existing.id)
            val result = updateTaskUseCase(form.toUpdateTaskParams(existing))
            val message = if (result.tasksToSchedule.isNotEmpty()) {
                schedule.messageFor(
                    results = schedule.scheduleAll(result.tasksToSchedule),
                    success = TaskUserMessage.TaskUpdated,
                )
            } else {
                TaskUserMessage.TaskUpdated
            }
            TaskWriteOutcome(
                message = message,
                closeEditor = true,
                reloadDates = result.newOccurrences.isNotEmpty(),
                refreshStats = true,
                refreshWidget = true,
                syncGeofences = true,
            )
        }.getOrElse {
            TaskWriteOutcome(message = TaskUserMessage.TaskUpdateFailed)
        }
    }

    suspend fun updateCompletion(
        taskId: Long,
        isCompleted: Boolean,
        forceBlocked: Boolean,
    ): TaskWriteOutcome {
        val before = if (isCompleted) taskRepository.getTaskById(taskId) else null
        val result = toggleTaskCompletionUseCase(
            taskId = taskId,
            isCompleted = isCompleted,
            forceBlocked = forceBlocked,
        )
        if (result.isBlocked && (result.task != null) && (result.blockingTask != null)) {
            return TaskWriteOutcome(blockedCompletion = result.task to result.blockingTask)
        }
        schedule.syncAfterCompletion(result.task, result.isCompleted)
        if (isCompleted && result.isCompleted && (before != null) && !before.isCompleted) {
            pendingUndoTasks = emptyList()
            pendingCompletionUndo = before
            return TaskWriteOutcome(
                message = TaskUserMessage.TaskCompleted,
                refreshStats = true,
                refreshWidget = true,
            )
        }
        if (!isCompleted) {
            pendingCompletionUndo = null
        }
        return TaskWriteOutcome(refreshStats = true, refreshWidget = true)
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
        val updated = mutableListOf<Task>()
        ids.forEach { id ->
            rescheduleTaskDateUseCase.toThisEvening(id)?.let(updated::add)
        }
        if (updated.isEmpty()) return TaskWriteOutcome()
        syncAlarmsAfterReschedule(updated)
        return TaskWriteOutcome(
            message = TaskUserMessage.TaskRescheduled(updated.size),
            exitSelection = true,
            reloadDates = true,
            refreshStats = true,
            refreshWidget = true,
            syncGeofences = true,
        )
    }

    suspend fun rescheduleMany(ids: Collection<Long>, targetDate: LocalDate): TaskWriteOutcome {
        val updated = rescheduleTaskDateUseCase.rescheduleMany(ids, targetDate)
        if (updated.isEmpty()) return TaskWriteOutcome()
        syncAlarmsAfterReschedule(updated)
        return TaskWriteOutcome(
            message = TaskUserMessage.TaskRescheduled(updated.size),
            exitSelection = true,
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
        if (result.isBlocked && (result.blockingTask != null)) {
            return TaskWriteOutcome(blockedCompletion = task to result.blockingTask)
        }
        schedule.syncAfterCompletion(task, task.isCompleted)
        return TaskWriteOutcome(refreshStats = true, refreshWidget = true)
    }

    suspend fun quickAdd(
        title: String,
        date: LocalDate,
        notificationTime: LocalTime?,
        selectedDate: LocalDate,
    ): TaskWriteOutcome {
        if (title.isBlank()) return TaskWriteOutcome()
        val now = LocalDateTime.now()
        val parseSummary = QuickAddParseSummary.fromParsed(
            QuickAddTextParser.parse(title.trim(), today = now.toLocalDate()),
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
                selectDate = params.date.takeIf { dateChanged },
            )
        }.getOrElse {
            TaskWriteOutcome(message = TaskUserMessage.TaskAddFailed)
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
            return updateCompletion(
                taskId = completion.id,
                isCompleted = false,
                forceBlocked = true,
            ).copy(message = TaskUserMessage.TaskRestored)
        }
        val snapshot = pendingUndoTasks
        if (snapshot.isEmpty()) return TaskWriteOutcome()
        pendingUndoTasks = emptyList()
        snapshot.forEach { task ->
            taskRepository.restoreTask(task)
        }
        schedule.reschedule(
            snapshot.filter { it.hasNotification && !it.isCompleted && !it.isArchived },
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
        var blocked: Pair<Task, Task>? = null
        ids.forEach { taskId ->
            val result = toggleTaskCompletionUseCase(taskId, isCompleted = true)
            if (result.isBlocked && (result.task != null) && (result.blockingTask != null)) {
                if (blocked == null) {
                    blocked = result.task to result.blockingTask
                }
                return@forEach
            }
            schedule.syncAfterCompletion(result.task, result.isCompleted)
        }
        return TaskWriteOutcome(
            exitSelection = true,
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
                    TaskWriteOutcome(
                        message = TaskUserMessage.AttachmentAdded,
                        refreshEditorAttachments = true,
                    )
                } else {
                    TaskWriteOutcome(message = TaskUserMessage.AttachmentAddFailed)
                }
            },
        ) { TaskWriteOutcome(message = TaskUserMessage.AttachmentAddFailed) }
    }

    suspend fun deleteAttachment(attachmentId: Long): TaskWriteOutcome {
        val attachment = attachmentRepository.getAttachmentById(attachmentId)
            ?: return TaskWriteOutcome()
        attachmentRepository.deleteAttachment(attachment)
        return TaskWriteOutcome(refreshEditorAttachments = true)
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

    private fun deleted(count: Int): TaskWriteOutcome = TaskWriteOutcome(
        message = TaskUserMessage.TaskDeleted(count),
        reloadDates = true,
        refreshStats = true,
        refreshWidget = true,
    )
}
