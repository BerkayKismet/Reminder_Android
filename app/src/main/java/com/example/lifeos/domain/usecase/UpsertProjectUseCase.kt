package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectStatus
import com.example.lifeos.domain.repository.ProjectRepository
import java.time.LocalDate
import javax.inject.Inject

data class UpsertProjectParams(
    val existingId: Long = 0,
    val title: String,
    val categoryId: Long,
    val status: ProjectStatus = ProjectStatus.ACTIVE,
    val targetDate: LocalDate? = null,
    val notes: String? = null,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

class UpsertProjectUseCase @Inject constructor(
    private val projectRepository: ProjectRepository,
) {
    suspend operator fun invoke(params: UpsertProjectParams): Project {
        val title = params.title.trim()
        require(title.isNotEmpty()) { "Proje başlığı boş olamaz" }
        val draft = Project(
            id = params.existingId,
            title = title,
            categoryId = params.categoryId,
            status = params.status,
            targetDate = params.targetDate,
            notes = params.notes?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = params.createdAt,
            isArchived = params.isArchived,
        )
        return if (params.existingId == 0L) {
            val id = projectRepository.insertProject(draft)
            draft.copy(id = id)
        } else {
            projectRepository.updateProjectDetails(draft)
            draft
        }
    }
}
