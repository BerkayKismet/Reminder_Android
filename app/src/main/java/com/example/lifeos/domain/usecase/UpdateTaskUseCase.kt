package com.example.lifeos.domain.usecase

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
import javax.inject.Inject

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
    val habitTargetPerWeek: Int = 0,
    val isMedication: Boolean = false,
    val doseLabel: String? = null,
    val doseWindowMinutes: Int? = null,
    val contextTrigger: ContextTriggerType = ContextTriggerType.NONE,
    val contextTag: String? = null,
    val tags: List<String> = emptyList(),
    val placeKey: String? = null,
    val placeLabel: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val geofenceRadiusMeters: Int = 150,
    val wifiSsid: String? = null,
    val bluetoothName: String? = null,
    val personId: Long? = null,
    val assetId: Long? = null,
    val sharedListId: Long? = null,
    val projectId: Long? = null,
    val gtdStatus: GtdStatus = GtdStatus.INBOX,
    val blockedByTaskId: Long? = null,
    val subtasks: List<SubTask> = emptyList(),
    val planTime: LocalTime? = existing.planTime,
    val deadlineDate: LocalDate? = existing.deadlineDate,
    val allDayEventDays: Int? = existing.allDayEventDays,
    val repeatOptions: RepeatOptions = existing.repeatOptions,
)

data class UpdateTaskResult(
    val task: Task,
    val newOccurrences: List<Task> = emptyList(),
) {
    val tasksToSchedule: List<Task>
        get() = (listOf(task) + newOccurrences)
            .filter { it.hasNotification && !it.isCompleted }
}

class UpdateTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val ensureRepeatingTasks: EnsureRepeatingTasksUseCase,
) {
    suspend operator fun invoke(params: UpdateTaskParams): UpdateTaskResult {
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
        val seriesStart = resolvedDate?.let {
            if (params.existing.seriesId == null) {
                RepeatOccurrenceCalculator.firstOnOrAfter(it, repeatType, repeatOptions)
            } else {
                it
            }
        }
        require(repeatOptions.endDate == null || seriesStart == null || !seriesStart.isAfter(repeatOptions.endDate))
        var updated = params.existing.copy(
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
            estimatedMinutes = params.estimatedMinutes.takeIf { !isNote && allDayEventDays == null },
            habitTargetPerDay = params.habitTargetPerDay.coerceAtLeast(1),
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
            placeKey = if (isLocationReminder) params.placeKey else null,
            placeLabel = if (isLocationReminder) params.placeLabel else null,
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
            bluetoothName = if (isBluetoothReminder) {
                params.bluetoothName?.trim()?.takeIf { it.isNotEmpty() }
            } else {
                null
            },
            personId = LifeLinkRules.resolvePersonId(params.kind, params.personId),
            assetId = LifeLinkRules.resolveAssetId(params.kind, params.assetId),
            sharedListId = LifeLinkRules.resolveSharedListId(params.kind, params.sharedListId),
            projectId = params.projectId,
            gtdStatus = params.gtdStatus,
            blockedByTaskId = params.blockedByTaskId?.takeIf { it > 0 && it != params.existing.id },
            subtasks = if (isHabit || isNote || isContextReminder) {
                emptyList()
            } else {
                params.subtasks
                    .map { it.copy(title = it.title.trim()) }
                    .filter { it.title.isNotEmpty() }
            },
        )

        val becameSeriesAnchor = repeating && (updated.seriesId == null)
        if (becameSeriesAnchor) {
            taskRepository.assignSeriesId(updated.id, updated.id)
            updated = updated.copy(seriesId = updated.id)
        }

        taskRepository.updateTask(updated)

        val isSeriesAnchor = repeating && (updated.seriesId == updated.id)
        val until = updated.date?.plusMonths(3)
        val newOccurrences = if (isSeriesAnchor && until != null) {
            ensureRepeatingTasks.materializeUpcoming(
                anchor = updated,
                until = until,
            )
        } else {
            emptyList()
        }

        return UpdateTaskResult(task = updated, newOccurrences = newOccurrences)
    }
}
