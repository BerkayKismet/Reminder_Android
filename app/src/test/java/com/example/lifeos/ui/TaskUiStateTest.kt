package com.example.lifeos.ui

import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class TaskUiStateTest {

    private val date = LocalDate.of(2026, 3, 10)

    @Test
    fun filteredTasks_appliesCategoryStarredHideCompletedAndSearch() {
        val state = TaskUiState(
            tasksForSelectedDate = listOf(
                task(id = 1, title = "Buy milk", categoryId = 1, isStarred = true),
                task(id = 2, title = "Walk dog", categoryId = 2, isStarred = false),
                task(
                    id = 3,
                    title = "Done milk run",
                    categoryId = 1,
                    isStarred = true,
                    isCompleted = true,
                ),
                task(
                    id = 4,
                    title = "Other",
                    description = "includes milk note",
                    categoryId = 1,
                    isStarred = true,
                ),
            ),
            selectedCategoryFilter = setOf(1L),
            showStarredOnly = true,
            hideCompleted = true,
            searchQuery = "milk",
        )

        assertEquals(listOf(1L, 4L), state.filteredTasks.map { it.id })
    }

    @Test
    fun filteredTasks_matchesSubtaskTitleInSearch() {
        val state = TaskUiState(
            tasksForSelectedDate = listOf(
                task(id = 1, title = "Shopping", subtasks = listOf(SubTask("a", "oats"))),
                task(id = 2, title = "Gym"),
            ),
            searchQuery = "oats",
        )

        assertEquals(listOf(1L), state.filteredTasks.map { it.id })
    }

    @Test
    fun filteredTasks_matchesFoldedTurkishQueryAndRanksExactFirst() {
        val state = TaskUiState(
            tasksForSelectedDate = listOf(
                task(id = 1, title = "Çağrı"),
                task(id = 2, title = "cagri notu"),
                task(id = 3, title = "Başka"),
            ),
            searchQuery = "cagri",
        )

        assertEquals(listOf(2L, 1L), state.filteredTasks.map { it.id })
    }

    @Test
    fun clearedNarrowingFilters_keepsSearchQueryAndDropsCriteria() {
        val state = TaskUiState(
            searchQuery = "cagri",
            selectedCategoryFilter = setOf(1L),
            selectedTagFilter = setOf("iş"),
            selectedProjectFilter = 9L,
            showStarredOnly = true,
            hideCompleted = true,
            placeKeyFilter = "home",
            maxEstimatedMinutesFilter = 15,
            activeSavedViewId = "v1",
        )

        assertTrue(state.hasNarrowingFilters)
        val cleared = state.clearedNarrowingFilters()
        assertEquals("cagri", cleared.searchQuery)
        assertFalse(cleared.hasNarrowingFilters)
        assertTrue(cleared.selectedCategoryFilter.isEmpty())
        assertTrue(cleared.selectedTagFilter.isEmpty())
        assertEquals(null, cleared.selectedProjectFilter)
        assertEquals(null, cleared.activeSavedViewId)
    }

    @Test
    fun sortTasks_starredIncompleteBeforeOthersForDefaultOrder() {
        val tasks = listOf(
            task(id = 1, title = "zeta", isStarred = false, notificationTime = LocalTime.of(8, 0)),
            task(id = 2, title = "alpha", isStarred = true, notificationTime = LocalTime.of(10, 0)),
            task(
                id = 3,
                title = "starred early",
                isStarred = true,
                notificationTime = LocalTime.of(9, 0),
            ),
            task(
                id = 4,
                title = "done starred",
                isStarred = true,
                isCompleted = true,
                notificationTime = LocalTime.of(7, 0),
            ),
        )

        val sorted = TaskUiState.sortTasks(tasks, TaskSortOrder.DEFAULT)

        assertEquals(listOf(3L, 2L, 1L, 4L), sorted.map { it.id })
    }

    @Test
    fun sortTasks_manualOrderUsesManualOrderField() {
        val tasks = listOf(
            task(id = 1, title = "c", manualOrder = 2),
            task(id = 2, title = "a", manualOrder = 0),
            task(id = 3, title = "b", manualOrder = 1),
        )

        val sorted = TaskUiState.sortTasks(tasks, TaskSortOrder.MANUAL)

        assertEquals(listOf(2L, 3L, 1L), sorted.map { it.id })
    }

    @Test
    fun sortTasks_titleOrderIsCaseInsensitiveWithStarredFirst() {
        val tasks = listOf(
            task(id = 1, title = "bravo"),
            task(id = 2, title = "Alpha", isStarred = true),
            task(id = 3, title = "charlie"),
        )

        val sorted = TaskUiState.sortTasks(tasks, TaskSortOrder.TITLE)

        assertEquals(listOf(2L, 1L, 3L), sorted.map { it.id })
    }

    @Test
    fun filteredTasks_hidesArchivedByDefaultAndShowsOnlyWhenToggled() {
        val stateHidden = TaskUiState(
            tasksForSelectedDate = listOf(
                task(id = 1, title = "Active"),
                task(id = 2, title = "Stored", isArchived = true),
            ),
        )
        assertEquals(listOf(1L), stateHidden.filteredTasks.map { it.id })

        val stateArchive = stateHidden.copy(showArchivedOnly = true)
        assertEquals(listOf(2L), stateArchive.filteredTasks.map { it.id })
    }

    @Test
    fun filteredTasks_appliesPlaceAndMaxDurationForSavedViewCriteria() {
        val state = TaskUiState(
            tasksForSelectedDate = listOf(
                task(
                    id = 1,
                    title = "Kısa ev",
                    placeKey = SavedPlaceKeys.HOME,
                    estimatedMinutes = 10,
                ),
                task(
                    id = 2,
                    title = "Uzun ev",
                    placeKey = SavedPlaceKeys.HOME,
                    estimatedMinutes = 30,
                ),
                task(
                    id = 3,
                    title = "Kısa iş",
                    placeKey = SavedPlaceKeys.WORK,
                    estimatedMinutes = 10,
                ),
                task(
                    id = 4,
                    title = "Süresiz",
                    placeKey = SavedPlaceKeys.HOME,
                ),
                task(
                    id = 5,
                    title = "Yeni eşleşen",
                    placeKey = SavedPlaceKeys.HOME,
                    estimatedMinutes = 15,
                ),
            ),
            placeKeyFilter = SavedPlaceKeys.HOME,
            maxEstimatedMinutesFilter = 15,
            hideCompleted = true,
        )

        assertEquals(listOf(1L, 5L), state.filteredTasks.map { it.id })
    }

    @Test
    fun filteredUpcomingAndOverdue_useSameFilterPipeline() {
        val state = TaskUiState(
            upcomingTasks = listOf(
                task(id = 10, title = "Soon", categoryId = 1),
                task(id = 11, title = "Later", categoryId = 2),
            ),
            overdueTasks = listOf(
                task(id = 20, title = "Late A", categoryId = 1, date = date.minusDays(1)),
                task(id = 21, title = "Late B", categoryId = 2, date = date.minusDays(2)),
            ),
            selectedCategoryFilter = setOf(1L),
        )

        assertEquals(listOf(10L), state.filteredUpcomingTasks.map { it.id })
        assertEquals(listOf(20L), state.filteredOverdueTasks.map { it.id })
        assertEquals(setOf(date.minusDays(1), date.minusDays(2)), state.overdueDates)
    }

    private fun task(
        id: Long,
        title: String,
        description: String = "",
        categoryId: Long = 1L,
        isStarred: Boolean = false,
        isArchived: Boolean = false,
        isCompleted: Boolean = false,
        manualOrder: Int = 0,
        date: LocalDate = this.date,
        notificationTime: LocalTime = LocalTime.of(9, 0),
        subtasks: List<SubTask> = emptyList(),
        placeKey: String? = null,
        estimatedMinutes: Int? = null,
    ): Task = Task(
        id = id,
        title = title,
        description = description,
        date = date,
        isCompleted = isCompleted,
        categoryId = categoryId,
        isStarred = isStarred,
        isArchived = isArchived,
        manualOrder = manualOrder,
        notificationTime = notificationTime,
        subtasks = subtasks,
        placeKey = placeKey,
        estimatedMinutes = estimatedMinutes,
    )
}
