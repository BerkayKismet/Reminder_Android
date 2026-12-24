package com.example.lifeos.ui

import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskSelectionControllerTest {
    private val controller = TaskSelectionController()

    @Test
    fun togglingAndClearingKeepSelectionModeUntilExit() {
        controller.enterSelectionMode(1)
        controller.toggleTaskSelection(2)
        controller.toggleTaskSelection(1)
        controller.enterSelectionMode(null)
        assertEquals(TaskSelectionState(true, setOf(2)), controller.state.value)

        controller.clearTaskSelection()
        assertEquals(TaskSelectionState(true), controller.state.value)
        controller.exitSelectionMode()
        assertEquals(TaskSelectionState(), controller.state.value)
    }

    @Test
    fun partialFailureKeepsFailedTasksSelectedForRetry() {
        controller.enterSelectionMode(1)
        controller.toggleTaskSelection(2)

        controller.applyWriteOutcome(TaskWriteOutcome(exitSelection = true, retainSelectionIds = setOf(2)))
        assertEquals(TaskSelectionState(true, setOf(2)), controller.state.value)

        controller.applyWriteOutcome(TaskWriteOutcome())
        assertEquals(TaskSelectionState(true, setOf(2)), controller.state.value)

        controller.applyWriteOutcome(TaskWriteOutcome(exitSelection = true))
        assertEquals(TaskSelectionState(), controller.state.value)
    }

    @Test
    fun selectAllUsesTheVisiblePane() {
        val today = LocalDate.of(2026, 8, 3)
        val state = TaskUiState(
            selectedDate = today,
            activeTasks = listOf(task(1), task(2), task(3)),
            tasksForSelectedDate = listOf(task(1)),
            overdueTasks = listOf(task(2)),
            upcomingTasks = listOf(task(3)),
        )

        controller.selectAllVisibleTasks(state.copy(homeTab = HomeTab.AREAS))
        assertEquals(setOf(1L, 2L, 3L), controller.selectedTaskIds)
        controller.selectAllVisibleTasks(state.copy(homeTab = HomeTab.CALENDAR, planPane = PlanPane.CALENDAR))
        assertEquals(setOf(1L), controller.selectedTaskIds)
        controller.selectAllVisibleTasks(state.copy(homeTab = HomeTab.CALENDAR, planPane = PlanPane.AGENDA))
        assertEquals(setOf(2L, 3L), controller.selectedTaskIds)
        controller.selectAllVisibleTasks(state.copy(homeTab = HomeTab.MORE))
        assertEquals(TaskSelectionState(true), controller.state.value)
    }

    private fun task(id: Long) = Task(id = id, title = "Görev $id", categoryId = 1)
}
