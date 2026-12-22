package com.example.lifeos.domain.model

import java.time.LocalDate

/**
 * Alan altındaki proje (Faz H).
 * Görevler [Task.projectId] ile bağlanır.
 */
data class Project(
    val id: Long = 0,
    val title: String,
    val categoryId: Long,
    val status: ProjectStatus = ProjectStatus.ACTIVE,
    val targetDate: LocalDate? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false,
    val milestones: List<ProjectMilestone> = emptyList(),
)
