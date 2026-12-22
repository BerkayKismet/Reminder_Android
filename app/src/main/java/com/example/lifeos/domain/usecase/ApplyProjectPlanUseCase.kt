package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.MilestonePreview
import com.example.lifeos.domain.ProjectTemplatePreview
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.previewMilestone
import com.example.lifeos.domain.previewProjectTemplate
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.TaskRepository
import java.util.UUID
import javax.inject.Inject

class ProjectPlanChangedException : IllegalStateException()

class ApplyProjectPlanUseCase @Inject constructor(
    private val projects: ProjectRepository,
    private val tasks: TaskRepository,
) {
    suspend fun saveMilestone(preview: MilestonePreview): List<Task> = tasks.withTaskTransaction {
        val project = activeProject(preview.projectId)
        val current = previewMilestone(project, tasks.getTasksByProjectId(project.id), preview.milestone)
        if (current != preview) throw ProjectPlanChangedException()

        val milestone = current.milestone
        val selectedIds = milestone.taskIds.toSet()
        val milestones = project.milestones.filterNot { it.id == milestone.id }.map {
            it.copy(taskIds = it.taskIds - selectedIds)
        } + milestone
        val updated = current.changes.map { it.after }
        updated.forEach { tasks.updateTask(it) }
        projects.updateProject(project.copy(milestones = milestones))
        updated
    }

    suspend fun removeMilestone(projectId: Long, milestoneId: String) = tasks.withTaskTransaction {
        val project = activeProject(projectId)
        projects.updateProject(project.copy(milestones = project.milestones.filterNot { it.id == milestoneId }))
    }

    suspend fun createFromTemplate(preview: ProjectTemplatePreview): Long = tasks.withTaskTransaction {
        val source = activeProject(preview.sourceId)
        val current = previewProjectTemplate(
            source, tasks.getTasksByProjectId(source.id), preview.title, preview.start,
        )
        if (current != preview) throw ProjectPlanChangedException()

        val draft = Project(title = current.title, categoryId = current.categoryId, targetDate = current.targetDate)
        val id = projects.insertProject(draft)
        val copies = current.tasks.associate { template ->
            template.sourceId to tasks.insertTask(
                Task(
                    title = template.title,
                    date = template.date,
                    deadlineDate = template.deadlineDate,
                    planTime = template.planTime,
                    estimatedMinutes = template.estimatedMinutes,
                    categoryId = draft.categoryId,
                    projectId = id,
                    hasNotification = false,
                    subtasks = template.checklist.map { SubTask(title = it) },
                ),
            )
        }
        current.tasks.filter { it.prerequisiteIds.isNotEmpty() }.forEach { template ->
            val ids = template.prerequisiteIds.map { copies.getValue(it).id }
            tasks.updateTask(
                copies.getValue(template.sourceId).copy(
                    blockedByTaskId = ids.first(),
                    additionalPrerequisiteIds = ids.drop(1),
                ),
            )
        }
        projects.updateProject(
            draft.copy(
                id = id,
                milestones = current.milestones.map { milestone ->
                    milestone.copy(
                        id = UUID.randomUUID().toString(),
                        taskIds = milestone.taskIds.map { copies.getValue(it).id },
                    )
                },
            ),
        )
        id
    }

    private suspend fun activeProject(projectId: Long): Project =
        projects.getProjectById(projectId)?.takeUnless(Project::isArchived)
            ?: throw ProjectPlanChangedException()
}
