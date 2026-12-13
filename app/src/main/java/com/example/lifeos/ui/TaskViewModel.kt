package com.example.lifeos.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.LifeReview
import com.example.lifeos.domain.LifeReviewComposer
import com.example.lifeos.domain.WeeklyInsight
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.HealthHabitContext
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskStats
import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.domain.model.TodayHub
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.AttachmentRepository
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.TaskTemplateRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.usecase.EnsureRepeatingTasksUseCase
import com.example.lifeos.domain.usecase.GetHealthHabitContextUseCase
import com.example.lifeos.domain.usecase.GetTaskStatsUseCase
import com.example.lifeos.domain.usecase.GetTodayHubUseCase
import com.example.lifeos.domain.usecase.GetWeeklyInsightUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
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
    private val getWeeklyInsightUseCase: GetWeeklyInsightUseCase,
    private val attachmentRepository: AttachmentRepository,
    userPreferencesRepository: UserPreferencesRepository,
    taskTemplateRepository: TaskTemplateRepository,
    private val sessionRefresh: SessionRefresh,
    private val getHealthHabitContextUseCase: GetHealthHabitContextUseCase,
    private val schedule: TaskScheduleSync,
    private val taskWrites: TaskWrites,
) : ViewModel() {

    private data class UiControls(
        val selectedDate: LocalDate = LocalDate.now(),
        val selectedCategoryFilter: Set<Long> = emptySet(),
        val showStarredOnly: Boolean = false,
        val showArchivedOnly: Boolean = false,
        val sortOrder: TaskSortOrder = TaskSortOrder.DEFAULT,
        val hideCompleted: Boolean = false,
        val searchQuery: String = "",
        val selectedProjectFilter: Long? = null,
        val gtdStatusFilter: GtdStatus? = null,
        val showCommandPalette: Boolean = false,
        val showLifeReview: Boolean = false,
        val lifeReview: LifeReview? = null,
        val pendingBlockedCompletion: Pair<Task, Task>? = null,
        val itemKindFilter: LifeItemKind? = null,
        val homeTab: HomeTab = HomeTab.TODAY,
        val planPane: PlanPane = PlanPane.CALENDAR,
        val selectionMode: Boolean = false,
        val selectedTaskIds: Set<Long> = emptySet(),
        val taskDates: Set<LocalDate> = emptySet(),
        val eventDates: Set<LocalDate> = emptySet(),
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
    )

    private val controls = MutableStateFlow(UiControls())
    private val editor = MutableStateFlow(TaskEditorState())
    val editorState: StateFlow<TaskEditorState> = editor.asStateFlow()
    private val agendaAnchorDate = MutableStateFlow(LocalDate.now())
    private val healthHabitContext = MutableStateFlow(HealthHabitContext())

    private var lastNotificationsGranted: Boolean? = null
    private var lastExactAlarmsAllowed: Boolean? = null

    private val tasksForSelectedDate = controls
        .map { [selectedDate] -> selectedDate }
        .distinctUntilChanged()
        .flatMapLatest { date -> taskRepository.getTasksByDate(date) }

    private val upcomingTasks = agendaAnchorDate
        .flatMapLatest { from ->
            taskRepository.getUpcomingTasks(
                from = from,
                to = from.plusDays(AGENDA_DAYS),
            )
        }

    private val overdueTasks = agendaAnchorDate
        .flatMapLatest { today -> taskRepository.getOverdueTasks(before = today) }

    private data class TaskLists(
        val forDate: List<Task>,
        val upcoming: List<Task>,
        val overdue: List<Task>,
    )

    private val taskLists = combine(
        tasksForSelectedDate,
        upcomingTasks,
        overdueTasks,
    ) { forDate, upcoming, overdue ->
        TaskLists(forDate = forDate, upcoming = upcoming, overdue = overdue)
    }

    private val todayHub = agendaAnchorDate.flatMapLatest { today ->
        getTodayHubUseCase.observe(today)
    }

    private data class TaskFeed(
        val lists: TaskLists,
        val hub: TodayHub,
        val templates: List<TaskTemplate>,
        val activeTasks: List<Task>,
        val preferences: UserPreferences,
    )

    private val taskFeed = combine(
        taskLists,
        todayHub,
        taskTemplateRepository.templatesFlow,
        taskRepository.observeActiveTasks(),
        userPreferencesRepository.preferencesFlow,
    ) { lists, hub, templates, activeTasks, preferences ->
        TaskFeed(
            lists = lists,
            hub = hub,
            templates = templates,
            activeTasks = activeTasks,
            preferences = preferences,
        )
    }

    val uiState: StateFlow<TaskUiState> = combine(
        controls,
        taskFeed,
        healthHabitContext,
    ) { ctrl, (lists, hub, templates, activeTasks, preferences), health ->
        ctrl.toUiState(
            tasksForSelectedDate = lists.forDate,
            upcomingTasks = lists.upcoming,
            overdueTasks = lists.overdue,
            todayHub = hub,
            activeTasks = activeTasks,
            preferences = preferences,
            templates = templates,
            healthHabitContext = health,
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
                        loadTaskDates(YearMonth.from(controls.value.selectedDate))
                        refreshWidget()
                        refreshStats()
                        syncGeofences()
                    }
                    SessionRefreshKind.HEALTH -> refreshHealthHabitContext()
                    SessionRefreshKind.AGENDA -> Unit
                }
            }
        }
        loadTaskDates()
        refreshStats()
        refreshHealthHabitContext()
    }

    private fun UiControls.toUiState(
        tasksForSelectedDate: List<Task>,
        upcomingTasks: List<Task>,
        overdueTasks: List<Task>,
        todayHub: TodayHub,
        activeTasks: List<Task>,
        preferences: UserPreferences,
        templates: List<TaskTemplate>,
        healthHabitContext: HealthHabitContext,
    ): TaskUiState = TaskUiState(
        selectedDate = selectedDate,
        tasksForSelectedDate = tasksForSelectedDate,
        upcomingTasks = upcomingTasks,
        overdueTasks = overdueTasks,
        activeTasks = activeTasks,
        taskDates = taskDates,
        eventDates = eventDates,
        selectedCategoryFilter = selectedCategoryFilter,
        selectedProjectFilter = selectedProjectFilter,
        gtdStatusFilter = gtdStatusFilter,
        showStarredOnly = showStarredOnly,
        showArchivedOnly = showArchivedOnly,
        sortOrder = sortOrder,
        hideCompleted = hideCompleted,
        searchQuery = searchQuery,
        showCommandPalette = showCommandPalette,
        showLifeReview = showLifeReview,
        lifeReview = lifeReview,
        pendingBlockedCompletion = pendingBlockedCompletion,
        itemKindFilter = itemKindFilter,
        homeTab = homeTab,
        planPane = planPane,
        todayHub = todayHub,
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
        userMessage = userMessage,
    )

    fun onAction(action: TaskUserAction) {
        when (action) {
            TaskUserAction.UserMessageShown -> {
                controls.update { it.copy(userMessage = null) }
            }
            TaskUserAction.AppResumed -> onAppResumed()
            is TaskUserAction.NotificationCapabilityChanged -> onNotificationCapabilityChanged(
                notificationsGranted = action.notificationsGranted,
                exactAlarmsAllowed = action.exactAlarmsAllowed,
            )
            is TaskUserAction.OpenTaskFromNotification -> openTaskFromNotification(action.taskId)
            is TaskUserAction.MonthChanged -> loadTaskDates(action.yearMonth)
            is TaskUserAction.SelectDate -> selectDate(action.date)
            is TaskUserAction.SetHomeTab -> setHomeTab(action.tab)
            is TaskUserAction.SetPlanPane -> setPlanPane(action.pane)
            is TaskUserAction.SearchQueryChanged -> onSearchQueryChanged(action.query)
            TaskUserAction.OpenCommandPalette -> controls.update {
                it.copy(showCommandPalette = true)
            }
            TaskUserAction.CloseCommandPalette -> controls.update {
                it.copy(showCommandPalette = false)
            }
            TaskUserAction.OpenLifeReview -> openLifeReview()
            TaskUserAction.CloseLifeReview -> controls.update {
                it.copy(showLifeReview = false, lifeReview = null)
            }
            is TaskUserAction.ToggleCategoryFilter -> toggleCategoryFilter(action.categoryId)
            TaskUserAction.ClearCategoryFilter -> clearCategoryFilter()
            is TaskUserAction.SetProjectFilter -> controls.update {
                it.copy(selectedProjectFilter = action.projectId)
            }
            is TaskUserAction.SetGtdStatusFilter -> controls.update {
                it.copy(gtdStatusFilter = action.status)
            }
            TaskUserAction.ToggleStarredFilter -> toggleStarredFilter()
            TaskUserAction.ToggleArchivedFilter -> toggleArchivedFilter()
            is TaskUserAction.SetSortOrder -> setSortOrder(action.order)
            TaskUserAction.ToggleHideCompleted -> toggleHideCompleted()
            is TaskUserAction.SetItemKindFilter -> setItemKindFilter(action.kind)
            TaskUserAction.ShowTaskEditor -> showTaskEditor()
            is TaskUserAction.ShowTaskEditorForKind -> showTaskEditorForKind(action.kind)
            is TaskUserAction.ShowEditTaskDialog -> showEditTaskDialog(action.task)
            TaskUserAction.HideTaskEditor -> hideTaskEditor()
            is TaskUserAction.ToggleHabitCompletion -> launchWrite {
                taskWrites.toggleHabit(action.habitId, agendaAnchorDate.value)
            }
            is TaskUserAction.PromoteNoteToTask -> launchWrite {
                taskWrites.promoteNote(action.noteId, agendaAnchorDate.value)
            }
            is TaskUserAction.ApplyStarterSetup -> launchWrite {
                taskWrites.applyStarterSetup(
                    date = agendaAnchorDate.value,
                    fallbackCategoryId = uiState.value.preferences.defaultCategoryId,
                )
            }
            is TaskUserAction.ApplyRoutine -> launchWrite {
                taskWrites.applyRoutine(
                    slot = action.slot,
                    date = agendaAnchorDate.value,
                    fallbackCategoryId = uiState.value.preferences.defaultCategoryId,
                )
            }
            is TaskUserAction.AddTask -> launchWrite {
                taskWrites.add(action.form, action.form.date)
            }
            is TaskUserAction.UpdateTask -> {
                val existing = editor.value.editingTask ?: return
                launchWrite { taskWrites.update(action.form, existing) }
            }
            is TaskUserAction.SaveTaskTemplate -> launchWrite {
                taskWrites.saveTemplate(action.name, action.form)
            }
            is TaskUserAction.QuickAddTask -> launchWrite {
                taskWrites.quickAdd(
                    title = action.title,
                    date = action.date,
                    notificationTime = action.notificationTime,
                    selectedDate = controls.value.selectedDate,
                )
            }
            is TaskUserAction.ApplyAssistantTemplate -> launchWrite {
                taskWrites.applyAssistantTemplate(action.templateId, controls.value.selectedDate)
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
            is TaskUserAction.UpdateTaskCompletion -> launchWrite {
                taskWrites.updateCompletion(
                    taskId = action.taskId,
                    isCompleted = action.isCompleted,
                    forceBlocked = action.forceBlocked,
                )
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
            is TaskUserAction.RescheduleTask -> launchWrite {
                taskWrites.reschedule(action.taskId, action.targetDate)
            }
            is TaskUserAction.RescheduleTaskThisEvening -> launchWrite {
                taskWrites.rescheduleThisEvening(action.taskId)
            }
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
            is TaskUserAction.EnterSelectionMode -> enterSelectionMode(action.taskId)
            TaskUserAction.ExitSelectionMode -> exitSelectionMode()
            is TaskUserAction.ToggleTaskSelection -> toggleTaskSelection(action.taskId)
            TaskUserAction.SelectAllVisibleTasks -> selectAllVisibleTasks()
            TaskUserAction.ClearTaskSelection -> clearTaskSelection()
            TaskUserAction.CompleteSelectedTasks -> launchWrite {
                taskWrites.completeSelected(controls.value.selectedTaskIds)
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

    private fun launchWrite(block: suspend () -> TaskWriteOutcome) {
        viewModelScope.launch {
            applyWriteOutcome(block())
        }
    }

    private suspend fun applyWriteOutcome(outcome: TaskWriteOutcome) {
        outcome.blockedCompletion?.let { pair ->
            controls.update { it.copy(pendingBlockedCompletion = pair) }
            return
        }
        if (outcome.forceManualSort) {
            controls.update { it.copy(sortOrder = TaskSortOrder.MANUAL) }
        }
        if (outcome.exitSelection) exitSelectionMode()
        if (outcome.closeEditor) {
            editor.update {
                it.copy(showTaskEditor = false, editingTask = null)
            }
        }
        outcome.selectDate?.let(::selectDate)
        if (outcome.reloadDates) {
            loadTaskDates(YearMonth.from(controls.value.selectedDate))
        }
        if (outcome.refreshStats) refreshStats()
        if (outcome.refreshWidget) refreshWidget()
        if (outcome.syncGeofences) syncGeofences()
        if (outcome.refreshEditorAttachments) refreshAttachmentsForEditingTask()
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
        controls.update {
            it.copy(
                selectedDate = date,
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
            loadTaskDates(YearMonth.from(date))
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
            runCatching {
                val created = ensureRepeatingTasks(task.date)
                schedule.reschedule(created.filter { it.hasNotification && !it.isCompleted })
                if (created.isNotEmpty()) {
                    refreshWidget()
                    refreshStats()
                }
            }
            controls.update {
                it.copy(
                    selectedDate = task.date,
                    homeTab = HomeTab.CALENDAR,
                )
            }
            editor.update {
                it.copy(
                    showTaskEditor = true,
                    editingTask = task,
                )
            }
            loadTaskDates(YearMonth.from(task.date))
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

    private fun setPlanPane(pane: PlanPane) {
        controls.update { it.copy(planPane = pane) }
    }

    private fun onSearchQueryChanged(query: String) {
        controls.update { it.copy(searchQuery = query) }
    }

    private fun toggleCategoryFilter(categoryId: Long) {
        controls.update { state ->
            val next = if (state.selectedCategoryFilter.contains(categoryId)) {
                state.selectedCategoryFilter - categoryId
            } else {
                state.selectedCategoryFilter + categoryId
            }
            state.copy(selectedCategoryFilter = next)
        }
    }

    private fun clearCategoryFilter() {
        controls.update { it.copy(selectedCategoryFilter = emptySet()) }
    }

    private fun toggleStarredFilter() {
        controls.update { it.copy(showStarredOnly = !it.showStarredOnly) }
    }

    private fun toggleArchivedFilter() {
        controls.update { it.copy(showArchivedOnly = !it.showArchivedOnly) }
    }

    private fun setSortOrder(order: TaskSortOrder) {
        controls.update { it.copy(sortOrder = order) }
    }

    private fun toggleHideCompleted() {
        controls.update { it.copy(hideCompleted = !it.hideCompleted) }
    }

    private fun setItemKindFilter(kind: LifeItemKind?) {
        controls.update { it.copy(itemKindFilter = kind) }
    }

    private fun openLifeReview() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val insight = getWeeklyInsightUseCase(today)
            val review = LifeReviewComposer.compose(
                insight = insight,
                tasks = taskRepository.getAllTasks(),
                projects = projectRepository.getAllProjects(),
                today = today,
            )
            controls.update {
                it.copy(
                    weeklyInsight = insight,
                    showLifeReview = true,
                    lifeReview = review,
                )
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
                habitsDue = hub.habits.count { !it.isDoneForToday },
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

    private fun loadTaskDates(yearMonth: YearMonth = YearMonth.from(controls.value.selectedDate)) {
        viewModelScope.launch {
            val startDate = yearMonth.atDay(1).minusMonths(1)
            val endDate = yearMonth.atEndOfMonth().plusMonths(1)
            val dates = taskRepository.getTaskDatesInRange(startDate, endDate)
            val events = taskRepository.getEventDatesInRange(startDate, endDate)
            controls.update { it.copy(taskDates = dates, eventDates = events) }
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

    private suspend fun refreshAttachmentsForEditingTask() {
        val taskId = editor.value.editingTask?.id ?: return
        val list = attachmentRepository.getAllAttachments().filter { it.taskId == taskId }
        editor.update { it.copy(attachmentsForEditingTask = list) }
    }

    private fun showTaskEditor() {
        editor.update {
            it.copy(
                showTaskEditor = true,
                editingTask = null,
                editorPreferredKind = LifeItemKind.TASK,
            )
        }
    }

    private fun showTaskEditorForKind(kind: LifeItemKind) {
        editor.update {
            it.copy(
                showTaskEditor = true,
                editingTask = null,
                editorPreferredKind = kind,
            )
        }
    }

    private fun showEditTaskDialog(task: Task) {
        editor.update {
            it.copy(
                showTaskEditor = true,
                editingTask = task,
                editorPreferredKind = task.kind,
            )
        }
        viewModelScope.launch {
            val list = attachmentRepository.getAllAttachments().filter { it.taskId == task.id }
            editor.update { it.copy(attachmentsForEditingTask = list) }
        }
    }

    private fun hideTaskEditor() {
        editor.update {
            it.copy(
                showTaskEditor = false,
                editingTask = null,
                editorPreferredKind = LifeItemKind.TASK,
                attachmentsForEditingTask = emptyList(),
            )
        }
    }

    companion object {
        private const val AGENDA_DAYS = 7L
    }
}
