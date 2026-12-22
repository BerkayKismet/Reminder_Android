package com.example.lifeos.domain.model

import java.time.LocalDate

data class DecisionNote(
    val agenda: String = "",
    val options: String = "",
    val rationale: String = "",
    val decisions: List<DecisionEntry> = emptyList(),
    val reviewDate: LocalDate? = null,
    val reviewTaskId: Long? = null,
    val creationId: String? = null,
)

data class DecisionEntry(
    val id: String,
    val text: String,
    val responsible: String = "",
    val taskId: Long? = null,
)
