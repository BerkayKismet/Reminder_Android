package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task
import java.time.LocalDateTime

object PlanAvailabilityFinder {
    fun conflictsFor(proposed: Task, tasks: List<Task>): List<Task> {
        val start = TimeBlockPlanner.timedBlockStart(proposed) ?: return emptyList()
        val end = start.plusMinutes(proposed.plannedDurationMinutes().toLong())
        val active = activeBlocks(tasks.filterNot { it.id == proposed.id } + proposed)
        if (active.none { it.id == proposed.id }) return emptyList()
        return active.filter { other ->
            other.id != proposed.id && overlaps(other, start, end)
        }
    }

    private fun overlaps(task: Task, start: LocalDateTime, end: LocalDateTime): Boolean {
        if (task.allDayEventDays != null) {
            val first = task.eventFirstDate() ?: return false
            val last = task.eventLastDate() ?: return false
            return first.atStartOfDay() < end && start < last.plusDays(1).atStartOfDay()
        }
        val otherStart = TimeBlockPlanner.timedBlockStart(task) ?: return false
        val otherEnd = otherStart.plusMinutes(task.plannedDurationMinutes().toLong())
        return otherStart < end && start < otherEnd
    }

    private fun activeBlocks(tasks: List<Task>): List<Task> {
        val splitSourceIds = TaskPlanningRules.workPartSourceIds(tasks)
        return tasks.filterNot {
            it.isCompleted || it.isArchived || it.isSkipped || it.isInTrash || it.id in splitSourceIds
        }
    }
}
