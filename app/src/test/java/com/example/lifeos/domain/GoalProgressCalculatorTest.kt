package com.example.lifeos.domain

import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GoalPeriod
import com.example.lifeos.domain.model.GoalStatus
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectStatus
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GoalProgressCalculatorTest {

    @Test
    fun habitLinked_usesCompletionsAgainstTarget() {
        val goal = Goal(
            id = 1,
            title = "Su",
            categoryId = 10,
            linkedHabitId = 5,
            metricTarget = 3,
            period = GoalPeriod.WEEKLY,
            startDate = LocalDate.of(2026, 12, 1),
        )
        val logs = listOf(
            HabitCompletion(habitId = 5, date = LocalDate.of(2026, 12, 1), count = 1),
            HabitCompletion(habitId = 5, date = LocalDate.of(2026, 12, 2), count = 1),
        )
        val progress = GoalProgressCalculator.progress(goal, habitCompletions = logs)
        assertEquals(2, progress.numerator)
        assertEquals(3, progress.denominator)
        assertFalse(progress.isAchieved)
    }

    @Test
    fun projectLinked_usesCompletedTasks() {
        val goal = Goal(
            id = 2,
            title = "Taşı",
            categoryId = 10,
            projectId = 7,
            startDate = LocalDate.of(2026, 1, 1),
        )
        val tasks = listOf(
            task(id = 1, projectId = 7, completed = true),
            task(id = 2, projectId = 7, completed = false),
            task(id = 3, projectId = 7, completed = true),
        )
        val progress = GoalProgressCalculator.progress(goal, projectTasks = tasks)
        assertEquals(2, progress.numerator)
        assertEquals(3, progress.denominator)
        assertFalse(progress.isAchieved)
    }

    @Test
    fun manualMetric_usesCurrentValue() {
        val goal = Goal(
            id = 3,
            title = "Kitap",
            categoryId = 10,
            metricTarget = 10,
            currentValue = 10,
            startDate = LocalDate.of(2026, 1, 1),
        )
        val progress = GoalProgressCalculator.progress(goal)
        assertTrue(progress.isAchieved)
        assertEquals(1f, progress.ratio, 0.001f)
    }

    @Test
    fun achievedStatus_isFullProgress() {
        val goal = Goal(
            id = 4,
            title = "Bitti",
            categoryId = 10,
            status = GoalStatus.ACHIEVED,
            startDate = LocalDate.of(2026, 1, 1),
        )
        val progress = GoalProgressCalculator.progress(goal)
        assertTrue(progress.isAchieved)
        assertEquals(1f, progress.ratio, 0.001f)
    }

    @Test
    fun openProjectsForArea_skipsDoneAndArchived() {
        val projects = listOf(
            Project(id = 1, title = "A", categoryId = 10, status = ProjectStatus.ACTIVE),
            Project(id = 2, title = "B", categoryId = 10, status = ProjectStatus.DONE),
            Project(id = 3, title = "C", categoryId = 10, isArchived = true),
            Project(id = 4, title = "D", categoryId = 99, status = ProjectStatus.ACTIVE),
        )
        assertEquals(1, GoalProgressCalculator.openProjectsForArea(10, projects))
    }

    private fun task(id: Long, projectId: Long, completed: Boolean): Task = Task(
        id = id,
        title = "t$id",
        date = LocalDate.of(2026, 12, 10),
        categoryId = 10,
        isCompleted = completed,
        kind = LifeItemKind.TASK,
        projectId = projectId,
    )
}
