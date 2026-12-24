package com.example.lifeos.ui

import com.example.lifeos.domain.DailyCapacityCalculator

import com.example.lifeos.domain.SavedViewRules
import com.example.lifeos.domain.SearchTextRules
import com.example.lifeos.domain.TaskFilters
import com.example.lifeos.domain.TaskTagRules
import com.example.lifeos.domain.WeeklyInsight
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
    val filters: TaskFilters = TaskFilters(),
    val availableTags: List<String> = emptyList(),
    val sortOrder: TaskSortOrder = TaskSortOrder.DEFAULT,
    /** T7: adlandırılmış sabit filtreler. */
    val savedViews: List<SavedView> = emptyList(),
    val activeSavedViewId: String? = null,
    val searchQuery: String = "",
    val lifeReview: LifeReviewState = LifeReviewState(),
    /** Tamamlanmaya çalışılan görev engellenmiş; kullanıcı onayı bekleniyor. */
    val pendingBlockedCompletion: Pair<Task, List<Task>>? = null,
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
        get() = filters.isActive

    private fun applyFiltersAndSort(source: List<Task>): List<Task> {
        var filtered = source.filter {
            it.kind != LifeItemKind.HABIT &&
                it.kind != LifeItemKind.NOTE &&
                it.kind != LifeItemKind.REMINDER
        }
        filtered = if (filters.archivedOnly) {
            filtered.filter { it.isArchived }
        } else {
            filtered.filterNot { it.isArchived }
        }
        if (filters.categoryIds.isNotEmpty()) {
            filtered = filtered.filter { it.categoryId in filters.categoryIds }
        }
        if (filters.tags.isNotEmpty()) {
            filtered = filtered.filter {
                TaskTagRules.matchesAll(it.tags, filters.tags)
            }
        }
        filters.projectId?.let { projectId ->
            filtered = filtered.filter { it.projectId == projectId }
        }
        filters.gtdStatus?.let { status ->
            filtered = filtered.filter { it.gtdStatus == status }
        }
        filters.itemKind?.let { kind ->
            filtered = filtered.filter { it.kind == kind }
        }
        if (filters.starredOnly) {
            filtered = filtered.filter { it.isStarred }
        }
        if (filters.hideCompleted) {
            filtered = filtered.filter { !it.isCompleted }
        }
        SavedViewRules.normalizePlaceKey(filters.placeKey)?.let { required ->
            filtered = filtered.filter {
                SavedViewRules.normalizePlaceKey(it.placeKey) == required
            }
        }
        SavedViewRules.normalizeMaxMinutes(filters.maxEstimatedMinutes)?.let { max ->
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
