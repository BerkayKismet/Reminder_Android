package com.example.lifeos.domain

import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectStatus
import com.example.lifeos.domain.model.ProjectTaskColumn
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.isOpenPrerequisite
import com.example.lifeos.domain.model.prerequisiteIds
import java.time.LocalDate

data class LifeReview(
    val insight: WeeklyInsight,
    val inboxCount: Int,
    val waitingCount: Int,
    val somedayCount: Int,
    val activeProjectCount: Int,
    val stalledProjects: List<Project>,
    val blockedOpenTasks: List<Task>,
    val overdueTasks: List<Task>,
    val queue: List<LifeReviewItem>,
    val report: WeeklyAreaReport,
    val shareableReport: WeeklyAreaReport,
) {
    fun nextItem(reviewedKeys: Set<String>): LifeReviewItem? =
        queue.firstOrNull { it.key !in reviewedKeys }
}

sealed interface LifeReviewItem {
    val key: String

    data class ProjectWithoutNextStep(val project: Project) : LifeReviewItem {
        override val key: String get() = "project:${project.id}"
    }

    data class RescheduledTask(val task: Task) : LifeReviewItem {
        override val key: String get() = "task:${task.id}"
    }
}

data class WeeklyAreaReport(
    val from: LocalDate,
    val through: LocalDate,
    val areas: Map<Long, WeeklyAreaTotals>,
)

data class WeeklyAreaTotals(
    val plannedMinutes: Long,
    val loggedMinutes: Long,
    val completedCount: Int,
    val pendingCount: Int,
)

object LifeReviewComposer {
    fun compose(
        insight: WeeklyInsight,
        tasks: Collection<Task>,
        projects: Collection<Project>,
        today: LocalDate = LocalDate.now(),
    ): LifeReview {
        val open = tasks.filter {
            it.isOpenPrerequisite && it.kind != LifeItemKind.NOTE && it.kind != LifeItemKind.HABIT
        }
        val tasksById = tasks.associateBy(Task::id)
        val blockedOpen = open.filter { task ->
            task.prerequisiteIds.any { tasksById[it]?.isOpenPrerequisite == true }
        }
        val blockedIds = blockedOpen.mapTo(hashSetOf(), Task::id)
        val overdue = open.filter { it.date?.isBefore(today) == true }
        val activeProjects = projects.filter { !it.isArchived && it.status == ProjectStatus.ACTIVE }
        val openProjectIds = open.mapNotNullTo(hashSetOf(), Task::projectId)
        val projectsWithNextStep = open.asSequence()
            .filter { ProjectTaskColumn.contains(it) && ProjectTaskColumn.of(it) == ProjectTaskColumn.NEXT }
            .filterNot { it.id in blockedIds }
            .mapNotNull(Task::projectId)
            .toSet()
        val stalled = activeProjects.filter {
            it.id !in openProjectIds || it.targetDate?.isBefore(today) == true
        }
        val queue = buildList {
            activeProjects.filter { it.id !in projectsWithNextStep }.sortedBy(Project::id)
                .forEach { add(LifeReviewItem.ProjectWithoutNextStep(it)) }
            open.filter { it.kind == LifeItemKind.TASK && it.rescheduleCount >= 2 }.sortedBy(Task::id)
                .forEach { add(LifeReviewItem.RescheduledTask(it)) }
        }
        val from = today.minusDays(6)
        val weekTasks = tasks.filter {
            val date = it.date
            date != null && date in from..today &&
                (it.kind == LifeItemKind.TASK || it.kind == LifeItemKind.EVENT) &&
                !it.isArchived && !it.isSkipped && !it.isInTrash
        }
        return LifeReview(
            insight = insight,
            inboxCount = open.count { it.gtdStatus == GtdStatus.INBOX },
            waitingCount = open.count { it.gtdStatus == GtdStatus.WAITING },
            somedayCount = open.count { it.gtdStatus == GtdStatus.SOMEDAY },
            activeProjectCount = activeProjects.size,
            stalledProjects = stalled.take(5),
            blockedOpenTasks = blockedOpen.take(8),
            overdueTasks = overdue.sortedBy(Task::date).take(8),
            queue = queue,
            report = areaReport(from, today, weekTasks),
            shareableReport = areaReport(from, today, weekTasks.filterNot(Task::isPrivate)),
        )
    }

    private fun areaReport(from: LocalDate, through: LocalDate, tasks: List<Task>) =
        WeeklyAreaReport(from, through, tasks.groupBy(Task::categoryId).mapValues { (_, areaTasks) ->
            val completedCount = areaTasks.count(Task::isCompleted)
            WeeklyAreaTotals(
                plannedMinutes = areaTasks.sumOf { (it.estimatedMinutes ?: 0).toLong() },
                loggedMinutes = areaTasks.sumOf { it.loggedMinutes.toLong() },
                completedCount = completedCount,
                pendingCount = areaTasks.size - completedCount,
            )
        })
}
