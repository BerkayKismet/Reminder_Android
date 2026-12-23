package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PlaceOutingRulesTest {
    private val today = LocalDate.of(2026, 12, 22)
    private val work = Task(id = 1, title = "Evrak teslimi", categoryId = 1, placeKey = "work")
    private val meeting = work.copy(id = 2, title = "Toplantı", kind = LifeItemKind.EVENT, date = today)
    private val ongoing = meeting.copy(id = 3, date = today.minusDays(1), allDayEventDays = 2)
    private val home = work.copy(id = 4, placeKey = "home")

    @Test
    fun groupsOpenWorkAndCurrentOrUpcomingEventsBySavedKey() {
        val tasks = listOf(
            work, meeting, ongoing, home,
            meeting.copy(id = 5, date = today.minusDays(1)),
            work.copy(id = 6, isCompleted = true),
            work.copy(id = 7, isArchived = true),
            work.copy(id = 8, deletedAt = 1),
            work.copy(id = 9, isSkipped = true),
            work.copy(id = 10, kind = LifeItemKind.NOTE),
        )

        val outing = PlaceOutingRules.build(tasks, "work", emptySet(), today)

        assertEquals(listOf(work), outing.openWork)
        assertEquals(listOf(ongoing, meeting), outing.events)
    }

    @Test
    fun preparationsUseExistingOpenRecordsOnceAndSurviveChangingPlace() {
        val tasks = listOf(work, meeting, home, work.copy(id = 5, isCompleted = true))
        val selectedIds = emptySet<Long>() + work.id + work.id + meeting.id + 5L

        val outing = PlaceOutingRules.build(tasks, "home", selectedIds, today)

        assertEquals(listOf(home), outing.openWork)
        assertEquals(emptyList<Task>(), outing.events)
        assertEquals(listOf(work), outing.preparations)
        assertEquals(emptyList<Task>(), PlaceOutingRules.build(tasks, "home", selectedIds - work.id, today).preparations)
    }
}
