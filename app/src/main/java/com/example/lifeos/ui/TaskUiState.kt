package com.example.lifeos.ui

import com.example.lifeos.domain.LifeReview
import com.example.lifeos.domain.WeeklyInsight
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.HealthHabitContext
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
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
}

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
    val selectedProjectFilter: Long? = null,
    val gtdStatusFilter: GtdStatus? = null,
    val showStarredOnly: Boolean = false,
    val showArchivedOnly: Boolean = false,
    val sortOrder: TaskSortOrder = TaskSortOrder.DEFAULT,
    val hideCompleted: Boolean = false,
    val searchQuery: String = "",
    val showCommandPalette: Boolean = false,
    val showLifeReview: Boolean = false,
    val lifeReview: LifeReview? = null,
    /** Tamamlanmaya çalışılan görev engellenmiş; kullanıcı onayı bekleniyor. */
    val pendingBlockedCompletion: Pair<Task, Task>? = null,
    val itemKindFilter: LifeItemKind? = null,
    val homeTab: HomeTab = HomeTab.TODAY,
    val planPane: PlanPane = PlanPane.CALENDAR,
    val todayHub: TodayHub = TodayHub(),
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
    val userMessage: TaskUserMessage? = null,
) {
    val filteredTasks: List<Task>
        get() = applyFiltersAndSort(tasksForSelectedDate)

    val filteredUpcomingTasks: List<Task>
        get() = applyFiltersAndSort(upcomingTasks)

    val filteredOverdueTasks: List<Task>
        get() = applyFiltersAndSort(overdueTasks)

    val overdueDates: Set<LocalDate>
        get() = overdueTasks.map { it.date }.toSet()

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
        val query = searchQuery.trim()
        if (query.isNotEmpty()) {
            filtered = filtered.filter { task ->
                task.title.contains(query, ignoreCase = true) ||
                    task.description.contains(query, ignoreCase = true) ||
                    task.subtasks.any { it.title.contains(query, ignoreCase = true) }
            }
        }
        return sortTasks(filtered, sortOrder)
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
