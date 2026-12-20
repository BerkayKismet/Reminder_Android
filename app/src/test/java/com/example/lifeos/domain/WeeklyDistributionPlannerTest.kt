package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class WeeklyDistributionPlannerTest {
    private val today = LocalDate.of(2026, 12, 21)
    private val now = today.atTime(8, 0)
    private val first = overdue(1).copy(planTime = LocalTime.of(9, 0))
    private val second = overdue(2)

    @Test
    fun previewSkipsOccupiedIntervalsAndListsTasksThatDoNotFit() {
        val allDay = Task(
            id = 3, title = "All day", date = today.minusDays(1), categoryId = 1,
            kind = LifeItemKind.EVENT, allDayEventDays = 2,
        )
        val timed = Task(
            id = 4, title = "Meeting", date = today.plusDays(1), categoryId = 1,
            kind = LifeItemKind.EVENT, planTime = LocalTime.of(9, 0), estimatedMinutes = 60,
        )
        val tooLong = overdue(5).copy(estimatedMinutes = 721)
        val unselected = overdue(6)
        val tasks = listOf(first, second, allDay, timed, tooLong, unselected)
        val preview = WeeklyDistributionPlanner.preview(tasks, setOf(1, 2, 5), now)

        assertEquals(listOf(1L, 2L), preview.placements.map { it.task.id })
        assertEquals(today.plusDays(1).atTime(10, 0), preview.placements[0].interval.start)
        assertEquals(today.plusDays(1).atTime(10, 30), preview.placements[1].interval.start)
        assertEquals(listOf(tooLong), preview.unplaced)
        assertEquals(today.minusDays(1), first.date)
    }

    @Test
    fun confirmationUsesDisplayedSlotsAndPreservesIndependentReminderAndDeadline() {
        val independent = second.copy(notificationTime = LocalTime.of(17, 0), deadlineDate = today)
        val tasks = listOf(first, independent)
        val preview = WeeklyDistributionPlanner.preview(tasks, setOf(1, 2), now)
        val updated = requireNotNull(WeeklyDistributionPlanner.confirmedUpdates(tasks, preview, now))

        assertEquals(today, updated[0].date)
        assertEquals(LocalTime.of(9, 0), updated[0].planTime)
        assertEquals(1, updated[0].rescheduleCount)
        assertEquals(LocalTime.of(9, 30), updated[1].planTime)
        assertEquals(LocalTime.of(17, 0), updated[1].notificationTime)
        assertEquals(today, updated[1].deadlineDate)
        assertNull(WeeklyDistributionPlanner.confirmedUpdates(updated, preview, now))
    }

    @Test
    fun confirmationRejectsNewConflictsAndUpdatedSourcesAndCanBePreviewedAgain() {
        val tasks = listOf(first, second)
        val preview = WeeklyDistributionPlanner.preview(tasks, setOf(1, 2), now)
        val conflict = overdue(3).copy(date = today, planTime = LocalTime.of(9, 30))
        val changed = tasks + conflict

        assertNull(WeeklyDistributionPlanner.confirmedUpdates(changed, preview, now))
        assertNull(WeeklyDistributionPlanner.confirmedUpdates(listOf(first, second.copy(isCompleted = true)), preview, now))
        assertNull(WeeklyDistributionPlanner.confirmedUpdates(tasks, preview, today.atTime(9, 1)))
        val refreshed = WeeklyDistributionPlanner.preview(changed, setOf(1, 2), now)
        val updated = requireNotNull(WeeklyDistributionPlanner.confirmedUpdates(changed, refreshed, now))
        assertEquals(listOf(LocalTime.of(9, 0), LocalTime.of(10, 0)), updated.map { it.planTime })
    }

    @Test
    fun recurringTasksAreIneligibleAndTheSearchStopsAfterSevenDays() {
        val recurring = first.copy(isRepeating = true)
        val fullWeek = Task(
            id = 3, title = "All week", date = today, categoryId = 1,
            kind = LifeItemKind.EVENT, allDayEventDays = 7,
        )

        assertFalse(WeeklyDistributionPlanner.canDistribute(recurring, today))
        val preview = WeeklyDistributionPlanner.preview(listOf(recurring, second, fullWeek), setOf(2), now)
        assertEquals(emptyList<WeeklyPlacement>(), preview.placements)
        assertEquals(listOf(second), preview.unplaced)
    }

    @Test
    fun sameDayPreviewLeavesTimeToConfirmAndMovesLinkedReminder() {
        val currentTime = today.atTime(9, 55)
        val tasks = listOf(first)
        val preview = WeeklyDistributionPlanner.preview(tasks, setOf(1), currentTime)
        val updated = requireNotNull(
            WeeklyDistributionPlanner.confirmedUpdates(tasks, preview, currentTime.plusMinutes(2)),
        ).single()

        assertEquals(LocalTime.of(10, 0), updated.planTime)
        assertEquals(LocalTime.of(10, 0), updated.notificationTime)
    }

    @Test
    fun dailyCapacityAccountsForUnscheduledTasksAndIsRecheckedOnConfirmation() {
        val existing = overdue(3).copy(date = today, estimatedMinutes = 45)
        val tasks = listOf(first, second, existing)
        val preview = WeeklyDistributionPlanner.preview(tasks, setOf(1, 2), now, dailyCapacityMinutes = 60)

        assertEquals(List(2) { today.plusDays(1) }, preview.placements.map { it.interval.start.toLocalDate() })
        val extra = overdue(4).copy(date = today.plusDays(1))
        assertNull(WeeklyDistributionPlanner.confirmedUpdates(tasks + extra, preview, now))
    }

    private fun overdue(id: Long) = Task(
        id = id, title = "Task ${id}", date = today.minusDays(1), categoryId = 1,
    )
}
