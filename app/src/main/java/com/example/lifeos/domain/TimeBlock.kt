package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalTime


data class TimeBlock(
    val task: Task,
    val start: LocalTime,
    val end: LocalTime,
    val minutes: Int,
)

object TimeBlockPlanner {
    fun blocksForDay(tasks: List<Task>): List<TimeBlock> {
        return tasks
            .filter {
                !it.isArchived &&
                    UndatedInboxRules.canAppearInTimeBlocks(it) &&
                    (it.kind == LifeItemKind.TASK ||
                        it.kind == LifeItemKind.EVENT ||
                        it.kind == LifeItemKind.REMINDER)
            }
            .mapNotNull { task ->
                val start = task.planTime ?: return@mapNotNull null
                val minutes = task.estimatedMinutes?.takeIf { it > 0 }
                    ?: if (task.kind == LifeItemKind.EVENT) 60 else 30
                val end = start.plusMinutes(minutes.toLong())
                TimeBlock(task = task, start = start, end = end, minutes = minutes)
            }
            .sortedBy { it.start }
    }
}
