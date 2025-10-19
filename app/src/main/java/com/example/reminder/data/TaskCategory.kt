package com.example.reminder.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.compose.ui.graphics.Color

@Entity(tableName = "categories")
data class TaskCategory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val color: Long,
    val icon: String = "📋"
)

object CategoryDefaults {
    fun getDefaultColor(): Long = Color(0xFF2196F3).value.toLong()

    fun getColorFromLong(colorValue: Long): Color = Color(colorValue.toULong())

    fun getPredefinedColors(): List<Color> {
        return listOf(
            Color(0xFFF44336), // Red
            Color(0xFFE91E63), // Pink
            Color(0xFF9C27B0), // Purple
            Color(0xFF673AB7), // Deep Purple
            Color(0xFF3F51B5), // Indigo
            Color(0xFF2196F3), // Blue
            Color(0xFF03A9F4), // Light Blue
            Color(0xFF00BCD4), // Cyan
            Color(0xFF009688), // Teal
            Color(0xFF4CAF50), // Green
            Color(0xFFFF9800), // Orange
            Color(0xFF795548), // Brown
            Color(0xFF607D8B)  // Blue Grey
        )
    }
}
