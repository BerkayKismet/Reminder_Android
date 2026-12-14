package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.LocalTime

object TaskDueStatus {

    fun isOverdue(
        task: Task,
        today: LocalDate = LocalDate.now(),
        now: LocalTime = LocalTime.now()
    ): Boolean {
        if (task.isCompleted) return false
        val date = task.date ?: return false
        if (date.isBefore(today)) return true
        if (date.isAfter(today)) return false
        if (!task.hasNotification) return false
        return !task.notificationTime.isAfter(now)
    }
}
