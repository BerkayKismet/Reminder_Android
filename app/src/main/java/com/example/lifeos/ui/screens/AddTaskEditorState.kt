package com.example.lifeos.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.lifeos.domain.LifeLinkRules
import com.example.lifeos.domain.MedicationDoseCalculator
import com.example.lifeos.domain.ReminderOffsets
import com.example.lifeos.domain.TaskTagRules
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.ContextReminderPolicy
import com.example.lifeos.domain.model.ContextTags
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.RepeatOccurrenceCalculator
import com.example.lifeos.domain.model.RepeatOptions
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskEditorDraft
import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.ui.AddTaskForm
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

internal class AddTaskEditorState {
    var itemKind by mutableStateOf(LifeItemKind.TASK)
    var taskDate by mutableStateOf<LocalDate?>(null)
    var habitTargetPerDay by mutableIntStateOf(1)
    var habitUnit by mutableStateOf("COUNT")
    var habitTargetPerWeek by mutableIntStateOf(0)
    var isMedication by mutableStateOf(value = false)
    var doseLabel by mutableStateOf("")
    var doseWindowMinutesText by mutableStateOf(
        MedicationDoseCalculator.DEFAULT_WINDOW_MINUTES.toString(),
    )
    var contextTrigger by mutableStateOf(ContextTriggerType.ARRIVE)
    var placeKey by mutableStateOf<String?>(null)
    val locationPlaceKey: String
        get() = placeKey ?: SavedPlaceKeys.HOME
    var contextTag by mutableStateOf<String?>(null)
    var tags by mutableStateOf<List<String>>(emptyList())
    var tagDraft by mutableStateOf("")
    var wifiSsid by mutableStateOf("")
    var contextReminderPolicy by mutableStateOf(ContextReminderPolicy())
    var bluetoothName by mutableStateOf("")
    var taskItem by mutableStateOf("")
    var description by mutableStateOf("")
    var isRepeating by mutableStateOf(value = false)
    var repeatType by mutableStateOf(RepeatType.DAILY)
    var customInterval by mutableStateOf("1")
    var repeatOptions by mutableStateOf(RepeatOptions())
    var repeatCountText by mutableStateOf("")
    var hasExistingSeries = false

    fun applyRepeatOptions(options: RepeatOptions) {
        repeatOptions = options
        repeatCountText = options.totalOccurrences?.toString().orEmpty()
    }

    fun repeatInterval(): Int = if (repeatType == RepeatType.CUSTOM || repeatType == RepeatType.AFTER_COMPLETION) {
        customInterval.toIntOrNull()?.coerceAtLeast(1) ?: 1
    } else {
        1
    }

    fun seriesStart(): LocalDate? = taskDate?.let {
        if (hasExistingSeries) it
        else RepeatOccurrenceCalculator.firstOnOrAfter(it, repeatType, repeatOptions)
    }

    fun completionIntervalInvalid(): Boolean =
        repeatType == RepeatType.AFTER_COMPLETION && (customInterval.toIntOrNull() ?: 0) < 1

    fun repeatCountInvalid(): Boolean =
        repeatCountText.isNotEmpty() && (repeatCountText.toIntOrNull() ?: 0) < 1

    fun repeatEndInvalid(): Boolean {
        val end = repeatOptions.endDate ?: return false
        return seriesStart()?.isAfter(end) == true
    }

    fun currentRepeatOptions(): RepeatOptions = repeatOptions.copy(
        totalOccurrences = repeatCountText.toIntOrNull()?.takeIf { it > 0 },
    ).forType(repeatType)
    var hasNotification by mutableStateOf(value = true)
    var notificationTime by mutableStateOf<LocalTime>(LocalTime.of(9, 0))
    var planTime by mutableStateOf<LocalTime?>(null)
    var allDayEventDays by mutableStateOf<Int?>(null)
    var scheduleZoneId by mutableStateOf<String?>(null)

    fun showsScheduleZone(): Boolean = taskDate != null &&
        (itemKind == LifeItemKind.TASK || (itemKind == LifeItemKind.EVENT && allDayEventDays == null))
    var deadlineDate by mutableStateOf<LocalDate?>(null)
    var remindBeforeOffsets by mutableStateOf(setOf(0))
    var selectedCategoryId by mutableStateOf<Long?>(null)
    var selectedPersonId by mutableStateOf<Long?>(null)
    var selectedAssetId by mutableStateOf<Long?>(null)
    var selectedSharedListId by mutableStateOf<Long?>(null)
    var selectedProjectId by mutableStateOf<Long?>(null)
    var gtdStatus by mutableStateOf(GtdStatus.INBOX)
    var blockedByTaskId by mutableStateOf<Long?>(null)
    var additionalPrerequisiteIds by mutableStateOf(emptyList<Long>())
    var estimatedMinutesText by mutableStateOf("")
    var isStarred by mutableStateOf(value = false)
    var isPrivate by mutableStateOf(value = false)
    var subtasks by mutableStateOf<List<SubTask>>(emptyList())
    var newSubtaskTitle by mutableStateOf("")

    /** "Diğer seçenekler" bölümündeki alanlardan biri dolu mu. */
    fun hasDetails(): Boolean = (placeKey != null && (itemKind == LifeItemKind.TASK || itemKind == LifeItemKind.EVENT)) ||
        deadlineDate != null || scheduleZoneId != null || tags.isNotEmpty() || tagDraft.isNotBlank() ||
        (itemKind != LifeItemKind.EVENT && estimatedMinutesText.isNotBlank()) ||
        subtasks.isNotEmpty() || newSubtaskTitle.isNotBlank() ||
        selectedPersonId != null || selectedAssetId != null || selectedSharedListId != null ||
        selectedProjectId != null || blockedByTaskId != null || additionalPrerequisiteIds.isNotEmpty() ||
        isPrivate

    fun applyTemplate(
        template: TaskTemplate,
        categories: List<Category>,
        defaultCategoryId: Long?,
    ) {
        itemKind = LifeItemKind.TASK
        taskItem = template.title
        scheduleZoneId = null
        description = template.description
        isRepeating = template.isRepeating
        applyRepeatOptions(template.repeatOptions)
        repeatType = template.repeatType.takeIf { it != RepeatType.NONE } ?: RepeatType.DAILY
        customInterval = template.repeatInterval.coerceAtLeast(1).toString()
        hasNotification = template.hasNotification
        remindBeforeOffsets = ReminderOffsets.normalize(template.remindBeforeOffsets).toSet()
        selectedCategoryId = template.categoryId
            ?.takeIf { id -> categories.any { it.id == id } }
            ?: selectedCategoryId
            ?: defaultCategoryId?.takeIf { id -> categories.any { it.id == id } }
            ?: categories.firstOrNull()?.id
        isStarred = template.isStarred
        isPrivate = false
        subtasks = template.subtaskTitles.map { title ->
            SubTask(id = UUID.randomUUID().toString(), title = title)
        }
        newSubtaskTitle = ""
    }

    fun addSubtask() {
        val title = newSubtaskTitle.trim()
        if (title.isEmpty()) return
        subtasks += SubTask(id = UUID.randomUUID().toString(), title = title)
        newSubtaskTitle = ""
    }

    fun applyDraft(draft: TaskEditorDraft) {
        itemKind = draft.kind
        taskDate = draft.date
        habitTargetPerDay = draft.habitTargetPerDay.coerceAtLeast(1)
        habitUnit = draft.habitUnit
        habitTargetPerWeek = draft.habitTargetPerWeek.coerceIn(0, 7)
        isMedication = draft.isMedication
        doseLabel = draft.doseLabel.orEmpty()
        doseWindowMinutesText = (
            draft.doseWindowMinutes ?: MedicationDoseCalculator.DEFAULT_WINDOW_MINUTES
            ).toString()
        contextTrigger = draft.contextTrigger.takeIf { it != ContextTriggerType.NONE }
            ?: ContextTriggerType.ARRIVE
        placeKey = draft.placeKey
        contextTag = draft.contextTag
        tags = TaskTagRules.normalizeList(draft.tags)
        tagDraft = ""
        wifiSsid = draft.wifiSsid.orEmpty()
        contextReminderPolicy = draft.contextReminderPolicy
        bluetoothName = draft.bluetoothName.orEmpty()
        taskItem = draft.title
        description = draft.description
        isRepeating = draft.isRepeating
        applyRepeatOptions(draft.repeatOptions)
        repeatType = draft.repeatType.takeIf { it != RepeatType.NONE } ?: RepeatType.DAILY
        customInterval = draft.repeatInterval.coerceAtLeast(1).toString()
        hasNotification = draft.hasNotification
        notificationTime = draft.notificationTime
        planTime = draft.planTime
        allDayEventDays = draft.allDayEventDays
        scheduleZoneId = draft.scheduleZoneId
        deadlineDate = draft.deadlineDate
        remindBeforeOffsets = ReminderOffsets.normalize(draft.remindBeforeOffsets).toSet()
        selectedCategoryId = draft.categoryId
        selectedPersonId = draft.personId
        selectedAssetId = draft.assetId
        selectedSharedListId = draft.sharedListId
        selectedProjectId = draft.projectId
        gtdStatus = draft.gtdStatus
        blockedByTaskId = draft.blockedByTaskId
        additionalPrerequisiteIds = draft.additionalPrerequisiteIds
        estimatedMinutesText = draft.estimatedMinutes?.toString().orEmpty()
        isStarred = draft.isStarred
        isPrivate = draft.isPrivate
        subtasks = draft.subtasks
        newSubtaskTitle = ""
    }

    fun toDraftSnapshot(editingTaskId: Long?): TaskEditorDraft =
        TaskEditorDraft(
            editingTaskId = editingTaskId,
            title = taskItem,
            description = description,
            date = taskDate,
            kind = itemKind,
            categoryId = selectedCategoryId,
            notificationTime = notificationTime,
            planTime = planTime,
            allDayEventDays = allDayEventDays?.coerceAtLeast(1).takeIf { itemKind == LifeItemKind.EVENT },
            scheduleZoneId = scheduleZoneId.takeIf { showsScheduleZone() },
            deadlineDate = deadlineDate.takeIf { itemKind == LifeItemKind.TASK },
            hasNotification = hasNotification,
            remindBeforeOffsets = ReminderOffsets.normalize(remindBeforeOffsets),
            isRepeating = isRepeating,
            repeatType = if (isRepeating) repeatType else RepeatType.NONE,
            repeatInterval = repeatInterval(),
            repeatOptions = currentRepeatOptions(),
            estimatedMinutes = estimatedMinutesText.toIntOrNull()?.takeIf { it > 0 },
            habitTargetPerDay = habitTargetPerDay.coerceAtLeast(1),
            habitUnit = habitUnit,
            habitTargetPerWeek = habitTargetPerWeek.coerceIn(0, 7),
            isMedication = isMedication,
            doseLabel = doseLabel.trim().takeIf { it.isNotEmpty() },
            doseWindowMinutes = doseWindowMinutesText.toIntOrNull()?.coerceIn(5, 24 * 60),
            contextTrigger = contextTrigger,
            contextTag = contextTag,
            tags = TaskTagRules.normalizeList(tags),
            placeKey = placeKey,
            wifiSsid = wifiSsid.trim().takeIf { it.isNotEmpty() },
            contextReminderPolicy = contextReminderPolicy,
            bluetoothName = bluetoothName.trim().takeIf { it.isNotEmpty() },
            personId = selectedPersonId,
            assetId = selectedAssetId,
            sharedListId = selectedSharedListId,
            projectId = selectedProjectId,
            gtdStatus = gtdStatus,
            blockedByTaskId = blockedByTaskId,
            additionalPrerequisiteIds = additionalPrerequisiteIds,
            isStarred = isStarred,
            isPrivate = isPrivate,
            subtasks = subtasks,
            updatedAtEpochMillis = System.currentTimeMillis(),
        )

    fun canSave(places: List<Place>, preferences: UserPreferences): Boolean = when {
        taskItem.isBlank() || (selectedCategoryId == null) -> false
        itemKind == LifeItemKind.HABIT && habitTargetPerDay < 1 -> false
        isRepeating && taskDate != null &&
            (itemKind == LifeItemKind.TASK || itemKind == LifeItemKind.EVENT) &&
            (repeatCountInvalid() || repeatEndInvalid() || completionIntervalInvalid()) -> false
        itemKind != LifeItemKind.REMINDER -> true
        contextTrigger == ContextTriggerType.WIFI -> wifiSsid.trim().isNotEmpty()
        contextTrigger == ContextTriggerType.BLUETOOTH -> bluetoothName.trim().isNotEmpty()
        contextTrigger == ContextTriggerType.ARRIVE || contextTrigger == ContextTriggerType.EXIT ->
            contextReminderPolicy.locationFallbackAt != null || reminderPlaceReady(places, preferences)
        else -> reminderPlaceReady(places, preferences)
    }

    fun buildFormOrNull(
        places: List<Place>,
        preferences: UserPreferences,
        editingTask: Task?,
    ): AddTaskForm? {
        val categoryId = selectedCategoryId ?: return null
        if (!canSave(places, preferences)) return null
        val interval = repeatInterval()
        val isLocationReminder = (itemKind == LifeItemKind.REMINDER) &&
            ((contextTrigger == ContextTriggerType.ARRIVE) ||
                (contextTrigger == ContextTriggerType.EXIT))
        val isWifiReminder = (itemKind == LifeItemKind.REMINDER) &&
            (contextTrigger == ContextTriggerType.WIFI)
        val isBluetoothReminder = (itemKind == LifeItemKind.REMINDER) &&
            (contextTrigger == ContextTriggerType.BLUETOOTH)
        val isContextReminder = isLocationReminder || isWifiReminder || isBluetoothReminder
        val timedKind = (itemKind != LifeItemKind.HABIT) &&
            (itemKind != LifeItemKind.NOTE) &&
            !isContextReminder
        val reminderPlace = if (isLocationReminder) resolveReminderPlace(places, preferences) else null
        val savedPlaceKey = placeKey.takeIf { itemKind == LifeItemKind.TASK || itemKind == LifeItemKind.EVENT }
        val savedPlaceLabel = places.firstOrNull { it.key == savedPlaceKey }?.label
            ?: editingTask?.takeIf { it.placeKey == savedPlaceKey }?.placeLabel
        return AddTaskForm(
            title = taskItem.trim(),
            description = description.trim(),
            date = taskDate,
            isRepeating = isRepeating && timedKind,
            repeatInterval = interval,
            repeatType = if (isRepeating && timedKind) repeatType else RepeatType.NONE,
            repeatOptions = if (isRepeating && timedKind) currentRepeatOptions() else RepeatOptions(),
            notificationTime = notificationTime,
            planTime = planTime,
            allDayEventDays = allDayEventDays?.coerceAtLeast(1).takeIf { itemKind == LifeItemKind.EVENT },
            scheduleZoneId = scheduleZoneId.takeIf { showsScheduleZone() },
            deadlineDate = deadlineDate.takeIf { itemKind == LifeItemKind.TASK },
            hasNotification = when {
                itemKind == LifeItemKind.NOTE || isContextReminder -> false
                else -> hasNotification
            },
            remindBeforeOffsets = if (hasNotification && !isContextReminder) {
                ReminderOffsets.normalize(remindBeforeOffsets)
            } else {
                listOf(0)
            },
            categoryId = categoryId,
            isStarred = isStarred,
            isPrivate = isPrivate,
            kind = itemKind,
            habitTargetPerDay = habitTargetPerDay,
            habitUnit = habitUnit,
            habitTargetPerWeek = if (itemKind == LifeItemKind.HABIT) {
                habitTargetPerWeek.coerceIn(0, 7)
            } else {
                0
            },
            isMedication = itemKind == LifeItemKind.HABIT && isMedication,
            doseLabel = doseLabel.takeIf {
                itemKind == LifeItemKind.HABIT && isMedication && it.isNotBlank()
            },
            doseWindowMinutes = if (itemKind == LifeItemKind.HABIT && isMedication) {
                doseWindowMinutesText.toIntOrNull()?.coerceIn(5, 24 * 60)
                    ?: MedicationDoseCalculator.DEFAULT_WINDOW_MINUTES
            } else {
                null
            },
            contextTrigger = if (itemKind == LifeItemKind.REMINDER) {
                contextTrigger
            } else {
                ContextTriggerType.NONE
            },
            contextTag = if (itemKind == LifeItemKind.NOTE || itemKind == LifeItemKind.REMINDER) {
                null
            } else {
                ContextTags.normalize(contextTag)
            },
            tags = TaskTagRules.normalizeList(tags),
            placeKey = reminderPlace?.key ?: savedPlaceKey,
            placeLabel = reminderPlace?.label ?: savedPlaceLabel,
            latitude = reminderPlace?.latitude,
            longitude = reminderPlace?.longitude,
            geofenceRadiusMeters = editingTask?.geofenceRadiusMeters ?: 150,
            wifiSsid = if (isWifiReminder) {
                wifiSsid.trim().trim('"').takeIf { it.isNotEmpty() }
            } else {
                null
            },
            contextReminderPolicy = contextReminderPolicy,
            bluetoothName = if (isBluetoothReminder) {
                bluetoothName.trim().takeIf { it.isNotEmpty() }
            } else {
                null
            },
            personId = LifeLinkRules.resolvePersonId(itemKind, selectedPersonId),
            assetId = LifeLinkRules.resolveAssetId(itemKind, selectedAssetId),
            sharedListId = LifeLinkRules.resolveSharedListId(itemKind, selectedSharedListId),
            projectId = selectedProjectId,
            gtdStatus = gtdStatus,
            blockedByTaskId = blockedByTaskId,
            additionalPrerequisiteIds = additionalPrerequisiteIds,
            estimatedMinutes = if (
                itemKind == LifeItemKind.NOTE || itemKind == LifeItemKind.REMINDER
            ) {
                null
            } else {
                estimatedMinutesText.toIntOrNull()?.takeIf { it > 0 }
            },
            subtasks = collectSubtasks(),
        )
    }

    private fun reminderPlaceReady(places: List<Place>, preferences: UserPreferences): Boolean {
        val placeKey = locationPlaceKey
        val selected = places.firstOrNull { it.key == placeKey }
        return selected?.hasCoordinates == true ||
            (placeKey == SavedPlaceKeys.HOME &&
                preferences.homeLatitude != null &&
                preferences.homeLongitude != null) ||
            (placeKey == SavedPlaceKeys.WORK &&
                preferences.workLatitude != null &&
                preferences.workLongitude != null)
    }

    private fun resolveReminderPlace(
        places: List<Place>,
        preferences: UserPreferences,
    ): PlaceSnapshot {
        val placeKey = locationPlaceKey
        val matchedPlace = places.firstOrNull { it.key == placeKey }
        return when {
            matchedPlace != null -> PlaceSnapshot(
                key = matchedPlace.key,
                label = matchedPlace.label,
                latitude = matchedPlace.latitude ?: when (matchedPlace.key) {
                    SavedPlaceKeys.HOME -> preferences.homeLatitude
                    SavedPlaceKeys.WORK -> preferences.workLatitude
                    else -> null
                },
                longitude = matchedPlace.longitude ?: when (matchedPlace.key) {
                    SavedPlaceKeys.HOME -> preferences.homeLongitude
                    SavedPlaceKeys.WORK -> preferences.workLongitude
                    else -> null
                },
            )
            placeKey == SavedPlaceKeys.WORK -> PlaceSnapshot(
                key = SavedPlaceKeys.WORK,
                label = "İş",
                latitude = preferences.workLatitude,
                longitude = preferences.workLongitude,
            )
            else -> PlaceSnapshot(
                key = SavedPlaceKeys.HOME,
                label = "Ev",
                latitude = preferences.homeLatitude,
                longitude = preferences.homeLongitude,
            )
        }
    }

    private fun collectSubtasks(): List<SubTask> {
        return buildList {
            addAll(
                subtasks.mapNotNull { item ->
                    val title = item.title.trim()
                    if (title.isEmpty()) null else item.copy(title = title)
                },
            )
            val pending = newSubtaskTitle.trim()
            if (pending.isNotEmpty()) {
                add(SubTask(id = UUID.randomUUID().toString(), title = pending))
            }
        }
    }
}

internal fun createAddTaskEditorState(
    editingTask: Task?,
    preferredKind: LifeItemKind,
    defaultNotificationTime: LocalTime,
    defaultRemindBeforeMinutes: Int,
    defaultCategoryId: Long?,
    categories: List<Category>,
    initialDate: LocalDate = LocalDate.now(),
): AddTaskEditorState {
    val state = AddTaskEditorState()
    state.itemKind = editingTask?.kind ?: preferredKind
    state.taskDate = when {
        editingTask != null -> editingTask.date
        preferredKind == LifeItemKind.EVENT ||
            preferredKind == LifeItemKind.HABIT -> initialDate
        preferredKind == LifeItemKind.REMINDER -> initialDate
        else -> null
    }
    state.habitTargetPerDay = (editingTask?.habitTargetPerDay ?: 1).coerceAtLeast(1)
    state.habitUnit = editingTask?.habitUnit ?: "COUNT"
    state.habitTargetPerWeek = (editingTask?.habitTargetPerWeek ?: 0).coerceIn(0, 7)
    state.isMedication = editingTask?.isMedication == true
    state.doseLabel = editingTask?.doseLabel.orEmpty()
    state.doseWindowMinutesText = (
        editingTask?.doseWindowMinutes ?: MedicationDoseCalculator.DEFAULT_WINDOW_MINUTES
        ).toString()
    state.contextTrigger = editingTask?.contextTrigger ?: ContextTriggerType.ARRIVE
    state.placeKey = editingTask?.placeKey
    state.contextTag = editingTask?.contextTag
    state.tags = TaskTagRules.normalizeList(editingTask?.tags.orEmpty())
    state.tagDraft = ""
    state.wifiSsid = editingTask?.wifiSsid.orEmpty()
    state.contextReminderPolicy = editingTask?.contextReminderPolicy ?: ContextReminderPolicy()
    state.bluetoothName = editingTask?.bluetoothName.orEmpty()
    state.taskItem = editingTask?.title.orEmpty()
    state.description = editingTask?.description.orEmpty()
    state.isRepeating = editingTask?.isRepeating == true
    state.hasExistingSeries = editingTask?.seriesId != null
    state.applyRepeatOptions(editingTask?.repeatOptions ?: RepeatOptions())
    state.repeatType = editingTask?.repeatType?.takeIf { it != RepeatType.NONE }
        ?: RepeatType.DAILY
    state.customInterval = (editingTask?.repeatInterval ?: 1).toString()
    state.hasNotification = when {
        state.taskDate == null -> false
        else -> editingTask?.hasNotification ?: true
    }
    state.notificationTime = editingTask?.notificationTime ?: defaultNotificationTime
    state.planTime = editingTask?.planTime
    state.allDayEventDays = editingTask?.allDayEventDays
    state.scheduleZoneId = editingTask?.scheduleZoneId
    state.deadlineDate = editingTask?.deadlineDate
    state.remindBeforeOffsets = ReminderOffsets.normalize(
        editingTask?.remindBeforeOffsets ?: listOf(defaultRemindBeforeMinutes),
    ).toSet()
    state.selectedCategoryId = editingTask?.categoryId
        ?: defaultCategoryId?.takeIf { id -> categories.any { it.id == id } }
    state.selectedPersonId = editingTask?.personId
    state.selectedAssetId = editingTask?.assetId
    state.selectedSharedListId = editingTask?.sharedListId
    state.selectedProjectId = editingTask?.projectId
    state.gtdStatus = editingTask?.gtdStatus ?: GtdStatus.INBOX
    state.blockedByTaskId = editingTask?.blockedByTaskId
    state.additionalPrerequisiteIds = editingTask?.additionalPrerequisiteIds.orEmpty()
    state.estimatedMinutesText = editingTask?.estimatedMinutes?.toString().orEmpty()
    state.isStarred = editingTask?.isStarred ?: false
    state.isPrivate = editingTask?.isPrivate ?: false
    state.subtasks = editingTask?.subtasks.orEmpty()
    state.newSubtaskTitle = ""
    return state
}

private data class PlaceSnapshot(
    val key: String,
    val label: String,
    val latitude: Double?,
    val longitude: Double?,
)
