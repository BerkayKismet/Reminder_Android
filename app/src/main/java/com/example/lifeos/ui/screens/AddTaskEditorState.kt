package com.example.lifeos.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.lifeos.domain.LifeLinkRules
import com.example.lifeos.domain.MedicationDoseCalculator
import com.example.lifeos.domain.ReminderOffsets
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.ContextTags
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.ui.AddTaskForm
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

internal class AddTaskEditorState {
    var itemKind by mutableStateOf(LifeItemKind.TASK)
    var taskDate by mutableStateOf(LocalDate.now())
    var habitTargetPerDay by mutableIntStateOf(1)
    var habitTargetPerWeek by mutableIntStateOf(0)
    var isMedication by mutableStateOf(value = false)
    var doseLabel by mutableStateOf("")
    var doseWindowMinutesText by mutableStateOf(
        MedicationDoseCalculator.DEFAULT_WINDOW_MINUTES.toString(),
    )
    var contextTrigger by mutableStateOf(ContextTriggerType.ARRIVE)
    var placeKey by mutableStateOf(SavedPlaceKeys.HOME)
    var contextTag by mutableStateOf<String?>(null)
    var wifiSsid by mutableStateOf("")
    var bluetoothName by mutableStateOf("")
    var taskItem by mutableStateOf("")
    var description by mutableStateOf("")
    var isRepeating by mutableStateOf(value = false)
    var repeatType by mutableStateOf(RepeatType.DAILY)
    var customInterval by mutableStateOf("1")
    var hasNotification by mutableStateOf(value = true)
    var notificationTime by mutableStateOf<LocalTime>(LocalTime.of(9, 0))
    var remindBeforeOffsets by mutableStateOf(setOf(0))
    var selectedCategoryId by mutableStateOf<Long?>(null)
    var selectedPersonId by mutableStateOf<Long?>(null)
    var selectedAssetId by mutableStateOf<Long?>(null)
    var selectedSharedListId by mutableStateOf<Long?>(null)
    var selectedProjectId by mutableStateOf<Long?>(null)
    var gtdStatus by mutableStateOf(GtdStatus.INBOX)
    var blockedByTaskId by mutableStateOf<Long?>(null)
    var estimatedMinutesText by mutableStateOf("")
    var isStarred by mutableStateOf(value = false)
    var subtasks by mutableStateOf<List<SubTask>>(emptyList())
    var newSubtaskTitle by mutableStateOf("")

    fun applyTemplate(
        template: TaskTemplate,
        categories: List<Category>,
        defaultCategoryId: Long?,
    ) {
        itemKind = LifeItemKind.TASK
        taskItem = template.title
        description = template.description
        isRepeating = template.isRepeating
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

    fun canSave(places: List<Place>, preferences: UserPreferences): Boolean = when {
        taskItem.isBlank() || (selectedCategoryId == null) -> false
        itemKind != LifeItemKind.REMINDER -> true
        contextTrigger == ContextTriggerType.WIFI -> wifiSsid.trim().isNotEmpty()
        contextTrigger == ContextTriggerType.BLUETOOTH -> bluetoothName.trim().isNotEmpty()
        else -> reminderPlaceReady(places, preferences)
    }

    fun buildFormOrNull(
        places: List<Place>,
        preferences: UserPreferences,
        editingTask: Task?,
    ): AddTaskForm? {
        val categoryId = selectedCategoryId ?: return null
        if (taskItem.isBlank()) return null
        val interval = if (isRepeating && (repeatType == RepeatType.CUSTOM)) {
            customInterval.toIntOrNull() ?: 1
        } else {
            1
        }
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
        val resolvedPlace = resolveReminderPlace(
            isLocationReminder = isLocationReminder,
            places = places,
            preferences = preferences,
        )
        return AddTaskForm(
            title = taskItem.trim(),
            description = description.trim(),
            date = taskDate,
            isRepeating = isRepeating && timedKind,
            repeatInterval = interval,
            repeatType = if (isRepeating && timedKind) repeatType else RepeatType.NONE,
            notificationTime = notificationTime,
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
            kind = itemKind,
            habitTargetPerDay = habitTargetPerDay,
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
            placeKey = resolvedPlace?.key,
            placeLabel = resolvedPlace?.label,
            latitude = resolvedPlace?.latitude,
            longitude = resolvedPlace?.longitude,
            geofenceRadiusMeters = editingTask?.geofenceRadiusMeters ?: 150,
            wifiSsid = if (isWifiReminder) {
                wifiSsid.trim().trim('"').takeIf { it.isNotEmpty() }
            } else {
                null
            },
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
        isLocationReminder: Boolean,
        places: List<Place>,
        preferences: UserPreferences,
    ): PlaceSnapshot? {
        if (!isLocationReminder) return null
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
    state.taskDate = editingTask?.date ?: initialDate
    state.habitTargetPerDay = (editingTask?.habitTargetPerDay ?: 1).coerceAtLeast(1)
    state.habitTargetPerWeek = (editingTask?.habitTargetPerWeek ?: 0).coerceIn(0, 7)
    state.isMedication = editingTask?.isMedication == true
    state.doseLabel = editingTask?.doseLabel.orEmpty()
    state.doseWindowMinutesText = (
        editingTask?.doseWindowMinutes ?: MedicationDoseCalculator.DEFAULT_WINDOW_MINUTES
        ).toString()
    state.contextTrigger = editingTask?.contextTrigger ?: ContextTriggerType.ARRIVE
    state.placeKey = editingTask?.placeKey ?: SavedPlaceKeys.HOME
    state.contextTag = editingTask?.contextTag
    state.wifiSsid = editingTask?.wifiSsid.orEmpty()
    state.bluetoothName = editingTask?.bluetoothName.orEmpty()
    state.taskItem = editingTask?.title.orEmpty()
    state.description = editingTask?.description.orEmpty()
    state.isRepeating = editingTask?.isRepeating == true
    state.repeatType = editingTask?.repeatType?.takeIf { it != RepeatType.NONE }
        ?: RepeatType.DAILY
    state.customInterval = (editingTask?.repeatInterval ?: 1).toString()
    state.hasNotification = editingTask?.hasNotification ?: true
    state.notificationTime = editingTask?.notificationTime ?: defaultNotificationTime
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
    state.estimatedMinutesText = editingTask?.estimatedMinutes?.toString().orEmpty()
    state.isStarred = editingTask?.isStarred ?: false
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
