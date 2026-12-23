package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.UndatedInboxRules
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import javax.inject.Inject

sealed interface InboxTaskPlacement {
    data class Plan(val date: LocalDate) : InboxTaskPlacement
    data class Project(val projectId: Long) : InboxTaskPlacement
    data class Waiting(val personId: Long?) : InboxTaskPlacement
}

class ProcessInboxTaskUseCase @Inject constructor(
    private val tasks: TaskRepository,
    private val projects: ProjectRepository,
    private val people: PersonRepository,
) {
    suspend operator fun invoke(
        expected: Task,
        title: String,
        description: String,
        placement: InboxTaskPlacement,
    ): Boolean = tasks.withTaskTransaction {
        val current = tasks.getTaskById(expected.id) ?: return@withTaskTransaction false
        if (current != expected || !UndatedInboxRules.canProcess(current) || title.isBlank()) {
            return@withTaskTransaction false
        }
        val placed = when (placement) {
            is InboxTaskPlacement.Plan ->
                UndatedInboxRules.planOntoDate(current, placement.date).copy(hasNotification = false)
            is InboxTaskPlacement.Project -> {
                val project = projects.getProjectById(placement.projectId)
                if (project == null || project.isArchived) return@withTaskTransaction false
                current.copy(projectId = project.id, gtdStatus = GtdStatus.NEXT)
            }
            is InboxTaskPlacement.Waiting -> {
                val personId = placement.personId
                if (personId != null && people.getPersonById(personId)?.isArchived != false) {
                    return@withTaskTransaction false
                }
                current.copy(personId = personId, gtdStatus = GtdStatus.WAITING)
            }
        }
        tasks.updateTask(placed.copy(title = title.trim(), description = description.trim()))
        true
    }
}
