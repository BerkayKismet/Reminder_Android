package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.isHabitPausedOn
import java.time.Instant

object HabitReminderRules {
    fun isPausedAt(task: Task, millis: Long): Boolean =
        task.isHabitPausedOn(Instant.ofEpochMilli(millis).atZone(task.scheduleZone()).toLocalDate())

    fun suppressesTimedReminder(task: Task, millis: Long): Boolean =
        task.date?.let(task::isHabitPausedOn) == true || isPausedAt(task, millis)
}
