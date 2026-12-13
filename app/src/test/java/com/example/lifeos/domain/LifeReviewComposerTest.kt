package com.example.lifeos.domain

import com.example.lifeos.domain.model.GtdStatus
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
}
