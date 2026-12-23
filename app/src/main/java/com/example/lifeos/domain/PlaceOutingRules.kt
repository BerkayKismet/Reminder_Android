package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate

data class PlaceOuting(
    val openWork: List<Task>,
    val events: List<Task>,
    val preparations: List<Task>,
)

object PlaceOutingRules {
    fun build(
        tasks: List<Task>,
        placeKey: String?,
        preparationIds: Set<Long>,
        today: LocalDate,
    ): PlaceOuting {
        val open = tasks.filter { !it.isCompleted && !it.isArchived && !it.isInTrash && !it.isSkipped }
        val work = open.filter { it.kind == LifeItemKind.TASK || it.kind == LifeItemKind.REMINDER }
            .sortedWith(compareBy<Task> { it.deadlineDate ?: it.date ?: LocalDate.MAX }.thenBy { it.id })
        val events = open.filter {
            placeKey != null && it.placeKey == placeKey && it.eventLastDate()?.isBefore(today) == false
        }.sortedWith(compareBy<Task> { it.eventFirstDate() }.thenBy { TimeBlockPlanner.timedBlockStart(it) }.thenBy { it.id })
        return PlaceOuting(
            openWork = work.filter { placeKey != null && it.placeKey == placeKey },
            events = events,
            preparations = work.filter { it.placeKey != null && it.id in preparationIds },
        )
    }
}
