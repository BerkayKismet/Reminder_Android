package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectMilestone
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.isOpenPrerequisite
import com.example.lifeos.domain.model.prerequisiteIds
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

fun isProjectPlanningTask(task: Task): Boolean =
    task.kind == LifeItemKind.TASK && !task.isArchived && !task.isInTrash &&
        !task.isSkipped && !task.isRepeating && task.seriesId == null

data class MilestoneTaskChange(val before: Task, val after: Task)

data class MilestonePreview(
    val projectId: Long,
    val previous: ProjectMilestone?,
    val milestone: ProjectMilestone,
    val changes: List<MilestoneTaskChange>,
)

fun previewMilestone(
    project: Project,
    tasks: List<Task>,
    draft: ProjectMilestone,
): MilestonePreview {
    require(draft.title.isNotBlank())
    val previous = project.milestones.firstOrNull { it.id == draft.id }
    val selected = tasks.filter {
        it.projectId == project.id && it.id in draft.taskIds && isProjectPlanningTask(it)
    }.sortedBy(Task::id)
    val days = previous?.let { ChronoUnit.DAYS.between(it.date, draft.date) } ?: 0L
    val changes = if (previous == null || days == 0L) emptyList() else selected
        .filter { it.isOpenPrerequisite && it.id in previous.taskIds }
        .mapNotNull { task ->
            val moved = task.date?.let { UndatedInboxRules.planOntoDate(task, it.plusDays(days)) } ?: task
            val updated = moved.copy(deadlineDate = task.deadlineDate?.plusDays(days))
            if (task == updated) null else MilestoneTaskChange(task, updated)
        }
    return MilestonePreview(
        project.id,
        previous,
        draft.copy(title = draft.title.trim(), taskIds = selected.map(Task::id)),
        changes,
    )
}

data class ProjectTemplateTask(
    val sourceId: Long,
    val title: String,
    val date: LocalDate?,
    val deadlineDate: LocalDate?,
    val planTime: LocalTime?,
    val estimatedMinutes: Int?,
    val checklist: List<String>,
    val prerequisiteIds: List<Long>,
)

data class ProjectTemplatePreview(
    val sourceId: Long,
    val title: String,
    val categoryId: Long,
    val sourceStart: LocalDate?,
    val start: LocalDate,
    val targetDate: LocalDate?,
    val tasks: List<ProjectTemplateTask>,
    val milestones: List<ProjectMilestone>,
)

fun previewProjectTemplate(
    project: Project,
    tasks: List<Task>,
    title: String,
    start: LocalDate,
): ProjectTemplatePreview {
    require(title.isNotBlank())
    val included = tasks.filter {
        it.projectId == project.id && isProjectPlanningTask(it) && !it.isPrivate
    }
    val ids = included.map(Task::id).toSet()
    val milestones = project.milestones.mapNotNull { milestone ->
        val copiedIds = milestone.taskIds.filter(ids::contains)
        milestone.copy(taskIds = copiedIds).takeIf {
            copiedIds.isNotEmpty() || milestone.taskIds.isEmpty()
        }
    }
    val sourceStart = (
        included.flatMap { listOfNotNull(it.date, it.deadlineDate) } +
            milestones.map(ProjectMilestone::date) + listOfNotNull(project.targetDate)
        ).minOrNull()
    val days = sourceStart?.let { ChronoUnit.DAYS.between(it, start) } ?: 0L
    return ProjectTemplatePreview(
        sourceId = project.id,
        title = title.trim(),
        categoryId = project.categoryId,
        sourceStart = sourceStart,
        start = start,
        targetDate = project.targetDate?.plusDays(days),
        tasks = included.sortedWith(compareBy<Task> { it.date == null }.thenBy { it.date }.thenBy { it.id })
            .map { task ->
                ProjectTemplateTask(
                    task.id, task.title, task.date?.plusDays(days), task.deadlineDate?.plusDays(days),
                    task.planTime, task.estimatedMinutes, task.subtasks.map { it.title },
                    task.prerequisiteIds.filter(ids::contains),
                )
            },
        milestones = milestones.map { it.copy(date = it.date.plusDays(days)) },
    )
}
