package com.example.reminder.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskCategory::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["categoryId"])]
)
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val taskItem: String,
    val date: LocalDate,
    val isCompleted: Boolean = false,
    val isRepeating: Boolean = false,
    val repeatInterval: Int = 0,
    val repeatType: RepeatType = RepeatType.NONE,
    val createdAt: Long = System.currentTimeMillis(),
    val notificationTime: LocalTime = LocalTime.of(9, 0),
    val hasNotification: Boolean = true,
    val categoryId: Long,
    val priority: Priority = Priority.NONE
)
