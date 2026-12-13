package com.example.lifeos.ui.screens

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.ui.AddTaskForm
import com.example.lifeos.ui.QuickAddDraft
import com.example.lifeos.domain.QuickAddTaskCalculator
import java.time.LocalDateTime
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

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
    onManageCategories: () -> Unit = {},
    editingTask: Task? = null,
    quickAddDraft: QuickAddDraft? = null,
    preferredKind: LifeItemKind = LifeItemKind.TASK,
    preferences: UserPreferences = UserPreferences(),
    initialDate: LocalDate = LocalDate.now(),
    defaultNotificationTime: LocalTime = LocalTime.of(9, 0),
    defaultRemindBeforeMinutes: Int = 0,
    defaultCategoryId: Long? = null,
    attachments: List<Attachment> = emptyList(),
    onAddAttachment: (Uri, String?, String?) -> Unit = { _, _, _ -> },
    onDeleteAttachment: (Long) -> Unit = {},
) {
    val isEditing = editingTask != null
    val state = remember(editingTask?.id, quickAddDraft) {
        createAddTaskEditorState(
            editingTask = editingTask,
            preferredKind = preferredKind,
            defaultNotificationTime = defaultNotificationTime,
            defaultRemindBeforeMinutes = defaultRemindBeforeMinutes,
            defaultCategoryId = defaultCategoryId,
            categories = categories,
            initialDate = initialDate,
        ).apply {
            quickAddDraft?.let { draft ->
                val planned = QuickAddTaskCalculator.plan(
                    draft.text, draft.date, draft.notificationTime, preferences,
                    categories, people, places, LocalDateTime.now(),
                )
                taskItem = planned?.title ?: draft.text
                taskDate = planned?.date ?: draft.date
                notificationTime = planned?.notificationTime ?: draft.notificationTime
                    ?: defaultNotificationTime
                planned?.let {
                    itemKind = it.kind
                    contextTrigger = it.contextTrigger
                    it.placeKey?.let { key -> placeKey = key }
                    selectedCategoryId = it.categoryId
                    selectedPersonId = it.personId
                    hasNotification = it.hasNotification
                    remindBeforeOffsets = it.remindBeforeOffsets.toSet()
                }
            }
        }
    }
    LaunchedEffect(editingTask?.id, preferredKind) {
        if (quickAddDraft == null) state.itemKind = editingTask?.kind ?: preferredKind
    }

    val showTimePicker = remember { mutableStateOf(value = false) }
    val showDatePicker = remember { mutableStateOf(value = false) }
    val showSaveTemplateDialog = remember { mutableStateOf(value = false) }
    val templateName = remember { mutableStateOf(value = "") }
    val timePickerState = rememberTimePickerState(
        initialHour = state.notificationTime.hour,
        initialMinute = state.notificationTime.minute,
    )
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = state.taskDate
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli(),
    )

    if (showDatePicker.value) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker.value = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            state.taskDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        }
                        showDatePicker.value = false
                    },
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker.value = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker.value) {
        TimePickerDialog(
            onCancel = { showTimePicker.value = false },
            onConfirm = {
                state.notificationTime = LocalTime.of(
                    timePickerState.hour,
                    timePickerState.minute,
                )
                showTimePicker.value = false
            },
        ) {
            TimePicker(state = timePickerState)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        AddTaskEditorForm(
            innerPadding = innerPadding,
            state = state,
            isEditing = isEditing,
            editingTaskId = editingTask?.id,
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
            onBack = onBack,
            onManageCategories = onManageCategories,
            onAddAttachment = onAddAttachment,
            onDeleteAttachment = onDeleteAttachment,
            onPickTime = { showTimePicker.value = true },
            onPickOtherDate = { showDatePicker.value = true },
            onSaveTemplateClick = {
                templateName.value = state.taskItem.trim()
                showSaveTemplateDialog.value = true
            },
        ) {
            val form = state.buildFormOrNull(
                places = places,
                preferences = preferences,
                editingTask = editingTask,
            ) ?: return@AddTaskEditorForm
            onSaveTask(form)
        }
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

@Composable
private fun AddTaskEditorForm(
    innerPadding: PaddingValues,
    state: AddTaskEditorState,
    isEditing: Boolean,
    editingTaskId: Long?,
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
    onBack: () -> Unit,
    onManageCategories: () -> Unit,
    onAddAttachment: (Uri, String?, String?) -> Unit,
    onDeleteAttachment: (Long) -> Unit,
    onPickTime: () -> Unit,
    onPickOtherDate: () -> Unit,
    onSaveTemplateClick: () -> Unit,
    onSaveTask: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val simpleMode = preferences.simpleMode
    var showAdvanced by rememberSaveable(editingTaskId, simpleMode) {
        mutableStateOf(!simpleMode)
    }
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
        if (showAdvanced && !isEditing && templates.isNotEmpty()) {
            AddTaskTemplateRow(
                templates = templates,
            ) { template ->
                state.applyTemplate(template, categories, defaultCategoryId)
            }
        }
        if (!simpleMode || showAdvanced || isEditing || (state.itemKind != LifeItemKind.TASK)) {
            AddTaskKindSection(state = state, isEditing = isEditing)
        }
        AddTaskTitleFields(state = state)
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
            AddTaskNotificationSection(state = state, onPickTime = onPickTime)
            if (showAdvanced) AddTaskRepeatSection(state = state)
        }
        TextButton(
            onClick = { showAdvanced = !showAdvanced },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        ) {
            Text(
                stringResource(
                    if (showAdvanced) {
                        R.string.add_task_fewer_options
                    } else {
                        R.string.add_task_more_options
                    },
                ),
            )
        }
        if (showAdvanced) {
            if ((state.itemKind != LifeItemKind.NOTE) && (state.itemKind != LifeItemKind.REMINDER)) {
                AddTaskEffortSection(state = state)
            }
            if (
                (state.itemKind != LifeItemKind.HABIT) &&
                (state.itemKind != LifeItemKind.NOTE) &&
                (state.itemKind != LifeItemKind.REMINDER)
            ) {
                AddTaskSubtasksSection(state = state)
            }
            AddTaskLinkSection(
                state = state,
                people = people,
                assets = assets,
                sharedLists = sharedLists,
            )
            if ((state.itemKind == LifeItemKind.TASK) || (state.itemKind == LifeItemKind.EVENT)) {
                AddTaskPlanningSection(
                    state = state,
                    projects = projects,
                    linkableTasks = linkableTasks,
                    editingTaskId = editingTaskId,
                )
            }
            AddTaskStarRow(
                isStarred = state.isStarred,
            ) { state.isStarred = !state.isStarred }
            if (isEditing) {
                AddTaskAttachmentsSection(
                    attachments = attachments,
                    onAddAttachment = onAddAttachment,
                    onDeleteAttachment = onDeleteAttachment,
                )
            }
            TextButton(
                onClick = onSaveTemplateClick,
                enabled = state.taskItem.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                Text(stringResource(R.string.template_save))
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.cancel))
            }
            Button(
                onClick = onSaveTask,
                modifier = Modifier.weight(1f),
                enabled = state.canSave(places, preferences),
            ) {
                Text(stringResource(if (isEditing) R.string.save else R.string.add))
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
