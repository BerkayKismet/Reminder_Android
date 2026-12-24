package com.example.lifeos.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.LifeReviewComposer
import com.example.lifeos.domain.LifeReviewItem
import com.example.lifeos.domain.SavedViewRules
import com.example.lifeos.domain.ShareCaptureInput
import com.example.lifeos.domain.TaskTagRules
import com.example.lifeos.domain.TodayFocusRules
import com.example.lifeos.domain.DailyCapacityCalculator
import com.example.lifeos.domain.DayRecoveryPlanner
import com.example.lifeos.domain.WeeklyDistributionPlanner
import com.example.lifeos.domain.WeeklyInsight
import com.example.lifeos.domain.EditorDraftRules
import com.example.lifeos.domain.eventSpans
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.HealthHabitContext
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.SavedView
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskEditorDraft
import com.example.lifeos.domain.model.TaskStats
import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.domain.model.TodayHub
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.AttachmentRepository
import com.example.lifeos.domain.repository.EditorDraftRepository
import com.example.lifeos.domain.repository.LifeReviewProgressRepository
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.SavedViewRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.TodayFocusRepository
import com.example.lifeos.domain.repository.TaskTemplateRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.usecase.DecisionNoteConflict
import com.example.lifeos.domain.scheduleZone
import com.example.lifeos.domain.usecase.PlanTaskWorkUseCase
import com.example.lifeos.domain.usecase.WeeklyGoalPlanningUseCase
import com.example.lifeos.domain.usecase.SaveDecisionNoteUseCase
import com.example.lifeos.domain.usecase.DeleteTaskUseCase
import com.example.lifeos.domain.usecase.EnsureRepeatingTasksUseCase
import com.example.lifeos.domain.usecase.GetHealthHabitContextUseCase
import com.example.lifeos.domain.usecase.GetTaskStatsUseCase
import com.example.lifeos.domain.usecase.GetTodayHubUseCase
import com.example.lifeos.domain.usecase.InboxTaskPlacement
import com.example.lifeos.domain.usecase.ProcessInboxTaskUseCase
import com.example.lifeos.domain.usecase.GetWeeklyInsightUseCase
import com.example.lifeos.domain.usecase.MergeTaskTagsUseCase
import com.example.lifeos.notification.AlarmScheduleResult
import dagger.hilt.android.lifecycle.HiltViewModel
import com.example.lifeos.domain.repository.WeeklyDistributionRepository
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TaskViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val projectRepository: ProjectRepository,
    private val ensureRepeatingTasks: EnsureRepeatingTasksUseCase,
    private val getTaskStatsUseCase: GetTaskStatsUseCase,
    private val getTodayHubUseCase: GetTodayHubUseCase,
    private val todayFocusRepository: TodayFocusRepository,
    private val getWeeklyInsightUseCase: GetWeeklyInsightUseCase,
    private val attachmentRepository: AttachmentRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    taskTemplateRepository: TaskTemplateRepository,
    private val sessionRefresh: SessionRefresh,
    private val getHealthHabitContextUseCase: GetHealthHabitContextUseCase,
    private val schedule: TaskScheduleSync,
    private val taskWrites: TaskWrites,
    private val processInboxTask: ProcessInboxTaskUseCase,
    private val planTaskWork: PlanTaskWorkUseCase,
    private val saveDecisionNote: SaveDecisionNoteUseCase,
    private val deleteTaskUseCase: DeleteTaskUseCase,
    private val mergeTaskTagsUseCase: MergeTaskTagsUseCase,
    private val editorDraftRepository: EditorDraftRepository,
    private val lifeReviewProgressRepository: LifeReviewProgressRepository,
    private val weeklyGoalPlanning: WeeklyGoalPlanningUseCase,
    private val savedViewRepository: SavedViewRepository,
    private val weeklyDistributionRepository: WeeklyDistributionRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val reminderTaskId = savedStateHandle.getStateFlow<Long?>("reminderTaskId", null)
    val reminderStatus = reminderTaskId.flatMapLatest { id ->
        flow {
            val task = id?.let { taskRepository.getTaskById(it) }
            emit(id to null)
            if (task != null) emitAll(schedule.observeReminder(task).map { id to it })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _reminderError = MutableStateFlow<AlarmScheduleResult?>(null)
    val reminderError: StateFlow<AlarmScheduleResult?> = _reminderError
    private val _reminderSaving = MutableStateFlow(false)
    val reminderSaving: StateFlow<Boolean> = _reminderSaving

    private fun setReminder(millis: Long) {
        val id = reminderTaskId.value ?: return
        if (!_reminderSaving.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                val task = taskRepository.getTaskById(id)
                val result = if (task == null) {
                    AlarmScheduleResult.Skipped
                } else {
                    schedule.scheduleOneTimeReminder(task, millis)
                }
                if (reminderTaskId.value == id) {
                    _reminderError.value = result.takeUnless { it == AlarmScheduleResult.Scheduled }
                }
            } finally {
                _reminderSaving.value = false
            }
        }
    }

    private fun setReminderDialog(taskId: Long?) {
        _reminderError.value = null
        savedStateHandle["reminderTaskId"] = taskId
    }

    private data class UiControls(
        val selectedCategoryFilter: Set<Long> = emptySet(),
        val selectedTagFilter: Set<String> = emptySet(),
        val showStarredOnly: Boolean = false,
        val showArchivedOnly: Boolean = false,
        val sortOrder: TaskSortOrder = TaskSortOrder.DEFAULT,
        val hideCompleted: Boolean = false,
        val placeKeyFilter: String? = null,
        val maxEstimatedMinutesFilter: Int? = null,
        val activeSavedViewId: String? = null,
        val searchQuery: String = "",
        val selectedProjectFilter: Long? = null,
        val gtdStatusFilter: GtdStatus? = null,
        val lifeReview: LifeReviewState = LifeReviewState(),
        val pendingBlockedCompletion: Pair<Task, List<Task>>? = null,
        val itemKindFilter: LifeItemKind? = null,
        val homeTab: HomeTab = HomeTab.TODAY,
        val selectionMode: Boolean = false,
        val selectedTaskIds: Set<Long> = emptySet(),
        val stats: TaskStats = TaskStats(),
        val weeklyInsight: WeeklyInsight = WeeklyInsight(
            completedCount = 0,
            openCount = 0,
            overdueCount = 0,
            habitStreakDays = 0,
        ),
        val pendingOpenToday: Boolean = false,
        val pendingOpenJournal: Boolean = false,
        val pendingOpenFocusTaskId: Long? = null,
        val userMessage: TaskUserMessage? = null,
        val weeklyDistribution: WeeklyDistributionState? = null,
        val dayRecovery: DayRecoveryState? = null,
        val inboxWrite: InboxWriteState = InboxWriteState(),
        val planDailyCapacityMinutes: Int = DailyCapacityCalculator.DEFAULT_AVAILABLE_MINUTES,
    )

    private val plan = TaskPlanState(taskRepository, viewModelScope, LocalDate.now())
    private val controls = MutableStateFlow(
        UiControls(
            planDailyCapacityMinutes = savedStateHandle["planDailyCapacityMinutes"]
                ?: DailyCapacityCalculator.DEFAULT_AVAILABLE_MINUTES,
        ),
    )
    private val editor = MutableStateFlow(TaskEditorState())
    val editorState: StateFlow<TaskEditorState> = editor
        .flatMapLatest { state ->
            val taskId = state.editingTask?.id ?: return@flatMapLatest flowOf(state)
            attachmentRepository.observeForTask(taskId)
                .map { state.copy(attachmentsForEditingTask = it) }
                .onStart { emit(state) }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, TaskEditorState())
    private val agendaAnchorDate = MutableStateFlow(LocalDate.now())
    private val healthHabitContext = MutableStateFlow(HealthHabitContext())

    private var lastNotificationsGranted: Boolean? = null
    private var lastExactAlarmsAllowed: Boolean? = null

    private data class DatedTodayHub(
        val date: LocalDate,
        val hub: TodayHub,
        val pinnedIds: List<Long>,
    )

    private val todayHub = agendaAnchorDate.flatMapLatest { today ->
        combine(getTodayHubUseCase.observe(today), todayFocusRepository.observePinnedIds(today)) { hub, pins ->
            DatedTodayHub(today, hub, pins)
        }
    }

    private data class TaskFeed(
        val lists: TaskPlanLists,
        val hub: TodayHub,
        val focus: TodayFocusState,
        val templates: List<TaskTemplate>,
        val activeTasks: List<Task>,
        val preferences: UserPreferences,
        val savedViews: List<SavedView>,
    )

    private val taskFeed = combine(
        plan.observeLists(agendaAnchorDate),
        todayHub,
        combine(
            taskTemplateRepository.templatesFlow,
            savedViewRepository.viewsFlow,
        ) { templates, views -> templates to views },
        taskRepository.observeActiveTasks(),
        userPreferencesRepository.preferencesFlow,
    ) { lists, today, templatesAndViews, activeTasks, preferences ->
        val openPrerequisites = TodayFocusRules.openPrerequisites(
            today.hub.todayTasks + today.hub.overdueTasks,
            activeTasks,
        )
        TaskFeed(
            lists = lists,
            hub = today.hub,
            focus = TodayFocusState(
                date = today.date,
                eligibleTasks = TodayFocusRules.eligibleTasks(today.hub.todayTasks, openPrerequisites),
                pinnedIds = today.pinnedIds,
                openPrerequisites = openPrerequisites,
            ),
            templates = templatesAndViews.first,
            activeTasks = activeTasks,
            preferences = preferences,
            savedViews = templatesAndViews.second,
        )
    }

    val uiState: StateFlow<TaskUiState> = combine(
        controls,
        taskFeed,
        healthHabitContext,
        plan.state,
        editorDraftRepository.taskDraft,
    ) { ctrl, feed, health, planState, taskDraft ->
        ctrl.toUiState(
            lists = feed.lists,
            plan = planState,
            todayHub = feed.hub,
            todayFocus = feed.focus,
            activeTasks = feed.activeTasks,
            preferences = feed.preferences,
            templates = feed.templates,
            savedViews = feed.savedViews,
            healthHabitContext = health,
            pendingTaskDraft = taskDraft?.takeIf(EditorDraftRules::isMeaningfulTaskDraft),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TaskUiState(),
    )

    init {
        viewModelScope.launch {
            sessionRefresh.requests.collect { kind ->
                when (kind) {
                    SessionRefreshKind.TASKS -> {
                        refreshAgendaAnchor()
                        plan.refreshDates()
                        refreshWidget()
                        refreshStats()
                        syncGeofences()
                    }
                    SessionRefreshKind.HEALTH -> refreshHealthHabitContext()
                    SessionRefreshKind.AGENDA -> Unit
                }
            }
        }
        plan.refreshDates()
        refreshStats()
        refreshHealthHabitContext()
        viewModelScope.launch {
            runCatching { deleteTaskUseCase.purgeExpired() }
        }
    }

    private fun UiControls.toUiState(
        lists: TaskPlanLists,
        plan: TaskPlanUiState,
        todayHub: TodayHub,
        todayFocus: TodayFocusState,
        activeTasks: List<Task>,
        preferences: UserPreferences,
        templates: List<TaskTemplate>,
        savedViews: List<SavedView>,
        healthHabitContext: HealthHabitContext,
        pendingTaskDraft: TaskEditorDraft? = null,
    ): TaskUiState = TaskUiState(
        selectedDate = lists.selectedDate,
        tasksForSelectedDate = lists.tasksForDate.filter {
            it.kind != LifeItemKind.EVENT || it.eventSpans(lists.selectedDate)
        } + activeTasks.filter {
            it.date != lists.selectedDate && it.eventSpans(lists.selectedDate)
        },
        upcomingTasks = lists.upcoming,
        overdueTasks = lists.overdue,
        activeTasks = activeTasks,
        taskDates = plan.taskDates,
        eventDates = plan.eventDates,
        selectedCategoryFilter = selectedCategoryFilter,
        selectedTagFilter = selectedTagFilter,
        availableTags = TaskTagRules.catalog(activeTasks),
        selectedProjectFilter = selectedProjectFilter,
        gtdStatusFilter = gtdStatusFilter,
        showStarredOnly = showStarredOnly,
        showArchivedOnly = showArchivedOnly,
        sortOrder = sortOrder,
        hideCompleted = hideCompleted,
        placeKeyFilter = placeKeyFilter,
        maxEstimatedMinutesFilter = maxEstimatedMinutesFilter,
        savedViews = savedViews,
        activeSavedViewId = activeSavedViewId,
        searchQuery = searchQuery,
        lifeReview = lifeReview,
        pendingBlockedCompletion = pendingBlockedCompletion,
        itemKindFilter = itemKindFilter,
        homeTab = homeTab,
        planPane = plan.pane,
        todayHub = todayHub,
        todayFocus = todayFocus,
        selectionMode = selectionMode,
        selectedTaskIds = selectedTaskIds,
        preferences = preferences,
        templates = templates,
        stats = stats,
        weeklyInsight = weeklyInsight,
        pendingOpenToday = pendingOpenToday,
        pendingOpenJournal = pendingOpenJournal,
        pendingOpenFocusTaskId = pendingOpenFocusTaskId,
        healthHabitContext = healthHabitContext,
        pendingTaskDraft = pendingTaskDraft,
        userMessage = userMessage,
        weeklyDistribution = weeklyDistribution,
        dayRecovery = dayRecovery,
        inboxWrite = inboxWrite,
        planDailyCapacityMinutes = planDailyCapacityMinutes,
    )

    suspend fun saveVoiceNote(taskId: Long, displayName: String, bytes: ByteArray): Boolean =
        taskWrites.saveVoiceNote(taskId, displayName, bytes)

    fun onAction(action: TaskUserAction) {
        when (action) {
            TaskUserAction.UserMessageShown -> {
                controls.update { it.copy(userMessage = null) }
            }
            TaskUserAction.AppResumed -> onAppResumed()
            is TaskUserAction.SaveTodayFocus -> saveTodayFocus(action)
            is TaskUserAction.SplitTaskWork -> launchTaskPlanning(action.onResult) {
                planTaskWork.split(
                    action.taskId, action.start, action.count, action.estimatedMinutes, LocalDate.now(),
                ).takeIf { it.isNotEmpty() }?.let {
                    TaskWriteOutcome(reloadDates = true, refreshStats = true, refreshWidget = true)
                }
            }
            is TaskUserAction.MutePlanningSuggestion -> launchTaskPlanning(action.onResult) {
                if (planTaskWork.mute(action.taskId, action.suggestion)) TaskWriteOutcome() else null
            }
            is TaskUserAction.ApplyAlternateTaskTime -> launchTaskPlanning(action.onResult) {
                val now = LocalDateTime.now(action.task.scheduleZone())
                val availability = userPreferencesRepository.preferencesFlow.first().workAvailability
                val move = planTaskWork.applyAlternateSlot(action.task.id, action.slot, now, availability)
                    ?: return@launchTaskPlanning null
                try {
                    taskWrites.planBlockMoved(move)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    TaskWriteOutcome(
                        message = TaskUserMessage.TaskUpdatedAlarmSyncFailed,
                        reloadDates = true,
                        refreshStats = true,
                        refreshWidget = true,
                        syncGeofences = true,
                    )
                }
            }
            is TaskUserAction.NotificationCapabilityChanged -> onNotificationCapabilityChanged(
                notificationsGranted = action.notificationsGranted,
                exactAlarmsAllowed = action.exactAlarmsAllowed,
            )
            is TaskUserAction.OpenTaskFromNotification -> openTaskFromNotification(action.taskId)
            is TaskUserAction.OpenReminder -> setReminderDialog(action.taskId)
            is TaskUserAction.SetReminder -> setReminder(action.timeMillis)
            TaskUserAction.CloseReminder -> setReminderDialog(null)
            is TaskUserAction.MonthChanged -> plan.showMonth(action.yearMonth)
            is TaskUserAction.SelectDate -> selectDate(action.date)
            is TaskUserAction.SetHomeTab -> setHomeTab(action.tab)
            is TaskUserAction.SetPlanPane -> plan.selectPane(action.pane)
            is TaskUserAction.SearchQueryChanged -> onSearchQueryChanged(action.query)
            TaskUserAction.ClearNarrowingFilters -> clearNarrowingFilters()
            TaskUserAction.OpenLifeReview -> openLifeReview()
            TaskUserAction.CloseLifeReview -> updateLifeReview {
                if (busy) this else copy(review = null, saveFailed = false, sessionGoalId = null)
            }
            is TaskUserAction.OpenGoalSession -> updateLifeReview {
                if (busy) this else copy(sessionGoalId = action.goalId, sessionSaveFailed = false)
            }
            TaskUserAction.CloseGoalSession -> updateLifeReview {
                if (busy) this else copy(sessionGoalId = null, sessionSaveFailed = false)
            }
            is TaskUserAction.ScheduleGoalSession -> scheduleGoalSession(action.start)
            TaskUserAction.StartLifeReviewQueue -> updateLifeReview { copy(isReviewing = true) }
            TaskUserAction.ShowLifeReviewReport -> updateLifeReview { copy(isReviewing = false) }
            TaskUserAction.EditLifeReviewItem -> editLifeReviewItem()
            is TaskUserAction.AdvanceLifeReview -> advanceLifeReview(action.key)
            TaskUserAction.FinishLifeReview -> advanceLifeReview(key = null)
            is TaskUserAction.ToggleCategoryFilter -> toggleCategoryFilter(action.categoryId)
            TaskUserAction.ClearCategoryFilter -> clearCategoryFilter()
            is TaskUserAction.ToggleTagFilter -> toggleTagFilter(action.tag)
            TaskUserAction.ClearTagFilter -> clearTagFilter()
            is TaskUserAction.MergeTags -> mergeTags(action.from, action.into)
            is TaskUserAction.SetProjectFilter -> controls.update {
                it.copy(
                    selectedProjectFilter = action.projectId,
                    activeSavedViewId = null,
                )
            }
            is TaskUserAction.SetGtdStatusFilter -> controls.update {
                it.copy(
                    gtdStatusFilter = action.status,
                    activeSavedViewId = null,
                )
            }
            TaskUserAction.ToggleStarredFilter -> toggleStarredFilter()
            TaskUserAction.ToggleArchivedFilter -> toggleArchivedFilter()
            is TaskUserAction.SetSortOrder -> setSortOrder(action.order)
            TaskUserAction.ToggleHideCompleted -> toggleHideCompleted()
            is TaskUserAction.SetItemKindFilter -> setItemKindFilter(action.kind)
            is TaskUserAction.SetPlaceKeyFilter -> setPlaceKeyFilter(action.placeKey)
            is TaskUserAction.SetMaxEstimatedMinutesFilter ->
                setMaxEstimatedMinutesFilter(action.minutes)
            is TaskUserAction.SaveCurrentView -> saveCurrentView(action.name)
            is TaskUserAction.ApplySavedView -> applySavedView(action.view)
            is TaskUserAction.DeleteSavedView -> deleteSavedView(action.viewId)
            TaskUserAction.ClearSavedViewSelection -> controls.update {
                it.copy(activeSavedViewId = null)
            }
            is TaskUserAction.SaveDecisionNote -> saveDecisionNoteFromEditor(action)
            TaskUserAction.ShowTaskEditor -> showTaskEditor()
            is TaskUserAction.ShowProjectWaitingEditor -> viewModelScope.launch {
                openProjectTaskEditor(action.project, GtdStatus.WAITING)
            }
            is TaskUserAction.CaptureIncomingShare -> captureIncomingShare(action.input)
            is TaskUserAction.ExpandQuickAdd -> showTaskEditor(action.draft)
            is TaskUserAction.ShowTaskEditorForKind -> showTaskEditorForKind(action.kind)
            is TaskUserAction.ShowEditTaskDialog -> showEditTaskDialog(action.task)
            TaskUserAction.HideTaskEditor -> hideTaskEditor()
            is TaskUserAction.SaveTaskDraft -> saveTaskDraft(action.draft)
            TaskUserAction.DiscardTaskDraft -> discardTaskDraft()
            TaskUserAction.ResumeTaskDraft -> resumeTaskDraft()
            is TaskUserAction.ToggleHabitCompletion -> launchWrite {
                taskWrites.toggleHabit(action.habitId, agendaAnchorDate.value)
            }
            is TaskUserAction.SetHabitPause -> launchTaskPlanning(action.onResult) {
                taskWrites.setHabitPause(action.habitId, action.pause)
            }
            is TaskUserAction.EditHabitAmount -> launchWrite {
                val outcome = try {
                    taskWrites.editHabitAmount(action.habitId, action.date, action.edit)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    action.onResult(false)
                    return@launchWrite TaskWriteOutcome()
                }
                action.onResult(true)
                outcome
            }
            is TaskUserAction.PromoteNoteToTask -> launchWrite {
                taskWrites.promoteNote(action.noteId, agendaAnchorDate.value)
            }
            is TaskUserAction.ApplyRoutine -> launchWrite {
                taskWrites.applyRoutine(
                    slot = action.slot,
                    date = agendaAnchorDate.value,
                    fallbackCategoryId = uiState.value.preferences.defaultCategoryId,
                )
            }
            is TaskUserAction.AddTask -> launchWrite {
                val staged = editor.value.shareCaptureDraft?.stagedAttachments.orEmpty()
                taskWrites.add(
                    form = action.form,
                    date = action.form.date,
                    stagedAttachments = staged,
                ).also {
                    if (it.closeEditor) editorDraftRepository.clearTaskDraft()
                }
            }
            is TaskUserAction.UpdateTask -> {
                val existing = editor.value.editingTask ?: return
                launchWrite {
                    taskWrites.update(action.form, existing).also {
                        if (it.closeEditor) editorDraftRepository.clearTaskDraft()
                    }
                }
            }
            is TaskUserAction.SaveTaskTemplate -> launchWrite {
                taskWrites.saveTemplate(action.name, action.form)
            }
            is TaskUserAction.QuickAddTask -> launchWrite {
                taskWrites.quickAdd(
                    title = action.title,
                    date = action.date,
                    notificationTime = action.notificationTime,
                    selectedDate = plan.selectedDate,
                    ignoredCueKinds = action.ignoredCueKinds,
                )
            }
            is TaskUserAction.ConfirmMultilineAdd -> launchWrite {
                taskWrites.multilineAdd(
                    lines = action.lines,
                    mode = action.mode,
                    date = action.date,
                    notificationTime = action.notificationTime,
                    selectedDate = plan.selectedDate,
                )
            }
            is TaskUserAction.ApplyAssistantTemplate -> launchWrite {
                taskWrites.applyAssistantTemplate(action.templateId, plan.selectedDate)
            }
            TaskUserAction.RequestTodayBrief -> requestTodayBrief()
            TaskUserAction.RequestOpenJournal -> requestOpenJournal()
            TaskUserAction.RequestOpenFocus -> requestOpenFocus()
            TaskUserAction.ConsumeOpenToday -> {
                controls.update { it.copy(pendingOpenToday = false) }
            }
            TaskUserAction.ConsumeOpenJournal -> {
                controls.update { it.copy(pendingOpenJournal = false) }
            }
            TaskUserAction.ConsumeOpenFocus -> {
                controls.update { it.copy(pendingOpenFocusTaskId = null) }
            }
            is TaskUserAction.MoveProjectTask -> launchWrite {
                taskWrites.moveProjectTask(action.projectId, action.taskId, action.column, action.resolveResponse)
            }
            is TaskUserAction.UpdateTaskCompletion -> launchWrite {
                taskWrites.updateCompletion(
                    taskId = action.taskId,
                    isCompleted = action.isCompleted,
                    forceBlocked = action.forceBlocked,
                    completedBy = action.completedBy,
                )
            }
            is TaskUserAction.LogFocusMinutes -> launchWrite {
                taskWrites.logFocusMinutes(action.taskId, action.minutes)
            }
            TaskUserAction.CancelBlockedCompletion -> controls.update {
                it.copy(pendingBlockedCompletion = null)
            }
            TaskUserAction.ConfirmBlockedCompletion -> {
                val pending = controls.value.pendingBlockedCompletion
                controls.update { it.copy(pendingBlockedCompletion = null) }
                pending?.let { [task, _] ->
                    launchWrite {
                        taskWrites.updateCompletion(
                            taskId = task.id,
                            isCompleted = true,
                            forceBlocked = true,
                        )
                    }
                }
            }
            is TaskUserAction.ToggleTaskStarred -> launchWrite {
                taskWrites.toggleStarred(action.taskId)
            }
            is TaskUserAction.ReorderTasks -> launchWrite {
                taskWrites.reorder(action.orderedIds)
            }
            is TaskUserAction.UpdateSubTaskCompletion -> launchWrite {
                taskWrites.updateSubTask(
                    taskId = action.taskId,
                    subTaskId = action.subTaskId,
                    isCompleted = action.isCompleted,
                )
            }
            is TaskUserAction.DeleteTask -> launchWrite { taskWrites.delete(action.task) }
            is TaskUserAction.SkipOccurrence -> launchWrite {
                taskWrites.skipOccurrence(action.task)
            }
            is TaskUserAction.DeleteTaskCompletely -> launchWrite {
                taskWrites.deleteCompletely(action.task)
            }
            TaskUserAction.UndoDelete -> launchWrite { taskWrites.undo() }
            TaskUserAction.DiscardUndoDelete -> taskWrites.discardUndo()
            is TaskUserAction.CopyTaskToDate -> launchWrite {
                taskWrites.copyToDate(action.taskId, action.targetDate)
            }
            is TaskUserAction.ProcessInboxTask -> processInbox(action)
            TaskUserAction.ResetInboxWrite -> controls.update {
                if (it.inboxWrite.saving) it else it.copy(inboxWrite = InboxWriteState())
            }
            is TaskUserAction.RescheduleTask -> launchWrite {
                taskWrites.reschedule(action.taskId, action.targetDate)
            }
            is TaskUserAction.MovePlanBlock -> launchWrite {
                taskWrites.movePlanBlock(action.taskId, action.date, action.time, action.expectedTask)
            }
            is TaskUserAction.UndoPlanBlockMove -> launchWrite {
                taskWrites.undoPlanBlockMove(action.move)
            }
            is TaskUserAction.MovePreparationToEvening -> launchWrite {
                taskWrites.movePreparationToEvening(action.task)
            }
            is TaskUserAction.RescheduleTaskThisEvening -> launchWrite {
                taskWrites.rescheduleThisEvening(action.taskId)
            }
            is TaskUserAction.SetWorkWindows -> viewModelScope.launch {
                val saved = try {
                    userPreferencesRepository.setWorkWindows(action.day, action.windows)
                    true
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    false
                }
                action.onResult(saved)
            }
            is TaskUserAction.SetPlanDailyCapacity -> {
                if (action.minutes in 0..DailyCapacityCalculator.MAX_AVAILABLE_MINUTES) {
                    savedStateHandle["planDailyCapacityMinutes"] = action.minutes
                    controls.update { it.copy(planDailyCapacityMinutes = action.minutes) }
                }
            }
            TaskUserAction.OpenWeeklyDistribution -> controls.update {
                it.copy(weeklyDistribution = it.weeklyDistribution ?: WeeklyDistributionState())
            }
            TaskUserAction.CloseWeeklyDistribution -> controls.update {
                if (it.weeklyDistribution?.busy == true) it else it.copy(weeklyDistribution = null)
            }
            TaskUserAction.EditWeeklyDistribution -> controls.update {
                if (it.weeklyDistribution?.busy == false) {
                    it.copy(weeklyDistribution = WeeklyDistributionState())
                } else it
            }
            is TaskUserAction.PreviewWeeklyDistribution -> previewWeeklyDistribution(action.selectedIds)
            TaskUserAction.ApplyWeeklyDistribution -> applyWeeklyDistribution()
            is TaskUserAction.OpenDayRecovery -> {
                if (controls.value.dayRecovery == null && action.date >= LocalDate.now()) {
                    setDayRecovery(DayRecoveryState(action.date))
                    refreshDayRecovery()
                }
            }
            TaskUserAction.CloseDayRecovery -> controls.update {
                if (it.dayRecovery?.busy == true) it else it.copy(dayRecovery = null)
            }
            is TaskUserAction.ToggleDayRecoveryTask -> toggleDayRecoveryTask(action.taskId)
            TaskUserAction.RefreshDayRecovery -> refreshDayRecovery()
            TaskUserAction.ApplyDayRecovery -> applyDayRecovery()
            TaskUserAction.RescheduleOverdueToToday -> launchWrite {
                val today = agendaAnchorDate.value
                taskWrites.rescheduleMany(
                    ids = uiState.value.todayHub.overdueTasks.map { (id) -> id },
                    targetDate = today,
                )
            }
            TaskUserAction.RescheduleOverdueToTomorrow -> launchWrite {
                val tomorrow = agendaAnchorDate.value.plusDays(1)
                taskWrites.rescheduleMany(
                    ids = uiState.value.todayHub.overdueTasks.map { (id) -> id },
                    targetDate = tomorrow,
                )
            }
            TaskUserAction.RescheduleSelectedToToday -> launchWrite {
                taskWrites.rescheduleMany(
                    ids = controls.value.selectedTaskIds,
                    targetDate = agendaAnchorDate.value,
                )
            }
            TaskUserAction.RescheduleSelectedToTomorrow -> launchWrite {
                taskWrites.rescheduleMany(
                    ids = controls.value.selectedTaskIds,
                    targetDate = agendaAnchorDate.value.plusDays(1),
                )
            }
            TaskUserAction.RescheduleSelectedToThisEvening -> launchWrite {
                taskWrites.rescheduleManyThisEvening(controls.value.selectedTaskIds)
            }
            is TaskUserAction.MoveSelectedToDate -> launchWrite {
                taskWrites.rescheduleMany(
                    ids = controls.value.selectedTaskIds,
                    targetDate = action.targetDate,
                )
            }
            is TaskUserAction.MoveSelectedToCategory -> launchWrite {
                taskWrites.moveSelectedToCategory(
                    ids = controls.value.selectedTaskIds,
                    categoryId = action.categoryId,
                )
            }
            is TaskUserAction.MoveSelectedToProject -> launchWrite {
                taskWrites.moveSelectedToProject(
                    ids = controls.value.selectedTaskIds,
                    projectId = action.projectId,
                )
            }
            is TaskUserAction.EnterSelectionMode -> enterSelectionMode(action.taskId)
            TaskUserAction.ExitSelectionMode -> exitSelectionMode()
            is TaskUserAction.ToggleTaskSelection -> toggleTaskSelection(action.taskId)
            TaskUserAction.SelectAllVisibleTasks -> selectAllVisibleTasks()
            TaskUserAction.ClearTaskSelection -> clearTaskSelection()
            TaskUserAction.CompleteSelectedTasks -> launchWrite {
                taskWrites.completeSelected(controls.value.selectedTaskIds)
            }
            is TaskUserAction.SetNoteArchived -> launchWrite {
                taskWrites.setSelectedArchived(setOf(action.id), archived = action.archived)
            }
            TaskUserAction.ArchiveSelectedTasks -> launchWrite {
                taskWrites.setSelectedArchived(controls.value.selectedTaskIds, archived = true)
            }
            TaskUserAction.UnarchiveSelectedTasks -> launchWrite {
                taskWrites.setSelectedArchived(controls.value.selectedTaskIds, archived = false)
            }
            TaskUserAction.DeleteSelectedTasks -> launchWrite {
                val state = uiState.value
                taskWrites.deleteSelected(
                    ids = controls.value.selectedTaskIds,
                    knownTasks = state.tasksForSelectedDate +
                        state.upcomingTasks +
                        state.overdueTasks,
                )
            }
            is TaskUserAction.AddAttachmentFromUri -> launchWrite {
                taskWrites.addAttachment(action)
            }
            is TaskUserAction.DeleteAttachment -> launchWrite {
                taskWrites.deleteAttachment(action.attachmentId)
            }
        }
    }

    private fun setDayRecovery(state: DayRecoveryState?) {
        controls.update { it.copy(dayRecovery = state) }
    }

    private fun toggleDayRecoveryTask(id: Long) {
        val state = controls.value.dayRecovery ?: return
        val candidate = state.preview?.candidates?.firstOrNull { it.task.id == id } ?: return
        if (state.busy || candidate.pinned || candidate.prerequisites.isNotEmpty()) return
        val selected = if (id in state.selectedIds) state.selectedIds - id else state.selectedIds + id
        setDayRecovery(state.copy(selectedIds = selected))
    }

    private fun refreshDayRecovery() {
        val state = controls.value.dayRecovery ?: return
        if (state.busy) return
        setDayRecovery(state.copy(busy = true, failed = false))
        viewModelScope.launch {
            try {
                val tasks = taskRepository.getAllTasks()
                val pins = todayFocusRepository.observePinnedIds(state.date).first().toSet()
                val availability = userPreferencesRepository.preferencesFlow.first().workAvailability
                val capacity = controls.value.planDailyCapacityMinutes
                val preview = withContext(Dispatchers.Default) {
                    DayRecoveryPlanner.preview(tasks, state.date, state.selectedIds, pins, LocalDateTime.now(), capacity, availability)
                }
                setDayRecovery(state.copy(preview = preview, stale = false, failed = false))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                setDayRecovery(state.copy(failed = true))
            }
        }
    }

    private fun applyDayRecovery() {
        val currentControls = controls.value
        val state = currentControls.dayRecovery ?: return
        val preview = state.preview ?: return
        if (state.busy || state.stale || preview.placements.isEmpty() || preview.selectedIds != state.selectedIds) return
        if (preview.dailyCapacityMinutes != currentControls.planDailyCapacityMinutes) {
            setDayRecovery(state.copy(stale = true))
            return
        }
        setDayRecovery(state.copy(busy = true, failed = false))
        viewModelScope.launch {
            val updated = try {
                weeklyDistributionRepository.applyDayRecovery(preview)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                setDayRecovery(state.copy(failed = true))
                return@launch
            }
            if (updated == null) {
                setDayRecovery(state.copy(stale = true, failed = false))
            } else {
                setDayRecovery(null)
                applyWriteOutcome(taskWrites.dayRecoveryApplied(updated))
            }
        }
    }

    private fun previewWeeklyDistribution(ids: Set<Long>) {
        val state = controls.value.weeklyDistribution ?: return
        if (state.busy || ids.isEmpty()) return
        setWeeklyDistribution(WeeklyDistributionState(busy = true))
        viewModelScope.launch {
            try {
                val tasks = taskRepository.getAllTasks()
                val now = LocalDateTime.now()
                val stillEligible = tasks.count {
                    it.id in ids && WeeklyDistributionPlanner.canDistribute(it, now.toLocalDate())
                }
                if (stillEligible != ids.size) {
                    setWeeklyDistribution(WeeklyDistributionState(error = WeeklyDistributionState.Error.STALE))
                } else {
                    val preview = WeeklyDistributionPlanner.preview(
                        tasks, ids, now, controls.value.planDailyCapacityMinutes,
                        userPreferencesRepository.preferencesFlow.first().workAvailability,
                    )
                    setWeeklyDistribution(WeeklyDistributionState(preview = preview))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                setWeeklyDistribution(WeeklyDistributionState(error = WeeklyDistributionState.Error.RETRY))
            }
        }
    }

    private fun applyWeeklyDistribution() {
        val state = controls.value.weeklyDistribution ?: return
        val preview = state.preview ?: return
        if (state.busy || preview.placements.isEmpty()) return
        if (preview.dailyCapacityMinutes != controls.value.planDailyCapacityMinutes) {
            setWeeklyDistribution(WeeklyDistributionState(error = WeeklyDistributionState.Error.STALE))
            return
        }
        setWeeklyDistribution(state.copy(busy = true, error = null))
        viewModelScope.launch {
            val updated = try {
                weeklyDistributionRepository.apply(preview)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                setWeeklyDistribution(state.copy(error = WeeklyDistributionState.Error.RETRY))
                return@launch
            }
            if (updated == null) {
                setWeeklyDistribution(WeeklyDistributionState(error = WeeklyDistributionState.Error.STALE))
            } else {
                setWeeklyDistribution(null)
                applyWriteOutcome(taskWrites.weeklyDistributionApplied(updated))
            }
        }
    }

    private fun setWeeklyDistribution(state: WeeklyDistributionState?) {
        controls.update { it.copy(weeklyDistribution = state) }
    }

    private fun saveDecisionNoteFromEditor(action: TaskUserAction.SaveDecisionNote) {
        viewModelScope.launch {
            val result = try {
                saveDecisionNote(action.request, LocalDate.now(), uiState.value.preferences.defaultNotificationTime)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: DecisionNoteConflict) {
                action.onResult(DecisionNoteSaveStatus.CONFLICT)
                return@launch
            } catch (_: Exception) {
                action.onResult(DecisionNoteSaveStatus.FAILED)
                return@launch
            }

            val message = try {
                result.reviewToCancel?.let(schedule::cancel)
                result.reviewToSchedule?.let { review ->
                    schedule.cancel(review.id)
                    schedule.messageFor(listOf(schedule.schedule(review)), TaskUserMessage.TaskUpdated)
                }
            } catch (_: Exception) {
                TaskUserMessage.TaskUpdatedAlarmSyncFailed
            }
            applyWriteOutcome(
                TaskWriteOutcome(message = message, reloadDates = true, refreshWidget = true, refreshStats = true),
            )
            action.onResult(DecisionNoteSaveStatus.SAVED)
        }
    }

    private fun launchTaskPlanning(
        onResult: (Boolean) -> Unit,
        block: suspend () -> TaskWriteOutcome?,
    ) {
        viewModelScope.launch {
            val outcome = try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            outcome?.let(::applyWriteOutcome)
            onResult(outcome != null)
        }
    }

    private fun processInbox(action: TaskUserAction.ProcessInboxTask) {
        if (controls.value.inboxWrite.saving) return
        controls.update { it.copy(inboxWrite = InboxWriteState(saving = true)) }
        viewModelScope.launch {
            val saved = try {
                processInboxTask(action.task, action.title, action.description, action.placement)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                false
            }
            val result = if (saved) {
                InboxWriteState(savedTaskId = action.task.id)
            } else {
                InboxWriteState(failedTaskId = action.task.id)
            }
            controls.update { it.copy(inboxWrite = result) }
            if (saved) applyWriteOutcome(
                TaskWriteOutcome(
                    reloadDates = action.placement is InboxTaskPlacement.Plan,
                    refreshStats = true,
                    refreshWidget = true,
                ),
            )
        }
    }

    private fun launchWrite(block: suspend () -> TaskWriteOutcome) {
        viewModelScope.launch {
            applyWriteOutcome(block())
        }
    }

    private fun applyWriteOutcome(outcome: TaskWriteOutcome) {
        outcome.blockedCompletion?.let { pair ->
            controls.update { it.copy(pendingBlockedCompletion = pair) }
            return
        }
        if (outcome.forceManualSort) {
            controls.update { it.copy(sortOrder = TaskSortOrder.MANUAL) }
        }
        val retainIds = outcome.retainSelectionIds
        when {
            retainIds != null -> controls.update {
                it.copy(selectionMode = true, selectedTaskIds = retainIds)
            }
            outcome.exitSelection -> exitSelectionMode()
        }
        if (outcome.closeEditor) hideTaskEditor(resetPreferredKind = false)
        outcome.selectDate?.let(::selectDate)
        if (outcome.reloadDates) {
            plan.refreshDates()
        }
        if (outcome.refreshStats) refreshStats()
        if (outcome.refreshWidget) refreshWidget()
        if (outcome.syncGeofences) syncGeofences()
        outcome.message?.let(::showUserMessage)
    }

    private fun onAppResumed() {
        refreshAgendaAnchor()
        refreshStats()
        refreshWidget()
        syncDailyDigest()
        syncGeofences()
        refreshHealthHabitContext()
    }

    private fun selectDate(date: LocalDate) {
        plan.selectDate(date)
        controls.update {
            it.copy(
                homeTab = HomeTab.CALENDAR,
                selectionMode = false,
                selectedTaskIds = emptySet(),
            )
        }
        viewModelScope.launch {
            runCatching {
                val created = ensureRepeatingTasks(date)
                schedule.reschedule(created.filter { it.hasNotification && !it.isCompleted })
                if (created.isNotEmpty()) {
                    refreshWidget()
                    refreshStats()
                }
            }
            plan.refreshDates()
        }
    }

    private fun reschedulePendingNotifications() {
        viewModelScope.launch {
            runCatching { schedule.reschedulePending() }
        }
    }

    private fun onNotificationCapabilityChanged(
        notificationsGranted: Boolean,
        exactAlarmsAllowed: Boolean,
    ) {
        val previousNotifications = lastNotificationsGranted
        val previousExact = lastExactAlarmsAllowed
        lastNotificationsGranted = notificationsGranted
        lastExactAlarmsAllowed = exactAlarmsAllowed

        if (!notificationsGranted) return

        val firstCheck = previousNotifications == null
        val gainedNotifications = previousNotifications == false
        val gainedExact = (previousExact == false) && exactAlarmsAllowed
        if (firstCheck || gainedNotifications || gainedExact) {
            reschedulePendingNotifications()
            syncDailyDigest()
        }
    }

    private fun openTaskFromNotification(taskId: Long) {
        if (taskId <= 0L) return
        viewModelScope.launch {
            val task = taskRepository.getTaskById(taskId) ?: return@launch
            if (task.isInTrash) return@launch
            val taskDate = task.date
            if (taskDate != null) {
                runCatching {
                    val created = ensureRepeatingTasks(taskDate)
                    schedule.reschedule(created.filter { it.hasNotification && !it.isCompleted })
                    if (created.isNotEmpty()) {
                        refreshWidget()
                        refreshStats()
                    }
                }
                plan.selectDate(taskDate)
            }
            controls.update { it.copy(homeTab = HomeTab.CALENDAR) }
            editor.update {
                it.copy(
                    showTaskEditor = true,
                    editingTask = task,
                )
            }
        }
    }

    private fun setHomeTab(tab: HomeTab) {
        controls.update {
            it.copy(
                homeTab = tab,
                selectionMode = false,
                selectedTaskIds = emptySet(),
            )
        }
    }

    private fun onSearchQueryChanged(query: String) {
        controls.update { it.copy(searchQuery = query) }
    }

    /** T9: daraltan filtreleri tek hamlede kaldır; arama sorgusu kalır. */
    private fun clearNarrowingFilters() {
        controls.update {
            it.copy(
                selectedCategoryFilter = emptySet(),
                selectedTagFilter = emptySet(),
                selectedProjectFilter = null,
                gtdStatusFilter = null,
                showStarredOnly = false,
                showArchivedOnly = false,
                hideCompleted = false,
                placeKeyFilter = null,
                maxEstimatedMinutesFilter = null,
                itemKindFilter = null,
                activeSavedViewId = null,
            )
        }
    }

    private fun toggleCategoryFilter(categoryId: Long) {
        controls.update { state ->
            val next = if (state.selectedCategoryFilter.contains(categoryId)) {
                state.selectedCategoryFilter - categoryId
            } else {
                state.selectedCategoryFilter + categoryId
            }
            state.copy(
                selectedCategoryFilter = next,
                activeSavedViewId = null,
            )
        }
    }

    private fun clearCategoryFilter() {
        controls.update {
            it.copy(
                selectedCategoryFilter = emptySet(),
                activeSavedViewId = null,
            )
        }
    }

    private fun toggleTagFilter(tag: String) {
        val key = TaskTagRules.identityKey(tag)
        if (key.isEmpty()) return
        controls.update { state ->
            val existing = state.selectedTagFilter.find {
                TaskTagRules.identityKey(it) == key
            }
            val next = if (existing != null) {
                state.selectedTagFilter - existing
            } else {
                state.selectedTagFilter + (
                    TaskTagRules.normalizeDisplay(tag) ?: tag
                )
            }
            state.copy(
                selectedTagFilter = next,
                activeSavedViewId = null,
            )
        }
    }

    private fun clearTagFilter() {
        controls.update {
            it.copy(
                selectedTagFilter = emptySet(),
                activeSavedViewId = null,
            )
        }
    }

    private fun mergeTags(from: String, into: String) {
        viewModelScope.launch {
            val result = runCatching {
                mergeTaskTagsUseCase(from = from, into = into)
            }.getOrNull()
            if (result == null) {
                showUserMessage(TaskUserMessage.TagsMergeFailed)
                return@launch
            }
            controls.update { state ->
                val nextFilter = state.selectedTagFilter.map { tag ->
                    if (TaskTagRules.identityKey(tag) == TaskTagRules.identityKey(from)) {
                        result.into
                    } else {
                        tag
                    }
                }.let(TaskTagRules::normalizeList).toSet()
                state.copy(selectedTagFilter = nextFilter)
            }
            showUserMessage(
                TaskUserMessage.TagsMerged(
                    affectedCount = result.affectedCount,
                    into = result.into,
                ),
            )
        }
    }

    private fun toggleStarredFilter() {
        controls.update {
            it.copy(
                showStarredOnly = !it.showStarredOnly,
                activeSavedViewId = null,
            )
        }
    }

    private fun toggleArchivedFilter() {
        controls.update {
            it.copy(
                showArchivedOnly = !it.showArchivedOnly,
                activeSavedViewId = null,
            )
        }
    }

    private fun setSortOrder(order: TaskSortOrder) {
        controls.update { it.copy(sortOrder = order) }
    }

    private fun toggleHideCompleted() {
        controls.update {
            it.copy(
                hideCompleted = !it.hideCompleted,
                activeSavedViewId = null,
            )
        }
    }

    private fun setItemKindFilter(kind: LifeItemKind?) {
        controls.update {
            it.copy(
                itemKindFilter = kind,
                activeSavedViewId = null,
            )
        }
    }

    private fun setPlaceKeyFilter(placeKey: String?) {
        val normalized = SavedViewRules.normalizePlaceKey(placeKey)
        controls.update { state ->
            val next = if (
                SavedViewRules.normalizePlaceKey(state.placeKeyFilter) == normalized
            ) {
                null
            } else {
                normalized
            }
            state.copy(
                placeKeyFilter = next,
                activeSavedViewId = null,
            )
        }
    }

    private fun setMaxEstimatedMinutesFilter(minutes: Int?) {
        val normalized = SavedViewRules.normalizeMaxMinutes(minutes)
        controls.update { state ->
            val next = if (
                SavedViewRules.normalizeMaxMinutes(state.maxEstimatedMinutesFilter) ==
                normalized
            ) {
                null
            } else {
                normalized
            }
            state.copy(
                maxEstimatedMinutesFilter = next,
                activeSavedViewId = null,
            )
        }
    }

    private fun saveCurrentView(name: String) {
        viewModelScope.launch {
            val state = controls.value
            val view = SavedViewRules.capture(
                name = name,
                categoryIds = state.selectedCategoryFilter,
                tags = state.selectedTagFilter,
                projectId = state.selectedProjectFilter,
                gtdStatus = state.gtdStatusFilter,
                showStarredOnly = state.showStarredOnly,
                showArchivedOnly = state.showArchivedOnly,
                openOnly = state.hideCompleted,
                placeKey = state.placeKeyFilter,
                maxEstimatedMinutes = state.maxEstimatedMinutesFilter,
                itemKind = state.itemKindFilter,
            )
            if (view == null) {
                showUserMessage(TaskUserMessage.SavedViewSaveFailed)
                return@launch
            }
            val saved = runCatching {
                savedViewRepository.saveView(view)
                view
            }.getOrNull()
            if (saved == null) {
                showUserMessage(TaskUserMessage.SavedViewSaveFailed)
                return@launch
            }
            controls.update { it.copy(activeSavedViewId = saved.id) }
            showUserMessage(TaskUserMessage.SavedViewSaved)
        }
    }

    private fun applySavedView(view: SavedView) {
        controls.update {
            it.copy(
                selectedCategoryFilter = view.categoryIds,
                selectedTagFilter = view.tags,
                selectedProjectFilter = view.projectId,
                gtdStatusFilter = view.gtdStatus,
                showStarredOnly = view.showStarredOnly,
                showArchivedOnly = view.showArchivedOnly,
                hideCompleted = view.openOnly,
                placeKeyFilter = view.placeKey,
                maxEstimatedMinutesFilter = view.maxEstimatedMinutes,
                itemKindFilter = view.itemKind,
                activeSavedViewId = view.id,
            )
        }
    }

    private fun deleteSavedView(viewId: String) {
        viewModelScope.launch {
            runCatching { savedViewRepository.deleteView(viewId) }
                .onSuccess {
                    controls.update { state ->
                        state.copy(
                            activeSavedViewId = state.activeSavedViewId
                                ?.takeUnless { it == viewId },
                        )
                    }
                    showUserMessage(TaskUserMessage.SavedViewDeleted)
                }
                .onFailure {
                    showUserMessage(TaskUserMessage.SavedViewSaveFailed)
                }
        }
    }

    private fun openLifeReview() {
        if (controls.value.lifeReview.busy) return
        updateLifeReview { copy(busy = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                val now = LocalDateTime.now()
                val today = now.toLocalDate()
                val insight = getWeeklyInsightUseCase(today)
                val tasks = taskRepository.getAllTasks()
                val projects = projectRepository.getAllProjects()
                val review = LifeReviewComposer.compose(insight, tasks, projects, today)
                val goalPlans = weeklyGoalPlanning(
                    projects, tasks, now, userPreferencesRepository.preferencesFlow.first().workAvailability,
                )
                val reviewedKeys = lifeReviewProgressRepository.reviewedKeys()
                controls.update {
                    it.copy(
                        weeklyInsight = insight,
                        lifeReview = it.lifeReview.copy(
                            review = review,
                            reviewedKeys = reviewedKeys,
                            goalPlans = goalPlans,
                            isReviewing = it.lifeReview.isReviewing || reviewedKeys.isNotEmpty(),
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                showUserMessage(TaskUserMessage.LifeReviewLoadFailed)
            } finally {
                updateLifeReview { copy(busy = false) }
            }
        }
    }

    private fun scheduleGoalSession(start: LocalDateTime) {
        val state = controls.value.lifeReview
        val goalId = state.sessionGoalId ?: return
        if (state.busy) return
        updateLifeReview { copy(busy = true, sessionSaveFailed = false) }
        viewModelScope.launch {
            try {
                val availability = userPreferencesRepository.preferencesFlow.first().workAvailability
                val result = weeklyGoalPlanning.schedule(goalId, start, availability)
                updateLifeReview {
                    copy(
                        goalPlans = result.plans,
                        sessionGoalId = if (result.saved) null else goalId,
                        sessionSaveFailed = !result.saved,
                    )
                }
                if (result.saved) applyWriteOutcome(
                    TaskWriteOutcome(reloadDates = true, refreshStats = true, refreshWidget = true),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                updateLifeReview { copy(sessionSaveFailed = true) }
            } finally {
                updateLifeReview { copy(busy = false) }
            }
        }
    }

    private fun updateLifeReview(transform: LifeReviewState.() -> LifeReviewState) {
        controls.update { it.copy(lifeReview = it.lifeReview.transform()) }
    }

    private fun editLifeReviewItem() {
        val state = controls.value.lifeReview
        if (state.busy) return
        val item = state.review?.nextItem(state.reviewedKeys) ?: return
        updateLifeReview { copy(busy = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                when (item) {
                    is LifeReviewItem.ProjectWithoutNextStep ->
                        openProjectTaskEditor(item.project, GtdStatus.NEXT, fromReview = true)
                    is LifeReviewItem.RescheduledTask -> openEditTaskDialog(item.task, fromReview = true)
                }
                updateLifeReview { copy(review = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                updateLifeReview { copy(saveFailed = true) }
            } finally {
                updateLifeReview { copy(busy = false) }
            }
        }
    }

    private fun advanceLifeReview(key: String?) {
        val state = controls.value.lifeReview
        val review = state.review ?: return
        if (state.busy || review.nextItem(state.reviewedKeys)?.key != key) return
        updateLifeReview { copy(busy = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                if (key == null) {
                    lifeReviewProgressRepository.clear()
                    updateLifeReview { LifeReviewState() }
                } else {
                    lifeReviewProgressRepository.markReviewed(key)
                    updateLifeReview { copy(reviewedKeys = reviewedKeys + key) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                updateLifeReview { copy(saveFailed = true) }
            } finally {
                updateLifeReview { copy(busy = false) }
            }
        }
    }

    private fun requestTodayBrief() {
        controls.update {
            it.copy(
                homeTab = HomeTab.TODAY,
                selectionMode = false,
                selectedTaskIds = emptySet(),
                pendingOpenToday = true,
            )
        }
        val hub = uiState.value.todayHub
        showUserMessage(
            TaskUserMessage.TodayBrief(
                openTasks = hub.todayTasks.count { !it.isCompleted },
                habitsDue = hub.habits.count { it.needsCompletion },
                overdue = hub.overdueTasks.size,
                loadMinutes = hub.estimatedLoadMinutes,
            ),
        )
    }

    private fun requestOpenJournal() {
        controls.update {
            it.copy(
                homeTab = HomeTab.TODAY,
                pendingOpenToday = true,
                pendingOpenJournal = true,
            )
        }
    }

    private fun saveTodayFocus(action: TaskUserAction.SaveTodayFocus) {
        val focus = uiState.value.todayFocus ?: return
        if (action.date != focus.date || action.date != LocalDate.now()) return
        val eligibleIds = focus.eligibleTasks.mapTo(hashSetOf(), Task::id)
        viewModelScope.launch {
            try {
                todayFocusRepository.savePinnedIds(action.date, action.taskIds.filter(eligibleIds::contains))
            } catch (_: IOException) {
                showUserMessage(TaskUserMessage.TodayFocusSaveFailed)
            }
        }
    }

    private fun requestOpenFocus() {
        val focusId = uiState.value.todayHub.todayTasks
            .firstOrNull { !it.isCompleted }
            ?.id
        controls.update {
            it.copy(
                homeTab = HomeTab.TODAY,
                pendingOpenToday = true,
                pendingOpenFocusTaskId = focusId,
            )
        }
    }

    private fun enterSelectionMode(taskId: Long?) {
        controls.update { state ->
            val selected = taskId?.let { setOf(it) } ?: state.selectedTaskIds
            state.copy(selectionMode = true, selectedTaskIds = selected)
        }
    }

    private fun exitSelectionMode() {
        controls.update { it.copy(selectionMode = false, selectedTaskIds = emptySet()) }
    }

    private fun toggleTaskSelection(taskId: Long) {
        controls.update { state ->
            val next = if (state.selectedTaskIds.contains(taskId)) {
                state.selectedTaskIds - taskId
            } else {
                state.selectedTaskIds + taskId
            }
            state.copy(
                selectionMode = true,
                selectedTaskIds = next,
            )
        }
    }

    private fun selectAllVisibleTasks() {
        val state = uiState.value
        val visibleIds = when (state.homeTab) {
            HomeTab.TODAY -> {
                state.todayHub.overdueTasks.map { it.id } +
                    state.todayHub.todayTasks.map { it.id } +
                    state.todayHub.todayEvents.map { it.id } +
                    state.todayHub.inboxNotes.map { it.id } +
                    state.todayHub.contextReminders.map { it.id }
            }
            HomeTab.AREAS -> state.activeTasks.map { it.id }
            HomeTab.CALENDAR -> when (state.planPane) {
                PlanPane.CALENDAR -> state.filteredTasks.map { it.id }
                PlanPane.WEEK -> {
                    val planner = com.example.lifeos.domain.TimeBlockPlanner
                    val tasks = state.filteredWeekTasks
                    planner.weekDates(state.selectedDate).flatMap { day ->
                        planner.blocksForDay(tasks, day).map { it.task.id } +
                            planner.allDayEventsForDay(tasks, day).map { it.id }
                    }
                }
                PlanPane.AGENDA -> {
                    (state.filteredOverdueTasks + state.filteredUpcomingTasks).map { it.id }
                }
            }
            HomeTab.MORE -> emptyList()
        }.toSet()
        controls.update {
            it.copy(selectionMode = true, selectedTaskIds = visibleIds)
        }
    }

    private fun clearTaskSelection() {
        controls.update { it.copy(selectedTaskIds = emptySet()) }
    }

    private fun refreshWidget() {
        viewModelScope.launch { schedule.refreshWidget() }
    }

    private fun refreshStats() {
        viewModelScope.launch {
            val today = agendaAnchorDate.value
            val stats = getTaskStatsUseCase(today)
            val weeklyInsight = getWeeklyInsightUseCase(today)
            controls.update { it.copy(stats = stats, weeklyInsight = weeklyInsight) }
        }
    }

    private fun refreshAgendaAnchor() {
        agendaAnchorDate.value = LocalDate.now()
        sessionRefresh.request(SessionRefreshKind.AGENDA)
    }

    private fun showUserMessage(message: TaskUserMessage) {
        controls.update { it.copy(userMessage = message) }
    }

    private fun syncDailyDigest() {
        viewModelScope.launch { schedule.syncDailyDigest() }
    }

    private fun syncGeofences() {
        viewModelScope.launch { schedule.syncGeofences() }
    }

    private fun refreshHealthHabitContext() {
        viewModelScope.launch {
            runCatching {
                getHealthHabitContextUseCase(agendaAnchorDate.value)
            }.onSuccess { context ->
                healthHabitContext.value = context
            }
        }
    }

    private fun showTaskEditor(draft: QuickAddDraft? = null) {
        viewModelScope.launch {
            val restored = matchingTaskDraft(editingTaskId = null)
                .takeIf { draft == null }
            editor.update {
                it.copy(
                    showTaskEditor = true,
                    editingTask = null,
                    editorPreferredKind = LifeItemKind.TASK,
                    quickAddDraft = draft,
                    restoredDraft = restored,
                    shareCaptureDraft = null,
                )
            }
        }
    }

    private fun captureIncomingShare(input: ShareCaptureInput) {
        viewModelScope.launch {
            val staged = taskWrites.stageIncomingShare(input) ?: return@launch
            editor.update {
                it.copy(
                    showTaskEditor = true,
                    editingTask = null,
                    editorPreferredKind = LifeItemKind.TASK,
                    quickAddDraft = null,
                    restoredDraft = null,
                    shareCaptureDraft = staged.draft,
                )
            }
            if (staged.droppedUnreadable) {
                showUserMessage(TaskUserMessage.ShareAttachmentUnreadable)
            }
        }
    }

    private suspend fun openProjectTaskEditor(
        project: Project,
        status: GtdStatus,
        fromReview: Boolean = false,
    ) {
        val draft = matchingTaskDraft(editingTaskId = null)?.takeIf {
            it.projectId == project.id && it.gtdStatus == status
        } ?: userPreferencesRepository.preferencesFlow.first().let { preferences ->
            TaskEditorDraft(
                projectId = project.id,
                categoryId = project.categoryId,
                gtdStatus = status,
                notificationTime = preferences.defaultNotificationTime,
            )
        }
        editor.update {
            it.copy(
                showTaskEditor = true,
                openedFromLifeReview = fromReview,
                editingTask = null,
                editorPreferredKind = draft.kind,
                quickAddDraft = null,
                restoredDraft = draft,
                shareCaptureDraft = null,
            )
        }
    }

    private fun showTaskEditorForKind(kind: LifeItemKind) {
        viewModelScope.launch {
            val restored = matchingTaskDraft(editingTaskId = null)
            editor.update {
                it.copy(
                    showTaskEditor = true,
                    editingTask = null,
                    editorPreferredKind = kind,
                    quickAddDraft = null,
                    restoredDraft = restored,
                    shareCaptureDraft = null,
                )
            }
        }
    }

    private fun showEditTaskDialog(task: Task) {
        viewModelScope.launch { openEditTaskDialog(task) }
    }

    private suspend fun openEditTaskDialog(task: Task, fromReview: Boolean = false) {
        val restored = matchingTaskDraft(editingTaskId = task.id)
        editor.update {
            it.copy(
                showTaskEditor = true,
                openedFromLifeReview = fromReview,
                editingTask = task,
                editorPreferredKind = task.kind,
                quickAddDraft = null,
                restoredDraft = restored,
                shareCaptureDraft = null,
            )
        }
    }

    private fun hideTaskEditor(resetPreferredKind: Boolean = true) {
        val returnToReview = editor.value.openedFromLifeReview
        editor.update {
            it.copy(
                showTaskEditor = false,
                openedFromLifeReview = false,
                editingTask = null,
                quickAddDraft = null,
                restoredDraft = null,
                shareCaptureDraft = null,
                editorPreferredKind = if (resetPreferredKind) LifeItemKind.TASK else it.editorPreferredKind,
            )
        }
        if (returnToReview) openLifeReview()
    }

    private fun saveTaskDraft(draft: TaskEditorDraft) {
        if (!EditorDraftRules.isMeaningfulTaskDraft(draft)) {
            viewModelScope.launch { editorDraftRepository.clearTaskDraft() }
            return
        }
        viewModelScope.launch {
            editorDraftRepository.saveTaskDraft(draft)
        }
    }

    private fun discardTaskDraft() {
        viewModelScope.launch {
            editorDraftRepository.clearTaskDraft()
            editor.update { it.copy(restoredDraft = null) }
        }
    }

    private fun resumeTaskDraft() {
        viewModelScope.launch {
            val draft = matchingTaskDraft(editingTaskId = null)
                ?: matchingAnyTaskDraft()
                ?: return@launch
            val editing = draft.editingTaskId?.let { taskRepository.getTaskById(it) }
            editor.update {
                it.copy(
                    showTaskEditor = true,
                    editingTask = editing,
                    editorPreferredKind = draft.kind,
                    quickAddDraft = null,
                    restoredDraft = draft,
                )
            }
        }
    }

    private suspend fun matchingTaskDraft(editingTaskId: Long?): TaskEditorDraft? {
        val draft = editorDraftRepository.taskDraft.first() ?: return null
        return draft.takeIf {
            EditorDraftRules.isMeaningfulTaskDraft(it) &&
                EditorDraftRules.matchesTaskEditor(it, editingTaskId)
        }
    }

    private suspend fun matchingAnyTaskDraft(): TaskEditorDraft? =
        editorDraftRepository.taskDraft.first()?.takeIf(EditorDraftRules::isMeaningfulTaskDraft)

}

