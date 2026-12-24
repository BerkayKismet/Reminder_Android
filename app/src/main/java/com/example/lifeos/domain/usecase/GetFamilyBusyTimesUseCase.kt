package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.TaskPlanningRules
import com.example.lifeos.domain.TimeBlockPlanner
import com.example.lifeos.domain.model.BusyMinutes
import com.example.lifeos.domain.model.FamilyCalendarDay
import com.example.lifeos.domain.plannedDurationMinutes
import com.example.lifeos.domain.repository.TaskRepository
import java.time.Duration
import javax.inject.Inject

class GetFamilyBusyTimesUseCase @Inject constructor(private val tasks: TaskRepository) {
    suspend operator fun invoke(day: FamilyCalendarDay): List<BusyMinutes> {
        val all = tasks.getAllTasks()
        val splitSources = TaskPlanningRules.workPartSourceIds(all)
        val active = all.filterNot {
            it.isCompleted || it.isArchived || it.isInTrash || it.isSkipped || it.id in splitSources
        }
        val start = day.date.atStartOfDay()
        val end = start.plusDays(1)
        val timed = active.mapNotNull { task ->
            val begins = TimeBlockPlanner.timedBlockStart(task, day.zone) ?: return@mapNotNull null
            val from = maxOf(start, begins)
            val until = minOf(end, begins.plusMinutes(task.plannedDurationMinutes().toLong()))
            if (from >= until) return@mapNotNull null
            val startMinute = Duration.between(start, from).toMinutes().toInt()
            val endMinute = Duration.between(start, until).toMinutes().toInt()
            val roundedEnd = if (until.second == 0 && until.nano == 0) endMinute else endMinute + 1
            BusyMinutes(startMinute, roundedEnd)
        }
        val allDay = TimeBlockPlanner.allDayEventsForDay(active, day.date)
        return (timed + if (allDay.isEmpty()) emptyList() else listOf(BusyMinutes(0, 1440)))
            .distinct().sortedWith(compareBy(BusyMinutes::start, BusyMinutes::end))
    }
}
