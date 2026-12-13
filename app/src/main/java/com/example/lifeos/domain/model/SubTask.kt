package com.example.lifeos.domain.model

import java.util.UUID

/**
 * Checklist item belonging to a [Task].
 */
data class SubTask(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val isCompleted: Boolean = false
)
