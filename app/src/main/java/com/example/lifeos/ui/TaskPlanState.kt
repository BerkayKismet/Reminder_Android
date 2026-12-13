package com.example.lifeos.ui

import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class TaskPlanUiState(
    val pane: PlanPane = PlanPane.CALENDAR,
    val taskDates: Set<LocalDate> = emptySet(),
    val eventDates: Set<LocalDate> = emptySet(),
)

internal data class TaskPlanLists(
    val selectedDate: LocalDate,
    val tasksForDate: List<Task>,
    val upcoming: List<Task>,
    val overdue: List<Task>,
)

@OptIn(ExperimentalCoroutinesApi::class)
internal class TaskPlanState(
    private val repository: TaskRepository,
    private val scope: CoroutineScope,
    initialDate: LocalDate,
) {
    private val mutableState = MutableStateFlow(TaskPlanUiState())
    val state: StateFlow<TaskPlanUiState> = mutableState.asStateFlow()

    private val selected = MutableStateFlow(initialDate)
    val selectedDate: LocalDate get() = selected.value

    private var visibleMonth = YearMonth.from(initialDate)
    private var dateLoad: Job? = null

    fun observeLists(today: Flow<LocalDate>): Flow<TaskPlanLists> {
        val selectedTasks = selected.flatMapLatest { date ->
            repository.getTasksByDate(date).map { tasks -> date to tasks }
        }
        val upcoming = today.flatMapLatest { date ->
            repository.getUpcomingTasks(date, date.plusDays(7))
        }
        val overdue = today.flatMapLatest(repository::getOverdueTasks)
        return combine(selectedTasks, upcoming, overdue) { (date, tasks), next, late ->
            TaskPlanLists(date, tasks, next, late)
        }
    }

    fun selectDate(date: LocalDate) {
        selected.value = date
        showMonth(YearMonth.from(date))
    }

    fun selectPane(pane: PlanPane) {
        mutableState.update { it.copy(pane = pane) }
    }

    fun showMonth(month: YearMonth) {
        visibleMonth = month
        refreshDates()
    }

    fun refreshDates() {
        dateLoad?.cancel()
        val month = visibleMonth
        dateLoad = scope.launch {
            val startDate = month.atDay(1).minusMonths(1)
            val endDate = month.atEndOfMonth().plusMonths(1)
            val taskDates = repository.getTaskDatesInRange(startDate, endDate)
            val eventDates = repository.getEventDatesInRange(startDate, endDate)
            ensureActive()
            mutableState.update { it.copy(taskDates = taskDates, eventDates = eventDates) }
        }
    }
}
