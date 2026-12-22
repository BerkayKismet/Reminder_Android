package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchMoveCommandRulesTest {
    private val today = LocalDate.of(2026, 12, 22)
    private val tomorrow = today.plusDays(1)

    @Test
    fun parsesTurkishMoveWithDotOrColon() {
        assertEquals(
            SearchMoveCommand("sunumu", tomorrow, LocalTime.of(14, 0)),
            SearchMoveCommandRules.parse("SUNUMU yarın 14.00’e taşı", today),
        )
        assertEquals(
            SearchMoveCommand("sunum", today, LocalTime.of(9, 30)),
            SearchMoveCommandRules.parse(" Sunum  bugün  9:30'a taşı. ", today),
        )
    }

    @Test
    fun invalidTimeAndOrdinaryQueriesAreNotCommands() {
        assertNull(SearchMoveCommandRules.parse("Sunumu yarın 24.00’e taşı", today))
        assertNull(SearchMoveCommandRules.parse("Sunumu yarın 14.60'a taşı", today))
        assertNull(SearchMoveCommandRules.parse("Sunumu yarın 14.00'e", today))
        assertNull(SearchMoveCommandRules.parse("Bu hafta kimden yanıt bekliyorum?", today))
    }

    @Test
    fun candidatesIncludeBothMatchingTasksAndExcludeIneligibleRecords() {
        val tasks = listOf(
            task(2).copy(date = tomorrow),
            task(1),
            task(3).copy(isCompleted = true),
            task(4).copy(planTime = null),
            task(5).copy(kind = LifeItemKind.EVENT),
            task(6).copy(title = "Sunum Provası"),
            task(7).copy(deletedAt = 1L),
        )
        val command = SearchMoveCommandRules.parse("Sunumu yarın 14.00’e taşı", today)!!

        assertEquals(listOf(1L, 2L), SearchMoveCommandRules.candidates(command, tasks).map(Task::id))
    }

    @Test
    fun previewKeepsDeadlineAndFindsTimedAndAllDayConflictsWithoutCountingSource() {
        val source = task(1).copy(deadlineDate = tomorrow.plusDays(2), notificationTime = LocalTime.NOON)
        val command = SearchMoveCommandRules.parse("Sunumu yarın 14.00’e taşı", today)!!
        val overlaps = task(2).copy(date = tomorrow, planTime = LocalTime.of(14, 15))
        val touchesBoundary = task(3).copy(date = tomorrow, planTime = LocalTime.of(14, 30))
        val allDay = task(4).copy(kind = LifeItemKind.EVENT, planTime = null, allDayEventDays = 2)
        val completed = overlaps.copy(id = 5, isCompleted = true)

        val preview = SearchMoveCommandRules.preview(command, source)

        assertEquals(source.deadlineDate, preview.after.deadlineDate)
        assertEquals(LocalTime.of(14, 0), preview.after.notificationTime)
        assertEquals(
            listOf(2L, 4L),
            PlanAvailabilityFinder.conflictsFor(
                preview.after,
                listOf(source, overlaps, touchesBoundary, allDay, completed),
            ).map(Task::id),
        )
    }

    private fun task(id: Long) = Task(
        id = id,
        title = "Sunum",
        date = today,
        planTime = LocalTime.NOON,
        categoryId = 1L,
    )
}
