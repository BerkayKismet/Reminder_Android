package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.repository.GoalRepository
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

class ArchiveProjectUseCase @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
    private val goalRepository: GoalRepository,
) {
    suspend operator fun invoke(projectId: Long, archived: Boolean = true) {
        projectRepository.archiveProject(projectId, archived)
        if (archived) {
            taskRepository.clearProjectLinks(projectId)
            goalRepository.clearProjectLinks(projectId)
        }
    }
}
