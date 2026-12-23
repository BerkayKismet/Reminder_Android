package com.example.lifeos.domain

import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GoalPeriod
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class WeeklyGoalPlanningTest {
    private val monday = LocalDate.of(2026, 3, 2)
    private val now = monday.atTime(8, 0)
    private val project = Project(id = 7, title = "Project", categoryId = 2)
    private val goal = Goal(
        id = 1, title = "Goal", categoryId = 2, projectId = project.id,
        metricTarget = 3, startDate = monday, period = GoalPeriod.WEEKLY,
    )

    @Test
    fun planningThirdSessionDoesNotCountAsProgressUntilCompletion() {
        val first = session(1, 9).copy(loggedMinutes = 12)
        val second = session(2, 10)
        val before = summarize(listOf(first, second))
        assertEquals(3, before.neededThisWeek)
        assertEquals(listOf(first, second), before.plannedTasks)
        assertEquals(12L, before.loggedMinutes)
        assertEquals(0, before.progress.numerator)

        val third = session(3, 11)
        val planned = summarize(listOf(first, second, third))
        assertEquals(3, planned.plannedTasks.size)
        assertEquals(before.progress, planned.progress)
        assertEquals(12L, planned.loggedMinutes)

        val completed = summarize(listOf(first, second, third.copy(isCompleted = true, loggedMinutes = 26)))
        assertEquals(1, completed.progress.numerator)
        assertEquals(2, completed.neededThisWeek)
        assertEquals(38L, completed.loggedMinutes)
    }

    @Test
    fun changedCalendarRejectsOldSlotAndOffersAnotherWithinWorkingHours() {
        val availability = WorkAvailability(mapOf(
            WorkDay.Exception(monday) to listOf(WorkWindow(9 * 60, 10 * 60)),
            WorkDay.Exception(monday.plusDays(1)) to emptyList(),
        ))
        val limitedGoal = goal.copy(endDate = monday.plusDays(1))
        val before = summarize(emptyList(), availability, limitedGoal)
        val chosen = monday.atTime(9, 0)
        val next = monday.atTime(9, 30)
        assertEquals(listOf(chosen, next), before.slots)
        val event = session(4, 9).copy(projectId = null, kind = LifeItemKind.EVENT)
        val after = summarize(listOf(event), availability, limitedGoal)
        assertEquals(listOf(next), after.slots)
        assertFalse(WeeklyGoalPlanning.canSchedule(after, chosen, listOf(event), now, availability))
        assertTrue(WeeklyGoalPlanning.canSchedule(after, next, listOf(event), now, availability))
        assertFalse(WeeklyGoalPlanning.canSchedule(after, next, listOf(event), next, availability))
    }

    @Test
    fun paceIsProratedAcrossRemainingDaysAndRoundsUp() {
        val longGoal = goal.copy(metricTarget = 5, endDate = monday.plusDays(13))
        assertEquals(3, summarize(emptyList(), goal = longGoal).neededThisWeek)
        assertEquals(
            2,
            summarize(emptyList(), goal = longGoal, date = monday.plusDays(4)).neededThisWeek,
        )
    }

    private fun summarize(
        tasks: List<Task>,
        availability: WorkAvailability = WorkAvailability(),
        goal: Goal = this.goal,
        date: LocalDate = monday,
    ) = WeeklyGoalPlanning.summarize(
        listOf(goal), listOf(project), tasks, emptyList(), date.atTime(8, 0), availability,
    ).single()

    private fun session(id: Long, hour: Int) = Task(
        id = id, title = "Session", categoryId = project.categoryId, projectId = project.id,
        date = monday, planTime = LocalTime.of(hour, 0), estimatedMinutes = 30,
    )
}
