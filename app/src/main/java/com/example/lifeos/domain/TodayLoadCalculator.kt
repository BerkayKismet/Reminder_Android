package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task

data class TodayLoadSummary(
    val estimatedMinutes: Int,
    val tasksWithEstimate: Int,
    val openTimedTasks: Int,
) {
    val hasAnyEstimate: Boolean
        get() = tasksWithEstimate > 0
}

/** Bugünün açık zamanlı öğeleri için tahmini yük (dakika). */
object TodayLoadCalculator {
    fun summarize(tasks: Collection<Task>): TodayLoadSummary {
        val openTimed = tasks.filter {
            !it.isCompleted &&
                !it.isArchived &&
                (it.kind == LifeItemKind.TASK || it.kind == LifeItemKind.EVENT)
        }
        val withEstimate = openTimed.mapNotNull { it.estimatedMinutes?.takeIf { m -> m > 0 } }
        return TodayLoadSummary(
            estimatedMinutes = withEstimate.sum(),
            tasksWithEstimate = withEstimate.size,
            openTimedTasks = openTimed.size,
        )
    }
}
