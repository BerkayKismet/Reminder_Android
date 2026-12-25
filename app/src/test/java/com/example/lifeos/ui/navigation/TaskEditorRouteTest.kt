package com.example.lifeos.ui.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.HomeTab
import com.example.lifeos.ui.TaskEditorState
import com.example.lifeos.ui.TaskUserAction
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskEditorRouteTest {
    private val task = Task(id = 7, title = "Rapor", categoryId = 1)
    private val state = NavigationState(
        startRoute = TodayRoute,
        topLevelRouteState = mutableStateOf<NavKey>(TodayRoute),
        backStacks = TopLevelRoutes.associateWith { NavBackStack<NavKey>(it) },
    )
    private val navigator = Navigator(state)
    private val actions = mutableListOf<TaskUserAction>()

    private fun sync(editor: TaskEditorState) =
        syncTaskEditorRoute(editor, state, navigator, actions::add)

    @Test
    fun editorOpenedFromSearch_returnsToSearch() {
        navigator.navigate(SearchRoute)

        sync(TaskEditorState(showTaskEditor = true, editingTask = task))
        assertEquals(EditTaskRoute(7), state.currentKey())
        sync(TaskEditorState())

        assertEquals(SearchRoute, state.currentKey())
        assertEquals(emptyList<TaskUserAction>(), actions)
    }

    @Test
    fun editingFromToday_opensOnCalendarAndReturnsToCalendar() {
        sync(TaskEditorState(showTaskEditor = true, editingTask = task))
        assertEquals(EditTaskRoute(7), state.currentKey())
        sync(TaskEditorState())

        assertEquals(CalendarRoute, state.currentKey())
        assertEquals(listOf<TaskUserAction>(TaskUserAction.SetHomeTab(HomeTab.CALENDAR)), actions)
    }

    @Test
    fun editingFromLifeReview_staysOnCurrentTab() {
        sync(TaskEditorState(showTaskEditor = true, editingTask = task, openedFromLifeReview = true))
        sync(TaskEditorState())

        assertEquals(TodayRoute, state.currentKey())
        assertEquals(emptyList<TaskUserAction>(), actions)
    }

    @Test
    fun newItemDate_usesSelectedDayOnlyOnCalendar() {
        val today = LocalDate.of(2026, 3, 1)
        val selected = LocalDate.of(2026, 3, 9)

        assertEquals(selected, newItemDate(CalendarRoute, selected, today))
        assertEquals(today, newItemDate(TodayRoute, selected, today))
        assertEquals(today, newItemDate(AreasRoute, selected, today))
    }

    @Test
    fun newTask_opensOverCurrentTab() {
        sync(TaskEditorState(showTaskEditor = true))
        assertEquals(AddTaskRoute, state.currentKey())
        sync(TaskEditorState())

        assertEquals(TodayRoute, state.currentKey())
    }
}
