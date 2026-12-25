package com.example.lifeos.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.TaskFilters
import com.example.lifeos.domain.TaskTagRules
import com.example.lifeos.domain.TodayFocusRules
import com.example.lifeos.domain.DailyCapacityCalculator
import com.example.lifeos.domain.WeeklyInsight
import com.example.lifeos.domain.EditorDraftRules
import com.example.lifeos.domain.eventSpans
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.HealthHabitContext
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.SavedView
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskEditorDraft
import com.example.lifeos.domain.model.TaskReminderStatus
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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TaskViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    projectRepository: ProjectRepository,
    private val ensureRepeatingTasks: EnsureRepeatingTasksUseCase,
    private val getTaskStatsUseCase: GetTaskStatsUseCase,
    private val getTodayHubUseCase: GetTodayHubUseCase,
    private val todayFocusRepository: TodayFocusRepository,
    private val getWeeklyInsightUseCase: GetWeeklyInsightUseCase,
    attachmentRepository: AttachmentRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    taskTemplateRepository: TaskTemplateRepository,
    private val sessionRefresh: SessionRefresh,
    private val getHealthHabitContextUseCase: GetHealthHabitContextUseCase,
    private val schedule: TaskScheduleSync,
    private val taskWrites: TaskWrites,
    private val habitWrites: HabitWrites,
    private val attachmentWrites: AttachmentWrites,
    private val bulkWrites: BulkTaskWrites,
    private val processInboxTask: ProcessInboxTaskUseCase,
    private val planTaskWork: PlanTaskWorkUseCase,
    private val saveDecisionNote: SaveDecisionNoteUseCase,
    private val deleteTaskUseCase: DeleteTaskUseCase,
    private val mergeTaskTagsUseCase: MergeTaskTagsUseCase,
    private val editorDraftRepository: EditorDraftRepository,
    lifeReviewProgressRepository: LifeReviewProgressRepository,
    weeklyGoalPlanning: WeeklyGoalPlanningUseCase,
    private val savedViewRepository: SavedViewRepository,
    weeklyDistributionRepository: WeeklyDistributionRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val reminder = TaskReminderController(
        taskRepository = taskRepository,
        savedStateHandle = savedStateHandle,
        scope = viewModelScope,
        observeReminder = schedule::observeReminder,
        scheduleReminder = schedule::scheduleOneTimeReminder,
    )
    val reminderTaskId: StateFlow<Long?> = reminder.taskId
    val reminderStatus: StateFlow<Pair<Long?, TaskReminderStatus?>?> = reminder.status
    val reminderError: StateFlow<AlarmScheduleResult?> = reminder.error
    val reminderSaving: StateFlow<Boolean> = reminder.saving

    private data class UiControls(
        val filters: TaskFilters = TaskFilters(),
        val sortOrder: TaskSortOrder = TaskSortOrder.DEFAULT,
        val activeSavedViewId: String? = null,
        val searchQuery: String = "",
        val pendingBlockedCompletion: Pair<Task, List<Task>>? = null,
        val homeTab: HomeTab = HomeTab.TODAY,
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
    private val editor = TaskEditorController(
        taskRepository = taskRepository,
        editorDraftRepository = editorDraftRepository,
        userPreferencesRepository = userPreferencesRepository,
        scope = viewModelScope,
        observeAttachments = attachmentRepository::observeForTask,
        stageIncomingShare = attachmentWrites::stageIncomingShare,
        showUserMessage = ::showUserMessage,
        returnToLifeReview = ::openLifeReview,
    )
    val editorState: StateFlow<TaskEditorState> = editor.state
    private val lifeReview = LifeReviewController(
        taskRepository = taskRepository,
        projectRepository = projectRepository,
        progressRepository = lifeReviewProgressRepository,
        userPreferencesRepository = userPreferencesRepository,
        getWeeklyInsight = getWeeklyInsightUseCase,
        weeklyGoalPlanning = weeklyGoalPlanning,
        scope = viewModelScope,
        openItemEditor = editor::openLifeReviewItem,
        onInsightLoaded = { insight -> controls.update { it.copy(weeklyInsight = insight) } },
        showUserMessage = ::showUserMessage,
        applyWriteOutcome = ::applyWriteOutcome,
    )
    private val weeklyDistribution = WeeklyDistributionController(
        taskRepository = taskRepository,
        userPreferencesRepository = userPreferencesRepository,
        distributionRepository = weeklyDistributionRepository,
        scope = viewModelScope,
        dailyCapacityMinutes = { controls.value.planDailyCapacityMinutes },
        onApplied = { applyWriteOutcome(taskWrites.weeklyDistributionApplied(it)) },
    )
    private val dayRecovery = DayRecoveryController(
        taskRepository = taskRepository,
        todayFocusRepository = todayFocusRepository,
        userPreferencesRepository = userPreferencesRepository,
        distributionRepository = weeklyDistributionRepository,
        scope = viewModelScope,
        dailyCapacityMinutes = { controls.value.planDailyCapacityMinutes },
        onApplied = { applyWriteOutcome(taskWrites.dayRecoveryApplied(it)) },
    )
    private val selection = TaskSelectionController()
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

    private data class ControlFeed(
        val controls: UiControls,
        val lifeReview: LifeReviewState,
        val weeklyDistribution: WeeklyDistributionState?,
        val dayRecovery: DayRecoveryState?,
        val selection: TaskSelectionState,
    )

    private val controlFeed = combine(
        controls,
        lifeReview.state,
        weeklyDistribution.state,
        dayRecovery.state,
        selection.state,
        ::ControlFeed,
    )

    val uiState: StateFlow<TaskUiState> = combine(
        controlFeed,
        taskFeed,
        healthHabitContext,
        plan.state,
        editorDraftRepository.taskDraft,
    ) { ctrl, feed, health, planState, taskDraft ->
        ctrl.controls.toUiState(
            lifeReview = ctrl.lifeReview,
            weeklyDistribution = ctrl.weeklyDistribution,
            dayRecovery = ctrl.dayRecovery,
            selection = ctrl.selection,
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
            val _ = runCatchingCancellable { deleteTaskUseCase.purgeExpired() }
        }
    }

    private fun UiControls.toUiState(
        lifeReview: LifeReviewState,
        weeklyDistribution: WeeklyDistributionState?,
        dayRecovery: DayRecoveryState?,
        selection: TaskSelectionState,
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
        filters = filters,
        availableTags = TaskTagRules.catalog(activeTasks),
        sortOrder = sortOrder,
        savedViews = savedViews,
        activeSavedViewId = activeSavedViewId,
        searchQuery = searchQuery,
        lifeReview = lifeReview,
        pendingBlockedCompletion = pendingBlockedCompletion,
        homeTab = homeTab,
        planPane = plan.pane,
        todayHub = todayHub,
        todayFocus = todayFocus,
        selectionMode = selection.selectionMode,
        selectedTaskIds = selection.selectedTaskIds,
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
        attachmentWrites.saveVoiceNote(taskId, displayName, bytes)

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
            is TaskUserAction.OpenReminder -> reminder.setReminderDialog(action.taskId)
            is TaskUserAction.SetReminder -> reminder.setReminder(action.timeMillis)
            TaskUserAction.CloseReminder -> reminder.setReminderDialog(null)
            is TaskUserAction.MonthChanged -> plan.showMonth(action.yearMonth)
            is TaskUserAction.SelectDate -> selectDate(action.date)
            is TaskUserAction.SetHomeTab -> setHomeTab(action.tab)
            is TaskUserAction.SetPlanPane -> plan.selectPane(action.pane)
            is TaskUserAction.SearchQueryChanged -> onSearchQueryChanged(action.query)
            TaskUserAction.ClearNarrowingFilters -> clearNarrowingFilters()
            TaskUserAction.OpenLifeReview -> openLifeReview()
            TaskUserAction.CloseLifeReview -> lifeReview.closeLifeReview()
            is TaskUserAction.OpenGoalSession -> lifeReview.openGoalSession(action.goalId)
            TaskUserAction.CloseGoalSession -> lifeReview.closeGoalSession()
            is TaskUserAction.ScheduleGoalSession -> lifeReview.scheduleGoalSession(action.start)
            TaskUserAction.StartLifeReviewQueue -> lifeReview.setReviewing(true)
            TaskUserAction.ShowLifeReviewReport -> lifeReview.setReviewing(false)
            TaskUserAction.EditLifeReviewItem -> lifeReview.editLifeReviewItem()
            is TaskUserAction.AdvanceLifeReview -> lifeReview.advanceLifeReview(action.key)
            TaskUserAction.FinishLifeReview -> lifeReview.advanceLifeReview(key = null)
            is TaskUserAction.ToggleCategoryFilter -> toggleCategoryFilter(action.categoryId)
            TaskUserAction.ClearCategoryFilter -> clearCategoryFilter()
            is TaskUserAction.ToggleTagFilter -> toggleTagFilter(action.tag)
            TaskUserAction.ClearTagFilter -> clearTagFilter()
            is TaskUserAction.MergeTags -> mergeTags(action.from, action.into)
            is TaskUserAction.SetProjectFilter ->
                updateFilters { copy(projectId = action.projectId) }
            is TaskUserAction.SetGtdStatusFilter ->
                updateFilters { copy(gtdStatus = action.status) }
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
            TaskUserAction.ShowTaskEditor -> editor.showTaskEditor()
            is TaskUserAction.ShowProjectWaitingEditor -> viewModelScope.launch {
                editor.openProjectTaskEditor(action.project, GtdStatus.WAITING)
            }
            is TaskUserAction.CaptureIncomingShare -> editor.captureIncomingShare(action.input)
            is TaskUserAction.ExpandQuickAdd -> editor.showTaskEditor(action.draft)
            is TaskUserAction.ShowTaskEditorForKind -> editor.showTaskEditorForKind(action.kind)
            is TaskUserAction.ShowEditTaskDialog -> editor.showEditTaskDialog(action.task)
            TaskUserAction.HideTaskEditor -> editor.hideTaskEditor()
            is TaskUserAction.SaveTaskDraft -> editor.saveTaskDraft(action.draft)
            TaskUserAction.DiscardTaskDraft -> editor.discardTaskDraft()
            TaskUserAction.ResumeTaskDraft -> editor.resumeTaskDraft()
            is TaskUserAction.ToggleHabitCompletion -> launchWrite {
                habitWrites.toggleHabit(action.habitId, agendaAnchorDate.value)
            }
            is TaskUserAction.SetHabitPause -> launchTaskPlanning(action.onResult) {
                habitWrites.setHabitPause(action.habitId, action.pause)
            }
            is TaskUserAction.EditHabitAmount -> launchWrite {
                val outcome = try {
                    habitWrites.editHabitAmount(action.habitId, action.date, action.edit)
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
                val staged = editor.current.shareCaptureDraft?.stagedAttachments.orEmpty()
                taskWrites.add(
                    form = action.form,
                    date = action.form.date,
                    stagedAttachments = staged,
                ).also {
                    if (it.closeEditor) editorDraftRepository.clearTaskDraft()
                }
            }
            is TaskUserAction.UpdateTask -> {
                val existing = editor.current.editingTask ?: return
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
                // Şablon önerisi yalnız Bugün'de görünür; Plan'da seçili güne yazılmaz.
                taskWrites.applyAssistantTemplate(action.templateId, LocalDate.now())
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
            TaskUserAction.OpenWeeklyDistribution -> weeklyDistribution.openWeeklyDistribution()
            TaskUserAction.CloseWeeklyDistribution -> weeklyDistribution.closeWeeklyDistribution()
            TaskUserAction.EditWeeklyDistribution -> weeklyDistribution.editWeeklyDistribution()
            is TaskUserAction.PreviewWeeklyDistribution ->
                weeklyDistribution.previewWeeklyDistribution(action.selectedIds)
            TaskUserAction.ApplyWeeklyDistribution -> weeklyDistribution.applyWeeklyDistribution()
            is TaskUserAction.OpenDayRecovery -> dayRecovery.openDayRecovery(action.date)
            TaskUserAction.CloseDayRecovery -> dayRecovery.closeDayRecovery()
            is TaskUserAction.ToggleDayRecoveryTask -> dayRecovery.toggleDayRecoveryTask(action.taskId)
            TaskUserAction.RefreshDayRecovery -> dayRecovery.refreshDayRecovery()
            TaskUserAction.ApplyDayRecovery -> dayRecovery.applyDayRecovery()
            TaskUserAction.RescheduleOverdueToToday -> launchWrite {
                val today = agendaAnchorDate.value
                bulkWrites.rescheduleMany(
                    ids = uiState.value.todayHub.overdueTasks.map { (id) -> id },
                    targetDate = today,
                )
            }
            TaskUserAction.RescheduleOverdueToTomorrow -> launchWrite {
                val tomorrow = agendaAnchorDate.value.plusDays(1)
                bulkWrites.rescheduleMany(
                    ids = uiState.value.todayHub.overdueTasks.map { (id) -> id },
                    targetDate = tomorrow,
                )
            }
            TaskUserAction.RescheduleSelectedToToday -> launchWrite {
                bulkWrites.rescheduleMany(
                    ids = selection.selectedTaskIds,
                    targetDate = agendaAnchorDate.value,
                )
            }
            TaskUserAction.RescheduleSelectedToTomorrow -> launchWrite {
                bulkWrites.rescheduleMany(
                    ids = selection.selectedTaskIds,
                    targetDate = agendaAnchorDate.value.plusDays(1),
                )
            }
            TaskUserAction.RescheduleSelectedToThisEvening -> launchWrite {
                bulkWrites.rescheduleManyThisEvening(selection.selectedTaskIds)
            }
            is TaskUserAction.MoveSelectedToDate -> launchWrite {
                bulkWrites.rescheduleMany(
                    ids = selection.selectedTaskIds,
                    targetDate = action.targetDate,
                )
            }
            is TaskUserAction.MoveSelectedToCategory -> launchWrite {
                bulkWrites.moveSelectedToCategory(
                    ids = selection.selectedTaskIds,
                    categoryId = action.categoryId,
                )
            }
            is TaskUserAction.MoveSelectedToProject -> launchWrite {
                bulkWrites.moveSelectedToProject(
                    ids = selection.selectedTaskIds,
                    projectId = action.projectId,
                )
            }
            is TaskUserAction.EnterSelectionMode -> selection.enterSelectionMode(action.taskId)
            TaskUserAction.ExitSelectionMode -> selection.exitSelectionMode()
            is TaskUserAction.ToggleTaskSelection -> selection.toggleTaskSelection(action.taskId)
            TaskUserAction.SelectAllVisibleTasks -> selection.selectAllVisibleTasks(uiState.value)
            TaskUserAction.ClearTaskSelection -> selection.clearTaskSelection()
            TaskUserAction.CompleteSelectedTasks -> launchWrite {
                bulkWrites.completeSelected(selection.selectedTaskIds)
            }
            is TaskUserAction.SetNoteArchived -> launchWrite {
                bulkWrites.setSelectedArchived(setOf(action.id), archived = action.archived)
            }
            TaskUserAction.ArchiveSelectedTasks -> launchWrite {
                bulkWrites.setSelectedArchived(selection.selectedTaskIds, archived = true)
            }
            TaskUserAction.UnarchiveSelectedTasks -> launchWrite {
                bulkWrites.setSelectedArchived(selection.selectedTaskIds, archived = false)
            }
            TaskUserAction.DeleteSelectedTasks -> launchWrite {
                val state = uiState.value
                bulkWrites.deleteSelected(
                    ids = selection.selectedTaskIds,
                    knownTasks = state.tasksForSelectedDate +
                        state.upcomingTasks +
                        state.overdueTasks,
                )
            }
            is TaskUserAction.AddAttachmentFromUri -> launchWrite {
                attachmentWrites.addAttachment(action)
            }
            is TaskUserAction.DeleteAttachment -> launchWrite {
                attachmentWrites.deleteAttachment(action.attachmentId)
            }
        }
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
            applyWriteOutcome(guardTaskWrite(block))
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
        selection.applyWriteOutcome(outcome)
        if (outcome.closeEditor) editor.hideTaskEditor(resetPreferredKind = false)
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
        selection.exitSelectionMode()
        controls.update { it.copy(homeTab = HomeTab.CALENDAR) }
        viewModelScope.launch {
            val _ = runCatchingCancellable {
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
            val _ = runCatchingCancellable { schedule.reschedulePending() }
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
                val _ = runCatchingCancellable {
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
            editor.showTaskFromNotification(task)
        }
    }

    private fun setHomeTab(tab: HomeTab) {
        selection.exitSelectionMode()
        controls.update { it.copy(homeTab = tab) }
    }

    private fun onSearchQueryChanged(query: String) {
        controls.update { it.copy(searchQuery = query) }
    }

    private fun updateFilters(transform: TaskFilters.() -> TaskFilters) {
        controls.update {
            it.copy(filters = it.filters.transform(), activeSavedViewId = null)
        }
    }

    /** T9: daraltan filtreleri tek hamlede kaldır; arama sorgusu kalır. */
    private fun clearNarrowingFilters() = updateFilters { TaskFilters() }

    private fun toggleCategoryFilter(categoryId: Long) =
        updateFilters { toggleCategory(categoryId) }

    private fun clearCategoryFilter() = updateFilters { copy(categoryIds = emptySet()) }

    private fun toggleTagFilter(tag: String) {
        if (TaskTagRules.identityKey(tag).isEmpty()) return
        updateFilters { toggleTag(tag) }
    }

    private fun clearTagFilter() = updateFilters { copy(tags = emptySet()) }

    private fun mergeTags(from: String, into: String) {
        viewModelScope.launch {
            val result = runCatching {
                mergeTaskTagsUseCase(from = from, into = into)
            }.getOrNull()
            if (result == null) {
                showUserMessage(TaskUserMessage.TagsMergeFailed)
                return@launch
            }
            controls.update {
                it.copy(filters = it.filters.renameTag(from = from, into = result.into))
            }
            showUserMessage(
                TaskUserMessage.TagsMerged(
                    affectedCount = result.affectedCount,
                    into = result.into,
                ),
            )
        }
    }

    private fun toggleStarredFilter() = updateFilters { copy(starredOnly = !starredOnly) }

    private fun toggleArchivedFilter() = updateFilters { copy(archivedOnly = !archivedOnly) }

    private fun setSortOrder(order: TaskSortOrder) {
        controls.update { it.copy(sortOrder = order) }
    }

    private fun toggleHideCompleted() =
        updateFilters { copy(hideCompleted = !hideCompleted) }

    private fun setItemKindFilter(kind: LifeItemKind?) =
        updateFilters { copy(itemKind = kind) }

    private fun setPlaceKeyFilter(placeKey: String?) =
        updateFilters { togglePlaceKey(placeKey) }

    private fun setMaxEstimatedMinutesFilter(minutes: Int?) =
        updateFilters { toggleMaxEstimatedMinutes(minutes) }

    private fun saveCurrentView(name: String) {
        viewModelScope.launch {
            val view = controls.value.filters.toSavedView(name)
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
                filters = TaskFilters.from(view),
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
        lifeReview.openLifeReview()
    }

    private fun requestTodayBrief() {
        selection.exitSelectionMode()
        controls.update {
            it.copy(
                homeTab = HomeTab.TODAY,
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
}
