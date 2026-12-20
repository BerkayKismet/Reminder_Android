package com.example.lifeos.domain.model

/**
 * Reusable task blueprint for quick creation.
 */
data class TaskTemplate(
    val id: String,
    val name: String,
    val title: String,
    val description: String = "",
    val isStarred: Boolean = false,
    val categoryId: Long? = null,
    val hasNotification: Boolean = true,
    val remindBeforeOffsets: List<Int> = listOf(0),
    val isRepeating: Boolean = false,
    val repeatType: RepeatType = RepeatType.NONE,
    val repeatInterval: Int = 0,
    val subtaskTitles: List<String> = emptyList(),
    val builtIn: Boolean = false,
    val repeatOptions: RepeatOptions = RepeatOptions(),
)
