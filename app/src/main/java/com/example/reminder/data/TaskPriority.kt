package com.example.reminder.data

import androidx.compose.ui.graphics.Color

enum class TaskPriority(
    val displayName: String,
    val color: Color,
    val order: Int
) {
    HIGH("Yüksek", Color(0xFFFF5722), 3),
    MEDIUM("Orta", Color(0xFFFF9800), 2),
    LOW("Düşük", Color(0xFF4CAF50), 1),
    NONE("Öncelik Yok", Color(0xFF9E9E9E), 0);

    companion object {
        fun fromString(priority: String): TaskPriority {
            return values().find { it.name == priority } ?: NONE
        }
        
        fun getAllPriorities(): List<TaskPriority> {
            return values().toList()
        }
    }
}
