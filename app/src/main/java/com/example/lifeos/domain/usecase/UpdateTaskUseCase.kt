package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.ContextReminderPolicy
import com.example.lifeos.domain.model.HabitUnit

import com.example.lifeos.domain.LifeLinkRules
import com.example.lifeos.domain.ReminderOffsets
import com.example.lifeos.domain.RepeatOccurrenceCalculator
import com.example.lifeos.domain.TaskTagRules
import com.example.lifeos.domain.UndatedInboxRules
import com.example.lifeos.domain.model.ContextTags
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatOptions
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject

enum class SeriesEditScope { ONLY_THIS, THIS_AND_FOLLOWING, ENTIRE_SERIES }

class SeriesEditConflict : IllegalArgumentException()

data class UpdateTaskParams(
    val existing: Task,
    val title: String,
    val description: String,
    val date: LocalDate? = existing.date,
    val isRepeating: Boolean,
    val repeatInterval: Int,
    val repeatType: RepeatType,
    val notificationTime: LocalTime,
    val hasNotification: Boolean,
    val remindBeforeOffsets: List<Int>,
    val categoryId: Long,
    val isStarred: Boolean = false,
    val isPrivate: Boolean = false,
    val kind: LifeItemKind = LifeItemKind.TASK,
    val estimatedMinutes: Int? = null,
    val habitTargetPerDay: Int = 1,
    val habitUnit: String = "COUNT",
    val habitTargetPerWeek: Int = 0,
    val isMedication: Boolean = false,
    val doseLabel: String? = null,
    val doseWindowMinutes: Int? = null,
    val contextTrigger: ContextTriggerType = ContextTriggerType.NONE,
    val contextTag: String? = null,
    val tags: List<String> = emptyList(),
    val placeKey: String? = existing.placeKey,
    val placeLabel: String? = existing.placeLabel,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val geofenceRadiusMeters: Int = 150,
    val wifiSsid: String? = null,
    val bluetoothName: String? = null,
    val contextReminderPolicy: ContextReminderPolicy = ContextReminderPolicy(),
    val personId: Long? = null,
    val assetId: Long? = null,
    val sharedListId: Long? = null,
    val projectId: Long? = null,
    val gtdStatus: GtdStatus = GtdStatus.INBOX,
    val blockedByTaskId: Long? = null,
    val additionalPrerequisiteIds: List<Long> = emptyList(),
    val subtasks: List<SubTask> = emptyList(),
    val planTime: LocalTime? = existing.planTime,
    val deadlineDate: LocalDate? = existing.deadlineDate,
    val allDayEventDays: Int? = existing.allDayEventDays,
    val scheduleZoneId: String? = existing.scheduleZoneId,
    val repeatOptions: RepeatOptions = existing.repeatOptions,
    val seriesScope: SeriesEditScope? = null,
)

data class UpdateTaskResult(
    val task: Task,
    val newOccurrences: List<Task> = emptyList(),
    val updatedOccurrences: List<Task> = emptyList(),
    val changedIds: Set<Long> = setOf(task.id),
) {
    val tasksToSchedule: List<Task>
        get() = (listOf(task) + newOccurrences + updatedOccurrences)
            .distinctBy(Task::id)
            .filter { it.hasNotification && !it.isCompleted && !it.isArchived && !it.isSkipped && !it.isInTrash }
}

class UpdateTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val ensureRepeatingTasks: EnsureRepeatingTasksUseCase,
) {
    suspend operator fun invoke(params: UpdateTaskParams): UpdateTaskResult =
        taskRepository.withTaskTransaction {
            val scope = params.seriesScope
            if (scope != null) {
                editSeries(params, scope)
            } else {
                val current = taskRepository.getTaskById(params.existing.id) ?: params.existing
                val edited = taskRepository.validatePrerequisites(editedTask(params.copy(existing = current)))
                val updated = if (edited.isRepeating && edited.repeatType != RepeatType.AFTER_COMPLETION &&
                    edited.seriesId == null && edited.repeatOptions.completionSuccessorId == null
                ) {
                    edited.copy(seriesId = edited.id)
                } else {
                    edited
                }
                taskRepository.updateTask(updated)
                val newOccurrences = if (updated.isRepeating && updated.seriesId == updated.id) {
                    updated.date?.let { ensureRepeatingTasks.materializeUpcoming(updated, it.plusMonths(3)) }
                        .orEmpty()
                } else {
                    emptyList()
                }
                UpdateTaskResult(task = updated, newOccurrences = newOccurrences)
            }
        }

    private fun editedTask(params: UpdateTaskParams): Task {
        val isHabit = params.kind == LifeItemKind.HABIT
        val isNote = params.kind == LifeItemKind.NOTE
        val isReminder = params.kind == LifeItemKind.REMINDER
        val contextTrigger = if (isReminder) {
            params.contextTrigger
        } else {
            ContextTriggerType.NONE
        }
        val isLocationReminder = isReminder &&
            ((contextTrigger == ContextTriggerType.ARRIVE) || (contextTrigger == ContextTriggerType.EXIT))
        val isWifiReminder = isReminder && (contextTrigger == ContextTriggerType.WIFI)
        val isBluetoothReminder = isReminder && (contextTrigger == ContextTriggerType.BLUETOOTH)
        val supportsSavedPlace = isLocationReminder ||
            params.kind == LifeItemKind.TASK || params.kind == LifeItemKind.EVENT
        val isContextReminder = isLocationReminder || isWifiReminder || isBluetoothReminder
        val allDayEventDays = params.allDayEventDays?.takeIf { params.kind == LifeItemKind.EVENT && it > 0 }
        val resolvedDate = UndatedInboxRules.resolvePersistedDate(
            kind = params.kind,
            requestedDate = params.date,
            hasContextTrigger = isContextReminder,
            fallbackDate = params.existing.date ?: LocalDate.now(),
        )
        val repeating = UndatedInboxRules.canRepeat(
            date = resolvedDate,
            requestedRepeating = params.isRepeating && !isHabit && !isNote && !isContextReminder,
        )
        val repeatType = if (repeating) params.repeatType else RepeatType.NONE
        val repeatOptions = params.repeatOptions.forType(repeatType)
            .copy(completionSuccessorId = params.existing.repeatOptions.completionSuccessorId)
        val seriesStart = resolvedDate?.let {
            if (params.existing.seriesId == null) {
                RepeatOccurrenceCalculator.firstOnOrAfter(it, repeatType, repeatOptions)
            } else {
                it
            }
        }
        require(repeatOptions.endDate == null || seriesStart == null || !seriesStart.isAfter(repeatOptions.endDate))
        val sharedListId = LifeLinkRules.resolveSharedListId(params.kind, params.sharedListId)
        val keepAssignment = sharedListId != null && sharedListId == params.existing.sharedListId && !params.isPrivate
        return params.existing.copy(
            title = params.title,
            description = params.description,
            date = seriesStart,
            isRepeating = repeating,
            repeatInterval = if (repeating) params.repeatInterval else 0,
            repeatType = repeatType,
            repeatOptions = repeatOptions,
            notificationTime = params.notificationTime,
            planTime = params.planTime.takeIf {
                resolvedDate != null && !isHabit && !isNote && !isContextReminder && allDayEventDays == null
            },
            allDayEventDays = allDayEventDays,
            scheduleZoneId = params.scheduleZoneId.takeIf {
                params.kind in setOf(LifeItemKind.TASK, LifeItemKind.EVENT) &&
                    resolvedDate != null && allDayEventDays == null
            },
            deadlineDate = params.deadlineDate.takeIf { params.kind == LifeItemKind.TASK },
            hasNotification = UndatedInboxRules.shouldEnableNotification(
                kind = params.kind,
                date = resolvedDate,
                requestedHasNotification = params.hasNotification,
                isContextReminder = isContextReminder,
            ),
            remindBeforeOffsets = ReminderOffsets.normalize(params.remindBeforeOffsets),
            categoryId = params.categoryId,
            isStarred = params.isStarred,
            isPrivate = params.isPrivate,
            kind = params.kind,
            notebookId = params.existing.notebookId.takeIf { isNote },
            isNotePinned = isNote && params.existing.isNotePinned,
            estimatedMinutes = params.estimatedMinutes.takeIf { !isNote && allDayEventDays == null },
            habitTargetPerDay = params.habitTargetPerDay.coerceAtLeast(1),
            habitUnit = HabitUnit.from(params.habitUnit).name,
            habitTargetPerWeek = if (isHabit) {
                params.habitTargetPerWeek.coerceIn(0, 7)
            } else {
                0
            },
            isMedication = isHabit && params.isMedication,
            doseLabel = if (isHabit && params.isMedication) {
                params.doseLabel?.trim()?.takeIf { it.isNotEmpty() }
            } else {
                null
            },
            doseWindowMinutes = if (isHabit && params.isMedication) {
                params.doseWindowMinutes?.coerceIn(5, 24 * 60)
            } else {
                null
            },
            contextTrigger = contextTrigger,
            contextTag = ContextTags.normalize(params.contextTag),
            tags = TaskTagRules.normalizeList(params.tags),
            placeKey = params.placeKey.takeIf { supportsSavedPlace },
            placeLabel = params.placeLabel.takeIf { supportsSavedPlace },
            latitude = if (isLocationReminder) params.latitude else null,
            longitude = if (isLocationReminder) params.longitude else null,
            geofenceRadiusMeters = if (isLocationReminder) {
                params.geofenceRadiusMeters.coerceIn(50, 2000)
            } else {
                150
            },
            wifiSsid = if (isWifiReminder) {
                params.wifiSsid?.trim()?.trim('"')?.takeIf { it.isNotEmpty() }
            } else {
                null
            },
            contextReminderPolicy = when {
                isLocationReminder -> params.contextReminderPolicy
                isContextReminder -> params.contextReminderPolicy.copy(locationFallbackAt = null)
                else -> ContextReminderPolicy()
            },
            bluetoothName = if (isBluetoothReminder) {
                params.bluetoothName?.trim()?.takeIf { it.isNotEmpty() }
            } else {
                null
            },
            personId = LifeLinkRules.resolvePersonId(params.kind, params.personId),
            assetId = LifeLinkRules.resolveAssetId(params.kind, params.assetId),
            sharedListId = sharedListId,
            shoppingItem = params.existing.shoppingItem.takeIf { keepAssignment },
            sharedAssignment = params.existing.sharedAssignment.takeIf { keepAssignment },
            sharedRowReceivedAt = params.existing.sharedRowReceivedAt.takeIf { keepAssignment },
            sharedCompletion = params.existing.sharedCompletion.takeIf { keepAssignment },
            projectId = params.projectId,
            gtdStatus = params.gtdStatus,
            blockedByTaskId = params.blockedByTaskId,
            additionalPrerequisiteIds = params.additionalPrerequisiteIds,
            subtasks = if (isHabit || isNote || isContextReminder) {
                emptyList()
            } else {
                params.subtasks
                    .map { it.copy(title = it.title.trim()) }
                    .filter { it.title.isNotEmpty() }
            },
        )
    }

    private suspend fun editSeries(params: UpdateTaskParams, scope: SeriesEditScope): UpdateTaskResult {
        val selected = taskRepository.getTaskById(params.existing.id) ?: throw SeriesEditConflict()
        val selectedDate = selected.date ?: throw SeriesEditConflict()
        if (selected.repeatType == RepeatType.AFTER_COMPLETION ||
            params.repeatType == RepeatType.AFTER_COMPLETION
        ) throw SeriesEditConflict()
        if (!selected.isEditableOccurrence() || selected.seriesId != params.existing.seriesId ||
            selectedDate != params.existing.date
        ) throw SeriesEditConflict()

        val original = selected.seriesId?.let { taskRepository.getTaskById(it) } ?: selected
        val members = selected.seriesId?.let { taskRepository.getTasksBySeriesId(it) }.orEmpty()
            .ifEmpty { listOf(selected) }
        val origin = original.repeatOptions.scheduleOrigin ?: original.date ?: throw SeriesEditConflict()
        val originalFrom = original.repeatOptions.scheduleFrom ?: origin
        val selectedParams = params.copy(existing = selected)
        if (scope == SeriesEditScope.ONLY_THIS) {
            val edited = taskRepository.validatePrerequisites(editedTask(selectedParams.copy(isRepeating = false)))
            val moved = edited.date != selectedDate
            if (moved && edited.date != null &&
                (!original.repeatOptions.insideSegment(edited.date) ||
                    members.any { it.date == edited.date } ||
                    RepeatOccurrenceCalculator.occursOn(original, edited.date))
            ) throw SeriesEditConflict()

            val template = if (selected.id == original.id) {
                createTemplate(original, origin, originalFrom).also { anchor ->
                    members.filter { it.id != selected.id }.forEach {
                        taskRepository.assignSeriesId(it.id, anchor.id)
                    }
                }
            } else {
                original
            }
            val updated = edited.copy(
                seriesId = template.id,
                isRepeating = original.isRepeating && edited.date != null,
                repeatType = original.repeatType,
                repeatInterval = original.repeatInterval,
                repeatOptions = original.repeatOptions.withoutTemplateSchedule(),
            )
            taskRepository.updateTask(updated)
            if (moved) {
                taskRepository.insertTask(selected.copy(
                    id = 0, seriesId = template.id, isSkipped = true, hasNotification = false,
                ))
            }
            return UpdateTaskResult(updated)
        }

        val future = scope == SeriesEditScope.THIS_AND_FOLLOWING
        val affected = members.filter {
            it.isEditableOccurrence() && (!future || it.date!! >= selectedDate)
        }.sortedBy { it.date }
        val first = affected.first().date!!
        val edited = taskRepository.validatePrerequisites(editedTask(selectedParams))
        val rule = edited.repeatOptions.withoutTemplateSchedule()
        val oldRule = original.repeatOptions.withoutTemplateSchedule()
        val sameSchedule = edited.date == selectedDate && edited.repeatType == original.repeatType &&
            edited.repeatInterval == original.repeatInterval && rule == oldRule
        val shiftedFirst = edited.date?.let { first.plusDays(ChronoUnit.DAYS.between(selectedDate, it)) }
        val start = if (sameSchedule) first else shiftedFirst?.let {
            RepeatOccurrenceCalculator.firstOnOrAfter(it, edited.repeatType, rule)
        }
        if (start != null && !original.repeatOptions.insideSegment(start)) throw SeriesEditConflict()
        val splitAt = minOf(selectedDate, start ?: selectedDate)
        if (future && splitAt < selectedDate) {
            val oldDates = if (original.date == null) {
                RepeatOccurrenceCalculator.datesFromTemplate(original)
            } else {
                RepeatOccurrenceCalculator.seriesDates(origin, original.repeatType, original.repeatInterval, oldRule)
            }
            if (members.any { it.date != null && it.date >= splitAt && it.date < selectedDate } ||
                oldDates.firstOrNull { it >= splitAt }?.let { it < selectedDate } == true
            ) throw SeriesEditConflict()
        }

        val affectedIds = affected.mapTo(linkedSetOf(), Task::id)
        val protected = members.filter { it.date != null && it.id !in affectedIds }
        val reserved = protected.mapNotNullTo(mutableSetOf(), Task::date)
        if (edited.date != selectedDate && edited.date in reserved) throw SeriesEditConflict()
        val horizon = maxOf(affected.last().date!!, (start ?: first).plusMonths(3))
        val newOrigin = if (sameSchedule) origin else start
        val proposed = if (edited.isRepeating && newOrigin != null && start != null) {
            edited.copy(
                date = null,
                repeatOptions = rule.copy(
                    scheduleOrigin = newOrigin,
                    scheduleFrom = start,
                    scheduleUntil = original.repeatOptions.scheduleUntil,
                    segmentStart = if (future) splitAt else original.repeatOptions.segmentStart,
                ),
            )
        } else {
            null
        }
        val selectedTarget = when {
            proposed == null -> edited.date
            sameSchedule -> selectedDate
            else -> RepeatOccurrenceCalculator.datesFromTemplate(proposed).firstOrNull {
                it >= (edited.date ?: first) && it !in reserved
            } ?: throw SeriesEditConflict()
        }

        if (future && original.id !in affectedIds) {
            val lastOldDate = splitAt.minusDays(1)
            val capped = original.copy(repeatOptions = original.repeatOptions.copy(
                scheduleUntil = minOf(original.repeatOptions.scheduleUntil ?: lastOldDate, lastOldDate),
            ))
            if (original.date == null) {
                taskRepository.updateTask(capped)
            } else {
                val earlierTemplate = createTemplate(capped, origin, originalFrom)
                members.filter { it.date != null && it.date < selectedDate }.forEach {
                    taskRepository.assignSeriesId(it.id, earlierTemplate.id)
                }
            }
        }
        val template = proposed?.let {
            if (!future && original.date == null) {
                it.copy(id = original.id, seriesId = original.id, isSkipped = true).also { row ->
                    taskRepository.updateTask(taskRepository.validatePrerequisites(row))
                }
            } else {
                createTemplate(it, newOrigin!!, start!!)
            }
        }
        if (!future && template == null && original.id !in affectedIds) {
            taskRepository.updateTask(original.copy(isRepeating = false))
        }

        val seriesId = template?.id
        if (seriesId != null) {
            protected.filter { !future || it.date!! >= selectedDate }.forEach {
                if (it.seriesId != seriesId) taskRepository.assignSeriesId(it.id, seriesId)
            }
        }
        // Release old date keys before moving rows to their new slots.
        affected.forEach { taskRepository.updateTask(it.copy(seriesId = null)) }
        val updated = edited.copy(date = selectedTarget, seriesId = seriesId, repeatOptions = rule)
        taskRepository.updateTask(updated)
        val updatedOccurrences = mutableListOf<Task>()
        for (row in affected) {
            if (row.id == selected.id) continue
            if (proposed != null && row.date != selectedTarget &&
                (sameSchedule || RepeatOccurrenceCalculator.occursOn(proposed, row.date!!))
            ) {
                val otherParams = selectedParams.copy(
                    existing = row,
                    date = row.date,
                    deadlineDate = row.deadlineDate,
                    repeatOptions = rule,
                    subtasks = edited.subtasks.map { subtask ->
                        row.subtasks.find { it.title == subtask.title }
                            ?: subtask.copy(id = UUID.randomUUID().toString(), isCompleted = false)
                    },
                )
                val occurrence = taskRepository.validatePrerequisites(editedTask(otherParams).copy(seriesId = seriesId))
                taskRepository.updateTask(occurrence)
                updatedOccurrences += occurrence
            } else {
                taskRepository.deleteTask(row)
            }
        }
        val created = template?.let { ensureRepeatingTasks.materializeUpcoming(it, horizon) }.orEmpty()
        return UpdateTaskResult(updated, created, updatedOccurrences, affectedIds)
    }

    private suspend fun createTemplate(task: Task, origin: LocalDate, from: LocalDate): Task {
        val inserted = taskRepository.insertTask(task.copy(
            id = 0, date = null, seriesId = null, isSkipped = true, isCompleted = false,
            icsEventKey = null,
            decisionNote = null,
            decisionSourceId = null,
            workPartSourceId = null,
            mutedPlanningSuggestion = null,
            repeatOptions = task.repeatOptions.copy(scheduleOrigin = origin, scheduleFrom = from),
        ))
        taskRepository.assignSeriesId(inserted.id, inserted.id)
        return inserted.copy(seriesId = inserted.id)
    }

    private fun RepeatOptions.insideSegment(date: LocalDate): Boolean =
        (segmentStart == null || date >= segmentStart) && (scheduleUntil == null || date <= scheduleUntil)

    private fun Task.isEditableOccurrence(): Boolean =
        date != null && !isCompleted && !isSkipped && !isArchived && !isInTrash
}
