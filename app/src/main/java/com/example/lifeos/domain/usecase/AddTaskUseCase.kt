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
import com.example.lifeos.domain.model.AssetDateKind
import com.example.lifeos.domain.model.PersonCommitmentKind
import com.example.lifeos.domain.model.RepeatOptions
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class AddTaskParams(
    val title: String,
    val description: String,
    val date: LocalDate? = null,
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
    val placeKey: String? = null,
    val placeLabel: String? = null,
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
    val planTime: LocalTime? = null,
    val deadlineDate: LocalDate? = null,
    val allDayEventDays: Int? = null,
    val scheduleZoneId: String? = null,
    val repeatOptions: RepeatOptions = RepeatOptions(),
    val personCommitment: PersonCommitmentKind? = null,
    val assetDateKind: AssetDateKind? = null,
)

data class AddTaskResult(
    val primary: Task,
    val occurrences: List<Task>,
) {
    val tasksToSchedule: List<Task>
        get() = (listOf(primary) + occurrences)
            .filter { it.hasNotification && !it.isCompleted }
}

class AddTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val ensureRepeatingTasks: EnsureRepeatingTasksUseCase,
) {
    suspend operator fun invoke(params: AddTaskParams): AddTaskResult {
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
            fallbackDate = LocalDate.now(),
        )
        val repeating = UndatedInboxRules.canRepeat(
            date = resolvedDate,
            requestedRepeating = params.isRepeating && !isHabit && !isNote && !isContextReminder,
        )
        val repeatType = if (repeating) params.repeatType else RepeatType.NONE
        val repeatOptions = params.repeatOptions.forType(repeatType).copy(completionSuccessorId = null)
        val seriesStart = resolvedDate?.let {
            RepeatOccurrenceCalculator.firstOnOrAfter(it, repeatType, repeatOptions)
        }
        require(repeatOptions.endDate == null || seriesStart == null || !seriesStart.isAfter(repeatOptions.endDate))
        val draft = Task(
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
            manualOrder = taskRepository.nextManualOrder(resolvedDate),
            seriesId = null,
            kind = params.kind,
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
            personCommitment = params.personCommitment,
            assetDateKind = params.assetDateKind,
            assetId = LifeLinkRules.resolveAssetId(params.kind, params.assetId),
            sharedListId = LifeLinkRules.resolveSharedListId(params.kind, params.sharedListId),
            projectId = params.projectId,
            gtdStatus = params.gtdStatus,
            blockedByTaskId = params.blockedByTaskId,
            additionalPrerequisiteIds = params.additionalPrerequisiteIds,
            subtasks = if (isHabit || isNote || isContextReminder) {
                emptyList()
            } else {
                params.subtasks
                    .asSequence()
                    .map { it.copy(title = it.title.trim()) }
                    .filter { it.title.isNotEmpty() }
                    .toList()
            },
        )
        var inserted = taskRepository.withTaskTransaction {
            taskRepository.insertTask(taskRepository.validatePrerequisites(draft))
        }

        if (!repeating || repeatType == RepeatType.AFTER_COMPLETION) {
            return AddTaskResult(primary = inserted, occurrences = emptyList())
        }

        taskRepository.assignSeriesId(inserted.id, inserted.id)
        inserted = inserted.copy(seriesId = inserted.id)
        // Birincil kayıt oluştuktan sonra oluşum üretimi başarısız olsa da
        // ekleme başarılı sayılır; yeniden deneme çift kayıt üretmesin (S3).
        val until = resolvedDate?.plusMonths(3) ?: return AddTaskResult(
            primary = inserted,
            occurrences = emptyList(),
        )
        val upcoming = runCatching {
            ensureRepeatingTasks.materializeUpcoming(
                anchor = inserted,
                until = until,
            )
        }.getOrDefault(emptyList())
        return AddTaskResult(primary = inserted, occurrences = upcoming)
    }
}
