package com.example.lifeos.ui.screens

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.lifeos.R
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RecordText
import com.example.lifeos.ui.components.TextHistoryButton
import com.example.lifeos.ui.notes.VoiceNoteSection
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskEditorDraft
import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.ui.AddTaskForm
import com.example.lifeos.ui.QuickAddDraft
import com.example.lifeos.ui.ShareCaptureEditorDraft
import com.example.lifeos.domain.QuickAddTaskCalculator
import com.example.lifeos.domain.parseIgnoredCueKinds
import com.example.lifeos.domain.usecase.SeriesEditScope
import java.time.LocalDateTime
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import com.example.lifeos.domain.daylightSavingCorrection
import com.example.lifeos.domain.resolveScheduleZone

@Composable
fun AddTaskScreen(
    onBack: () -> Unit,
    onSaveTask: (AddTaskForm) -> Unit,
    modifier: Modifier = Modifier,
    categories: List<Category> = emptyList(),
    people: List<Person> = emptyList(),
    assets: List<Asset> = emptyList(),
    sharedLists: List<SharedList> = emptyList(),
    projects: List<Project> = emptyList(),
    places: List<Place> = emptyList(),
    linkableTasks: List<Task> = emptyList(),
    templates: List<TaskTemplate> = emptyList(),
    onSaveTemplate: (String, AddTaskForm) -> Unit = { _, _ -> },
    onManageTemplates: () -> Unit = {},
    onManageCategories: () -> Unit = {},
    editingTask: Task? = null,
    quickAddDraft: QuickAddDraft? = null,
    shareCaptureDraft: ShareCaptureEditorDraft? = null,
    restoredDraft: TaskEditorDraft? = null,
    preferredKind: LifeItemKind = LifeItemKind.TASK,
    preferences: UserPreferences = UserPreferences(),
    initialDate: LocalDate = LocalDate.now(),
    defaultNotificationTime: LocalTime = LocalTime.of(9, 0),
    defaultRemindBeforeMinutes: Int = 0,
    defaultCategoryId: Long? = null,
    attachments: List<Attachment> = emptyList(),
    onAddAttachment: (Uri, String?, String?) -> Unit = { _, _, _ -> },
    onDeleteAttachment: (Long) -> Unit = {},
    onSaveVoiceNote: suspend (String, ByteArray) -> Boolean = { _, _ -> false },
    onSaveDraft: (TaskEditorDraft) -> Unit = {},
    onDiscardDraft: () -> Unit = {},
    onOpenReminder: (() -> Unit)? = null,
    recordTools: @Composable () -> Unit = {},
) {
    val isEditing = editingTask != null
    var draftBannerVisible by rememberSaveable(editingTask?.id, restoredDraft?.updatedAtEpochMillis) {
        mutableStateOf(
            restoredDraft != null && restoredDraft.updatedAtEpochMillis > 0 &&
                quickAddDraft == null && shareCaptureDraft == null,
        )
    }
    val state = remember(
        editingTask?.id,
        quickAddDraft,
        shareCaptureDraft?.title,
        shareCaptureDraft?.description,
        shareCaptureDraft?.stagedAttachments?.size,
        restoredDraft?.updatedAtEpochMillis,
    ) {
        createAddTaskEditorState(
            editingTask = editingTask,
            preferredKind = preferredKind,
            defaultNotificationTime = defaultNotificationTime,
            defaultRemindBeforeMinutes = defaultRemindBeforeMinutes,
            defaultCategoryId = defaultCategoryId,
            categories = categories,
            initialDate = initialDate,
        ).apply {
            if (restoredDraft != null && quickAddDraft == null && shareCaptureDraft == null) {
                applyDraft(restoredDraft)
            }
            shareCaptureDraft?.let { draft ->
                taskItem = draft.title
                description = draft.description
            }
            quickAddDraft?.let { draft ->
                val ignored = parseIgnoredCueKinds(draft.ignoredCueKinds)
                val planned = QuickAddTaskCalculator.plan(
                    rawTitle = draft.text,
                    selectedDate = draft.date,
                    explicitNotificationTime = draft.notificationTime,
                    preferences = preferences,
                    categories = categories,
                    people = people,
                    places = places,
                    now = LocalDateTime.now(),
                    ignoredKinds = ignored,
                )
                taskItem = planned?.title ?: draft.text
                taskDate = planned?.date ?: draft.date
                notificationTime = planned?.notificationTime ?: draft.notificationTime
                    ?: defaultNotificationTime
                planned?.let {
                    itemKind = it.kind
                    planTime = it.planTime
                    contextTrigger = it.contextTrigger
                    it.placeKey?.let { key -> placeKey = key }
                    selectedCategoryId = it.categoryId
                    selectedPersonId = it.personId
                    hasNotification = it.hasNotification
                    remindBeforeOffsets = it.remindBeforeOffsets.toSet()
                    it.estimatedMinutes?.let { minutes ->
                        estimatedMinutesText = minutes.toString()
                    }
                    if (it.isRepeating) {
                        isRepeating = true
                        repeatType = it.repeatType
                        applyRepeatOptions(it.repeatOptions)
                        customInterval = it.repeatInterval.coerceAtLeast(1).toString()
                    }
                }
            }
        }
    }
    LaunchedEffect(editingTask?.id, preferredKind) {
        if (quickAddDraft == null && restoredDraft == null && shareCaptureDraft == null) {
            state.itemKind = editingTask?.kind ?: preferredKind
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, state, editingTask?.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                onSaveDraft(state.toDraftSnapshot(editingTask?.id))
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onSaveDraft(state.toDraftSnapshot(editingTask?.id))
        }
    }

    val pickingPlanTime = rememberSaveable { mutableStateOf<Boolean?>(null) }
    val dateField = rememberSaveable { mutableStateOf<EditorDateField?>(null) }
    val showSeriesScope = rememberSaveable(editingTask?.id) { mutableStateOf(false) }
    var showTimeCorrection by rememberSaveable(editingTask?.id) { mutableStateOf(false) }

    fun save(form: AddTaskForm) {
        if (editingTask?.date != null && editingTask.repeatType != RepeatType.AFTER_COMPLETION &&
            (editingTask.seriesId != null || editingTask.isRepeating) &&
            !editingTask.isCompleted && !editingTask.isSkipped && !editingTask.isArchived && !editingTask.isInTrash
        ) {
            showSeriesScope.value = true
        } else {
            onSaveTask(form)
        }
    }

    fun corrections(form: AddTaskForm): List<ScheduleCorrection> {
        val date = (if (form.isRepeating) state.seriesStart() else form.date) ?: return emptyList()
        val zone = resolveScheduleZone(form.scheduleZoneId)
        if (!state.showsScheduleZone()) return emptyList()
        return buildList {
            fun check(label: Int, time: LocalTime?) {
                val original = time?.let(date::atTime) ?: return
                val corrected = daylightSavingCorrection(original, zone) ?: return
                add(ScheduleCorrection(label, original, corrected))
            }
            check(R.string.plan_time, form.planTime)
            if (form.hasNotification) check(R.string.notification_time, form.notificationTime)
        }
    }
    val showSaveTemplateDialog = remember { mutableStateOf(value = false) }
    val templateName = remember { mutableStateOf(value = "") }
    dateField.value?.let { field ->
        val selectedDate = when (field) {
            EditorDateField.PLAN -> state.taskDate
            EditorDateField.DEADLINE -> state.deadlineDate
            EditorDateField.REPEAT_END -> state.repeatOptions.endDate
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = (selectedDate ?: state.taskDate ?: LocalDate.now())
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { dateField.value = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val date = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            when (field) {
                                EditorDateField.PLAN -> state.taskDate = date
                                EditorDateField.DEADLINE -> state.deadlineDate = date
                                EditorDateField.REPEAT_END ->
                                    state.repeatOptions = state.repeatOptions.copy(endDate = date)
                            }
                        }
                        dateField.value = null
                    },
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { dateField.value = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    pickingPlanTime.value?.let { forPlan ->
        val initialTime = if (forPlan) {
            state.planTime ?: state.notificationTime
        } else {
            state.notificationTime
        }
        val timePickerState = rememberTimePickerState(
            initialHour = initialTime.hour,
            initialMinute = initialTime.minute,
        )
        TimePickerDialog(
            title = stringResource(if (forPlan) R.string.plan_time else R.string.notification_time),
            onCancel = { pickingPlanTime.value = null },
            onConfirm = {
                val time = LocalTime.of(timePickerState.hour, timePickerState.minute)
                if (forPlan) {
                    state.planTime = time
                } else {
                    state.notificationTime = time
                }
                pickingPlanTime.value = null
            },
        ) {
            TimePicker(state = timePickerState)
        }
    }

    fun submit() {
        val form = state.buildFormOrNull(
            places = places,
            preferences = preferences,
            editingTask = editingTask,
        ) ?: return
        if (corrections(form).isEmpty()) {
            save(form)
        } else {
            showTimeCorrection = true
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (isEditing) R.string.edit_task_title else R.string.new_task_title,
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                actions = {
                    if (onOpenReminder != null) {
                        IconButton(onClick = onOpenReminder) {
                            Icon(
                                painter = androidx.compose.ui.res.painterResource(R.drawable.ic_notification),
                                contentDescription = stringResource(R.string.reminder_history),
                            )
                        }
                    }
                    if (draftBannerVisible) {
                        TextButton(
                            onClick = {
                                onDiscardDraft()
                                draftBannerVisible = false
                                // Reset to original record / empty form without writing Room.
                                val reset = createAddTaskEditorState(
                                    editingTask = editingTask,
                                    preferredKind = preferredKind,
                                    defaultNotificationTime = defaultNotificationTime,
                                    defaultRemindBeforeMinutes = defaultRemindBeforeMinutes,
                                    defaultCategoryId = defaultCategoryId,
                                    categories = categories,
                                    initialDate = initialDate,
                                )
                                state.itemKind = reset.itemKind
                                state.taskDate = reset.taskDate
                                state.taskItem = reset.taskItem
                                state.description = reset.description
                                state.subtasks = reset.subtasks
                                state.selectedCategoryId = reset.selectedCategoryId
                                state.hasNotification = reset.hasNotification
                                state.notificationTime = reset.notificationTime
                                state.planTime = reset.planTime
                                state.allDayEventDays = reset.allDayEventDays
                                state.scheduleZoneId = reset.scheduleZoneId
                                state.deadlineDate = reset.deadlineDate
                                state.isRepeating = reset.isRepeating
                                state.repeatType = reset.repeatType
                                state.applyRepeatOptions(reset.repeatOptions)
                                state.customInterval = reset.customInterval
                                state.remindBeforeOffsets = reset.remindBeforeOffsets
                                state.isStarred = reset.isStarred
                                state.isPrivate = reset.isPrivate
                                state.gtdStatus = reset.gtdStatus
                                state.estimatedMinutesText = reset.estimatedMinutesText
                                state.habitTargetPerDay = reset.habitTargetPerDay
                                state.habitUnit = reset.habitUnit
                                state.habitTargetPerWeek = reset.habitTargetPerWeek
                                state.isMedication = reset.isMedication
                                state.doseLabel = reset.doseLabel
                                state.doseWindowMinutesText = reset.doseWindowMinutesText
                                state.contextTrigger = reset.contextTrigger
                                state.placeKey = reset.placeKey
                                state.contextTag = reset.contextTag
                                state.tags = reset.tags
                                state.tagDraft = ""
                                state.wifiSsid = reset.wifiSsid
                                state.bluetoothName = reset.bluetoothName
                                state.contextReminderPolicy = reset.contextReminderPolicy
                                state.selectedPersonId = reset.selectedPersonId
                                state.selectedAssetId = reset.selectedAssetId
                                state.selectedSharedListId = reset.selectedSharedListId
                                state.selectedProjectId = reset.selectedProjectId
                                state.blockedByTaskId = reset.blockedByTaskId
                                state.additionalPrerequisiteIds = reset.additionalPrerequisiteIds
                                state.newSubtaskTitle = ""
                            },
                        ) {
                            Text(stringResource(R.string.draft_discard))
                        }
                    }
                    var menuExpanded by remember { mutableStateOf(false) }
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.menu),
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.template_save)) },
                            enabled = state.taskItem.isNotBlank(),
                            onClick = {
                                menuExpanded = false
                                templateName.value = state.taskItem.trim()
                                showSaveTemplateDialog.value = true
                            },
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            Button(
                onClick = ::submit,
                enabled = state.canSave(places, preferences),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(stringResource(if (isEditing) R.string.save else R.string.add))
            }
        },
    ) { innerPadding ->
        AddTaskEditorForm(
            innerPadding = innerPadding,
            state = state,
            isEditing = isEditing,
            editingTaskId = editingTask?.id,
            recordTools = {
                if (editingTask?.kind == LifeItemKind.NOTE && state.itemKind == LifeItemKind.NOTE) {
                    val saved = RecordText(editingTask.description, editingTask.title)
                    TextHistoryButton(
                        saved = saved,
                        revisions = editingTask.textRevisions,
                        canApply = RecordText(state.description, state.taskItem) == saved,
                        onApply = { text ->
                            state.taskItem = text.title.orEmpty()
                            state.description = text.body
                        },
                    )
                }
                recordTools()
            },
            shareCaptureHint = shareCaptureDraft != null,
            pendingShareAttachmentCount = shareCaptureDraft?.stagedAttachments?.size ?: 0,
            categories = categories,
            people = people,
            assets = assets,
            sharedLists = sharedLists,
            projects = projects,
            places = places,
            linkableTasks = linkableTasks,
            templates = templates,
            preferences = preferences,
            defaultCategoryId = defaultCategoryId,
            attachments = attachments,
            canRecordVoiceNote = editingTask?.kind == LifeItemKind.NOTE,
            onSaveVoiceNote = onSaveVoiceNote,
            onManageTemplates = onManageTemplates,
            onManageCategories = onManageCategories,
            onAddAttachment = onAddAttachment,
            onDeleteAttachment = onDeleteAttachment,
            onPickTime = { pickingPlanTime.value = false },
            onPickPlanTime = { pickingPlanTime.value = true },
            onPickOtherDate = { dateField.value = EditorDateField.PLAN },
            onPickDeadline = { dateField.value = EditorDateField.DEADLINE },
            onPickRepeatEnd = { dateField.value = EditorDateField.REPEAT_END },
        )
    }

    if (showTimeCorrection) {
        val form = state.buildFormOrNull(places, preferences, editingTask)
        if (form != null) {
            val formatter = DateTimeFormatter.ofPattern("d MMM yyyy HH:mm")
            AlertDialog(
                onDismissRequest = { showTimeCorrection = false },
                title = { Text(stringResource(R.string.schedule_gap_title)) },
                text = {
                    Column {
                        Text(stringResource(R.string.schedule_gap_description))
                        corrections(form).forEach { change ->
                            Text(stringResource(
                                R.string.schedule_gap_change,
                                stringResource(change.label),
                                change.original.format(formatter),
                                change.corrected.format(formatter),
                            ))
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        showTimeCorrection = false
                        save(form)
                    }) { Text(stringResource(R.string.schedule_gap_confirm)) }
                },
                dismissButton = {
                    TextButton(onClick = { showTimeCorrection = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                },
            )
        }
    }

    if (showSeriesScope.value) {
        AlertDialog(
            onDismissRequest = { showSeriesScope.value = false },
            title = { Text(stringResource(R.string.series_edit_title)) },
            text = {
                Column {
                    val scopes = listOf(
                        SeriesEditScope.ONLY_THIS to R.string.series_edit_only_this,
                        SeriesEditScope.THIS_AND_FOLLOWING to R.string.series_edit_following,
                        SeriesEditScope.ENTIRE_SERIES to R.string.series_edit_entire,
                    )
                    scopes.forEach { (scope, label) ->
                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val form = state.buildFormOrNull(places, preferences, editingTask)
                                showSeriesScope.value = false
                                if (form != null) onSaveTask(form.copy(seriesScope = scope))
                            },
                        ) {
                            Text(stringResource(label))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSeriesScope.value = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }

    if (showSaveTemplateDialog.value) {
        SaveTemplateDialog(
            templateName = templateName.value,
            taskTitle = state.taskItem,
            onTemplateNameChange = { templateName.value = it },
            onDismiss = { showSaveTemplateDialog.value = false },
        ) {
            val form = state.buildFormOrNull(places, preferences, editingTask)
                ?: return@SaveTemplateDialog
            onSaveTemplate(templateName.value.trim().ifBlank { form.title }, form)
            showSaveTemplateDialog.value = false
        }
    }
}

private data class ScheduleCorrection(
    val label: Int,
    val original: LocalDateTime,
    val corrected: LocalDateTime,
)

@Composable
private fun SaveTemplateDialog(
    templateName: String,
    taskTitle: String,
    onTemplateNameChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.template_save)) },
        text = {
            OutlinedTextField(
                value = templateName,
                onValueChange = onTemplateNameChange,
                label = { Text(stringResource(R.string.template_name_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = templateName.isNotBlank() || taskTitle.isNotBlank(),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

private enum class EditorDateField { PLAN, DEADLINE, REPEAT_END }

@Composable
private fun AddTaskEditorForm(
    innerPadding: PaddingValues,
    state: AddTaskEditorState,
    isEditing: Boolean,
    editingTaskId: Long?,
    recordTools: @Composable () -> Unit,
    shareCaptureHint: Boolean,
    pendingShareAttachmentCount: Int,
    categories: List<Category>,
    people: List<Person>,
    assets: List<Asset>,
    sharedLists: List<SharedList>,
    projects: List<Project>,
    places: List<Place>,
    linkableTasks: List<Task>,
    templates: List<TaskTemplate>,
    preferences: UserPreferences,
    defaultCategoryId: Long?,
    attachments: List<Attachment>,
    onManageTemplates: () -> Unit,
    onManageCategories: () -> Unit,
    onAddAttachment: (Uri, String?, String?) -> Unit,
    onDeleteAttachment: (Long) -> Unit,
    canRecordVoiceNote: Boolean,
    onSaveVoiceNote: suspend (String, ByteArray) -> Boolean,
    onPickTime: () -> Unit,
    onPickPlanTime: () -> Unit,
    onPickOtherDate: () -> Unit,
    onPickDeadline: () -> Unit,
    onPickRepeatEnd: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState())
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
            ) {
                focusManager.clearFocus()
            },
    ) {
        if (shareCaptureHint) {
            Text(
                text = stringResource(R.string.share_capture_editor_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (pendingShareAttachmentCount > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.share_capture_pending_attachments,
                        pendingShareAttachmentCount,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
        if (!isEditing && templates.isNotEmpty()) {
            AddTaskTemplateRow(
                templates = templates,
                onApply = { template ->
                    state.applyTemplate(template, categories, defaultCategoryId)
                },
                onManage = onManageTemplates,
            )
        }
        AddTaskKindSection(state = state, isEditing = isEditing)
        AddTaskTitleFields(state = state)
        recordTools()
        AddTaskCategorySection(
            categories = categories,
            selectedCategoryId = state.selectedCategoryId,
            onSelect = { state.selectedCategoryId = it },
            onManageCategories = onManageCategories,
        )
        if (state.itemKind == LifeItemKind.REMINDER) {
            AddTaskContextSection(
                state = state,
                places = places,
                preferences = preferences,
            )
        }
        if ((state.itemKind != LifeItemKind.NOTE) && (state.itemKind != LifeItemKind.REMINDER)) {
            AddTaskDateSection(state = state, onPickOtherDate = onPickOtherDate)
            if (state.itemKind == LifeItemKind.EVENT) {
                AddTaskAllDaySection(state)
            }
            val isTimedEvent = state.itemKind == LifeItemKind.EVENT && state.allDayEventDays == null
            if (state.taskDate != null && (state.itemKind == LifeItemKind.TASK || isTimedEvent)) {
                AddTaskPlanTimeSection(state = state, onPickTime = onPickPlanTime)
                if (isTimedEvent) AddTaskDurationField(state)
            }
            AddTaskNotificationSection(
                state = state,
                includeNewOccurrences = !isEditing,
                onPickTime = onPickTime,
                onPickDate = onPickOtherDate,
            )
            if (state.itemKind != LifeItemKind.HABIT && state.taskDate != null) {
                AddTaskRepeatSection(state = state, onPickEndDate = onPickRepeatEnd)
            }
        }
        val showVoiceNotes = canRecordVoiceNote && state.itemKind == LifeItemKind.NOTE
        val voiceAttachments = if (showVoiceNotes) {
            attachments.filter { it.mimeType.startsWith("audio/", ignoreCase = true) }
        } else {
            emptyList()
        }
        if (showVoiceNotes) {
            VoiceNoteSection(voiceAttachments, onSaveVoiceNote, onDeleteAttachment)
        } else if (state.itemKind == LifeItemKind.NOTE) {
            Text(stringResource(R.string.voice_note_save_text_first))
        }
        val otherAttachments = attachments - voiceAttachments.toSet()
        // Dolu bir alan kapalı bölümde gizli kalmasın; açıldıktan sonra yazarken kapanmasın.
        val hasDetails = state.hasDetails() || otherAttachments.isNotEmpty()
        var showDetails by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(hasDetails) {
            if (hasDetails) showDetails = true
        }
        if (!hasDetails) {
            TextButton(onClick = { showDetails = !showDetails }) {
                Text(stringResource(if (showDetails) R.string.editor_options_less else R.string.editor_options_more))
            }
        }
        if (showDetails || hasDetails) {
            if (state.itemKind == LifeItemKind.TASK || state.itemKind == LifeItemKind.EVENT) {
                AddTaskSavedPlaceSection(state, places)
            }
            if (state.itemKind == LifeItemKind.TASK) {
                AddTaskDeadlineSection(state = state, onPickDate = onPickDeadline)
            }
            if (state.showsScheduleZone()) AddTaskScheduleZone(state)
            AddTaskTagsSection(state = state)
            if (state.itemKind == LifeItemKind.TASK || state.itemKind == LifeItemKind.HABIT) {
                AddTaskDurationField(state)
            }
            if (state.itemKind == LifeItemKind.TASK || state.itemKind == LifeItemKind.EVENT) {
                AddTaskSubtasksSection(state = state)
            }
            AddTaskLinkSection(
                state = state,
                people = people,
                assets = assets,
                sharedLists = sharedLists,
            )
            if (state.itemKind == LifeItemKind.TASK || state.itemKind == LifeItemKind.EVENT) {
                AddTaskPlanningSection(
                    state = state,
                    projects = projects,
                    linkableTasks = linkableTasks,
                    editingTaskId = editingTaskId,
                )
            }
            AddTaskPrivateRow(
                isPrivate = state.isPrivate,
            ) { state.isPrivate = !state.isPrivate }
            if (isEditing) {
                AddTaskAttachmentsSection(
                    attachments = otherAttachments,
                    onAddAttachment = onAddAttachment,
                    onDeleteAttachment = onDeleteAttachment,
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
