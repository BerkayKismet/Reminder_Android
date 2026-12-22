package com.example.lifeos.domain

import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectStatus
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.isOpenPrerequisite
import com.example.lifeos.domain.model.prerequisiteIds
import java.time.LocalDate

/**
 * Haftalık life review sihirbazı — mevcut [WeeklyInsight] ile birleşir.
 */
data class LifeReview(
    val insight: WeeklyInsight,
    val inboxCount: Int,
    val waitingCount: Int,
    val somedayCount: Int,
    val activeProjectCount: Int,
    val stalledProjects: List<Project>,
    val blockedOpenTasks: List<Task>,
    val overdueTasks: List<Task>,
) {
    val stepCount: Int get() = 4
}

object LifeReviewComposer {
    fun compose(
        insight: WeeklyInsight,
        tasks: Collection<Task>,
        projects: Collection<Project>,
        today: LocalDate = LocalDate.now(),
    ): LifeReview {
        val open = tasks.filter {
            !it.isCompleted &&
                !it.isArchived &&
                it.kind != LifeItemKind.NOTE &&
                it.kind != LifeItemKind.HABIT
        }
        val tasksById = tasks.associateBy { it.id }
        val blockedOpen = open.filter { task ->
            task.prerequisiteIds.any { tasksById[it]?.isOpenPrerequisite == true }
        }
        val overdue = open.filter { date -> date.date?.isBefore(today) == true }
        val activeProjects = projects.filter { !it.isArchived && it.status == ProjectStatus.ACTIVE }
        val stalled = activeProjects.filter { project ->
            val linked = open.any { it.projectId == project.id }
            !linked || project.targetDate?.isBefore(today) == true
        }
        return LifeReview(
            insight = insight,
            inboxCount = open.count { it.gtdStatus == GtdStatus.INBOX },
            waitingCount = open.count { it.gtdStatus == GtdStatus.WAITING },
            somedayCount = open.count { it.gtdStatus == GtdStatus.SOMEDAY },
            activeProjectCount = activeProjects.size,
            stalledProjects = stalled.take(5),
            blockedOpenTasks = blockedOpen.take(8),
            overdueTasks = overdue.sortedBy { it.date ?: LocalDate.MAX }.take(8),
        )
    }
}
