package com.example.lifeos.domain.model

import java.time.LocalDate

data class ProjectMilestone(
    val id: String,
    val title: String,
    val date: LocalDate,
    val taskIds: List<Long> = emptyList(),
)
