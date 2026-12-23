package com.example.lifeos.ui

import com.example.lifeos.domain.DailyCapacityCalculator

import com.example.lifeos.domain.SavedViewRules
import com.example.lifeos.domain.SearchTextRules
import com.example.lifeos.domain.TaskTagRules
import com.example.lifeos.domain.WeeklyInsight
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.HealthHabitContext
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.SavedView
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskEditorDraft
import com.example.lifeos.domain.model.TaskStats
import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.domain.model.TodayHub
import com.example.lifeos.domain.model.UserPreferences
import java.time.LocalDate

enum class HomeTab {
    TODAY,
    CALENDAR,
    AREAS,
    MORE,
}

/** Plan sekmesi içi: takvim veya ajanda. */
enum class PlanPane {
    CALENDAR,
    AGENDA,
    WEEK,
}

data class TodayFocusState(
    val date: LocalDate,
    val eligibleTasks: List<Task>,
    val pinnedIds: List<Long>,
    val openPrerequisites: Map<Long, List<Task>>,
)

data class TaskUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val tasksForSelectedDate: List<Task> = emptyList(),
    val upcomingTasks: List<Task> = emptyList(),
    val overdueTasks: List<Task> = emptyList(),
    val activeTasks: List<Task> = emptyList(),
    val taskDates: Set<LocalDate> = emptySet(),
    /** Takvimde etkinlik günleri — TASK marker’ından ayrı nokta. */
    val eventDates: Set<LocalDate> = emptySet(),
    val selectedCategoryFilter: Set<Long> = emptySet(),
    /** T6: seçilen etiketler birlikte (AND) süzülür. */
    val selectedTagFilter: Set<String> = emptySet(),
    val availableTags: List<String> = emptyList(),
    val selectedProjectFilter: Long? = null,
    val gtdStatusFilter: GtdStatus? = null,
    val showStarredOnly: Boolean = false,
    val showArchivedOnly: Boolean = false,
    val sortOrder: TaskSortOrder = TaskSortOrder.DEFAULT,
    val hideCompleted: Boolean = false,
    /** T7: yer anahtarı (ör. home). */
    val placeKeyFilter: String? = null,
    /** T7: tahmini süre üst sınırı (dakika). */
    val maxEstimatedMinutesFilter: Int? = null,
    /** T7: adlandırılmış sabit filtreler. */
    val savedViews: List<SavedView> = emptyList(),
    val activeSavedViewId: String? = null,
    val searchQuery: String = "",
    val lifeReview: LifeReviewState = LifeReviewState(),
    /** Tamamlanmaya çalışılan görev engellenmiş; kullanıcı onayı bekleniyor. */
    val pendingBlockedCompletion: Pair<Task, List<Task>>? = null,
    val itemKindFilter: LifeItemKind? = null,
    val homeTab: HomeTab = HomeTab.TODAY,
    val planPane: PlanPane = PlanPane.CALENDAR,
    val todayHub: TodayHub = TodayHub(),
    val todayFocus: TodayFocusState? = null,
    val selectionMode: Boolean = false,
    val selectedTaskIds: Set<Long> = emptySet(),
    val preferences: UserPreferences = UserPreferences(),
    val templates: List<TaskTemplate> = emptyList(),
    val stats: TaskStats = TaskStats(),
    val weeklyInsight: WeeklyInsight = WeeklyInsight(
        completedCount = 0,
        openCount = 0,
        overdueCount = 0,
        habitStreakDays = 0,
    ),
    /** Launcher kısayolu: Bugün sekmesine dön. */
    val pendingOpenToday: Boolean = false,
    /** Widget / kısayol: günlük editörü aç. */
    val pendingOpenJournal: Boolean = false,
    /** Widget / kısayol: odak ekranı (görev id; yoksa null). */
    val pendingOpenFocusTaskId: Long? = null,
    val healthHabitContext: HealthHabitContext = HealthHabitContext(),
    /** S2: yarım kalan görev formu taslağı. */
    val pendingTaskDraft: TaskEditorDraft? = null,
    val userMessage: TaskUserMessage? = null,
    val weeklyDistribution: WeeklyDistributionState? = null,
    val dayRecovery: DayRecoveryState? = null,
    val inboxWrite: InboxWriteState = InboxWriteState(),
    val planDailyCapacityMinutes: Int = DailyCapacityCalculator.DEFAULT_AVAILABLE_MINUTES,
) {
    val filteredTasks: List<Task>
        get() = applyFiltersAndSort(tasksForSelectedDate)

    val filteredWeekTasks: List<Task>
        get() = applyFiltersAndSort(activeTasks)

    val filteredUpcomingTasks: List<Task>
        get() = applyFiltersAndSort(upcomingTasks)

    val filteredOverdueTasks: List<Task>
        get() = applyFiltersAndSort(overdueTasks)

    val overdueDates: Set<LocalDate>
        get() = overdueTasks.mapNotNull { it.date }.toSet()

    /** T9: alan/etiket/yer vb. daraltan filtreler açık mı (arama metni hariç). */
    val hasNarrowingFilters: Boolean
        get() = SavedViewRules.hasCriteria(
            categoryIds = selectedCategoryFilter,
            tags = selectedTagFilter,
            projectId = selectedProjectFilter,
            gtdStatus = gtdStatusFilter,
            showStarredOnly = showStarredOnly,
            showArchivedOnly = showArchivedOnly,
            openOnly = hideCompleted,
            placeKey = placeKeyFilter,
            maxEstimatedMinutes = maxEstimatedMinutesFilter,
            itemKind = itemKindFilter,
        )

    /** T9: daraltan filtreleri tek hamlede kaldır; arama sorgusu kalır. */
    fun clearedNarrowingFilters(): TaskUiState = copy(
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

    private fun applyFiltersAndSort(source: List<Task>): List<Task> {
        var filtered = source.filter {
            it.kind != LifeItemKind.HABIT &&
                it.kind != LifeItemKind.NOTE &&
                it.kind != LifeItemKind.REMINDER
        }
        filtered = if (showArchivedOnly) {
            filtered.filter { it.isArchived }
        } else {
            filtered.filterNot { it.isArchived }
        }
        if (selectedCategoryFilter.isNotEmpty()) {
            filtered = filtered.filter { selectedCategoryFilter.contains(it.categoryId) }
        }
        if (selectedTagFilter.isNotEmpty()) {
            filtered = filtered.filter {
                TaskTagRules.matchesAll(it.tags, selectedTagFilter)
            }
        }
        selectedProjectFilter?.let { projectId ->
            filtered = filtered.filter { it.projectId == projectId }
        }
        gtdStatusFilter?.let { status ->
            filtered = filtered.filter { it.gtdStatus == status }
        }
        itemKindFilter?.let { kind ->
            filtered = filtered.filter { it.kind == kind }
        }
        if (showStarredOnly) {
            filtered = filtered.filter { it.isStarred }
        }
        if (hideCompleted) {
            filtered = filtered.filter { !it.isCompleted }
        }
        SavedViewRules.normalizePlaceKey(placeKeyFilter)?.let { required ->
            filtered = filtered.filter {
                SavedViewRules.normalizePlaceKey(it.placeKey) == required
            }
        }
        SavedViewRules.normalizeMaxMinutes(maxEstimatedMinutesFilter)?.let { max ->
            filtered = filtered.filter { task ->
                val minutes = task.estimatedMinutes?.takeIf { it > 0 } ?: return@filter false
                minutes <= max
            }
        }
        val query = searchQuery.trim()
        if (query.isNotEmpty()) {
            filtered = filtered.filter { SearchTextRules.matchesTask(it, query) }
        }
        val sorted = sortTasks(filtered, sortOrder)
        if (query.isEmpty()) return sorted
        // T9: tam eşleşmeler (equals / aksansız contains) katlanmış eşleşmelerden önce.
        return sorted.sortedBy { SearchTextRules.taskMatchQuality(it, query).ordinal }
    }

    companion object {
        fun sortTasks(tasks: List<Task>, order: TaskSortOrder): List<Task> {
            val incompleteThenStarred = compareBy<Task> { it.isCompleted }
                .thenByDescending { it.isStarred }
            return when (order) {
                TaskSortOrder.DEFAULT -> tasks.sortedWith(
                    incompleteThenStarred
                        .thenBy { it.notificationTime }
                        .thenBy { it.title.lowercase() }
                )
                TaskSortOrder.TIME -> tasks.sortedWith(
                    incompleteThenStarred
                        .thenBy { it.notificationTime }
                        .thenBy { it.title.lowercase() }
                )
                TaskSortOrder.TITLE -> tasks.sortedWith(
                    incompleteThenStarred.thenBy { it.title.lowercase() }
                )
                TaskSortOrder.MANUAL -> tasks.sortedWith(
                    compareBy<Task> { it.manualOrder }
                        .thenBy { it.title.lowercase() }
                )
            }
        }
    }
}
