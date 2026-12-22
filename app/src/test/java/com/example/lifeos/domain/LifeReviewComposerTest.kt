package com.example.lifeos.domain

import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectStatus
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LifeReviewComposerTest {

    @Test
    fun composeCountsGtdAndBlockedTasks() {
        val today = LocalDate.of(2026, 4, 10)
        val blocker = Task(
            id = 1,
            title = "Blokör",
            date = today.minusDays(1),
            categoryId = 1,
            gtdStatus = GtdStatus.NEXT,
        )
        val blocked = Task(
            id = 2,
            title = "Bağımlı",
            date = today,
            categoryId = 1,
            gtdStatus = GtdStatus.WAITING,
            blockedByTaskId = 1,
        )
        val inbox = Task(
            id = 3,
            title = "Inbox",
            date = today,
            categoryId = 1,
            gtdStatus = GtdStatus.INBOX,
        )
        val project = Project(
            id = 5,
            title = "Boş proje",
            categoryId = 1,
            status = ProjectStatus.ACTIVE,
        )
        val insight = WeeklyInsight(
            completedCount = 1,
            openCount = 3,
            overdueCount = 1,
            habitStreakDays = 2,
        )

        val review = LifeReviewComposer.compose(
            insight = insight,
            tasks = listOf(blocker, blocked, inbox),
            projects = listOf(project),
            today = today,
        )

        assertEquals(1, review.inboxCount)
        assertEquals(1, review.waitingCount)
        assertEquals(1, review.activeProjectCount)
        assertTrue(review.stalledProjects.any { it.id == 5L })
        assertEquals(1, review.blockedOpenTasks.size)
        assertEquals(2L, review.blockedOpenTasks.first().id)
    }

    @Test
    fun reviewResumesFromFirstUnreviewedEligibleItem() {
        val projects = listOf(
            Project(id = 3, title = "Etkin adımlı", categoryId = 1),
            Project(id = 2, title = "Bağımlı adımlı", categoryId = 1),
            Project(id = 1, title = "Bekleyen", categoryId = 1),
            Project(id = 4, title = "Arşiv", categoryId = 1, isArchived = true),
        )
        val task = Task(id = 1, title = "İş", categoryId = 1, rescheduleCount = 2)
        val tasks = listOf(
            task,
            task.copy(id = 2, projectId = 1, gtdStatus = GtdStatus.WAITING, rescheduleCount = 1),
            task.copy(id = 3, projectId = 3, gtdStatus = GtdStatus.NEXT, rescheduleCount = 0),
            task.copy(id = 4, projectId = 2, gtdStatus = GtdStatus.NEXT, blockedByTaskId = 1, rescheduleCount = 0),
            task.copy(id = 5, isSkipped = true),
            task.copy(id = 6, deletedAt = 1),
            task.copy(id = 7, isCompleted = true),
        )
        val today = LocalDate.of(2026, 4, 10)
        val insight = WeeklyInsight(0, 0, 0, 0)
        val review = LifeReviewComposer.compose(insight, tasks, projects, today)

        assertEquals(listOf("project:1", "project:2", "task:1"), review.queue.map { it.key })
        assertEquals("project:1", review.nextItem(emptySet())?.key)
        assertEquals("project:1", review.nextItem(setOf("task:1"))?.key)
        assertEquals("project:2", review.nextItem(setOf("project:1"))?.key)
        assertEquals("task:1", review.nextItem(setOf("project:1", "project:2"))?.key)
        assertEquals(null, review.nextItem(review.queue.map { it.key }.toSet()))

        val resumed = LifeReviewComposer.compose(
            insight, tasks.reversed().filterNot { it.id == 1L }, projects.reversed(), today,
        )
        assertEquals(null, resumed.nextItem(setOf("project:1", "project:2", "obsolete")))
    }

    @Test
    fun comparesAreasWithinInclusiveWeekAndOmitsPrivateRecordsFromSharedTotals() {
        val today = LocalDate.of(2026, 4, 10)
        val task = Task(
            id = 1, title = "İş", categoryId = 1, date = today.minusDays(6),
            estimatedMinutes = 30, loggedMinutes = 20, isCompleted = true,
        )
        val tasks = listOf(
            task,
            task.copy(id = 2, date = today, isCompleted = false, estimatedMinutes = null),
            task.copy(id = 3, date = today, kind = LifeItemKind.EVENT, categoryId = 2),
            task.copy(id = 4, date = today, isPrivate = true),
            task.copy(id = 5, date = today, isPrivate = true, categoryId = 3),
            task.copy(id = 6, date = today.minusDays(7)),
            task.copy(id = 7, date = today.plusDays(1)),
            task.copy(id = 8, kind = LifeItemKind.HABIT),
            task.copy(id = 9, isArchived = true),
            task.copy(id = 10, deletedAt = 1),
            task.copy(id = 11, isSkipped = true),
            task.copy(id = 12, date = null),
        )

        val review = LifeReviewComposer.compose(WeeklyInsight(0, 0, 0, 0), tasks, emptyList(), today)

        assertEquals(today.minusDays(6), review.report.from)
        assertEquals(today, review.report.through)
        assertEquals(WeeklyAreaTotals(60, 60, 2, 1), review.report.areas[1])
        assertEquals(WeeklyAreaTotals(30, 20, 1, 0), review.report.areas[2])
        assertEquals(WeeklyAreaTotals(30, 40, 1, 1), review.shareableReport.areas[1])
        assertEquals(setOf(1L, 2L), review.shareableReport.areas.keys)
    }
}
