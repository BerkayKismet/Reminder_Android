package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.ProjectTaskColumn
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.isOpenPrerequisite
import com.example.lifeos.domain.model.prerequisiteIds
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class EveningPreparationReason { FIRST_EVENT, DEADLINE, FOLLOW_UP }

data class EveningPreparation(
    val task: Task,
    val reasons: Set<EveningPreparationReason>,
    val eventTitle: String?,
)

/**
 * Akşam kapanışı kartı / sheet görünürlük kuralları (30 sn ritüel).
 */
object EveningWindDownRules {
    val START_TIME: LocalTime = LocalTime.of(18, 0)

    fun preparations(tasks: List<Task>, today: LocalDate): List<EveningPreparation> {
        val tomorrow = today.plusDays(1)
        val open = tasks.filter(Task::isOpenPrerequisite)
        val firstEvent = open.asSequence()
            .filter { it.eventFirstDate() == tomorrow }
            .minWithOrNull(
                compareBy<Task> { TimeBlockPlanner.timedBlockStart(it)?.toLocalTime() ?: LocalTime.MIN }
                    .thenBy { it.id },
            )
        val linkedIds = firstEvent?.let { event ->
            (event.prerequisiteIds + event.decisionNote?.decisions.orEmpty().mapNotNull { it.taskId }).toSet()
        }.orEmpty()

        return open.mapNotNull { task ->
            if (!canMoveToEvening(task, today)) return@mapNotNull null
            val linked = task.id in linkedIds || (firstEvent != null && task.decisionSourceId == firstEvent.id)
            val reasons = buildSet {
                if (linked) add(EveningPreparationReason.FIRST_EVENT)
                if (task.kind == LifeItemKind.TASK && task.date == null &&
                    task.deadlineDate?.let { it <= tomorrow } == true
                ) add(EveningPreparationReason.DEADLINE)
                if (ProjectTaskColumn.hasFollowUp(task) && task.date?.let { it <= tomorrow } == true) {
                    add(EveningPreparationReason.FOLLOW_UP)
                }
            }
            if (reasons.isEmpty()) null else EveningPreparation(task, reasons, firstEvent?.title.takeIf { linked })
        }.sortedWith(compareBy<EveningPreparation> { it.reasons.first() }.thenBy { it.task.id })
    }

    internal fun canMoveToEvening(
        task: Task,
        today: LocalDate,
    ): Boolean {
        if (!task.isOpenPrerequisite ||
            (task.kind != LifeItemKind.TASK && task.kind != LifeItemKind.REMINDER)
        ) return false
        val block: LocalDateTime? = TimeBlockPlanner.timedBlockStart(task)
        return block == null || block.toLocalDate() != today || block.toLocalTime().isBefore(START_TIME)
    }

    fun shouldOffer(
        hasOpenWork: Boolean,
        dismissedEpochDay: Long?,
        today: LocalDate = LocalDate.now(),
        now: LocalTime = LocalTime.now(),
    ): Boolean {
        return hasOpenWork &&
            !now.isBefore(START_TIME) &&
            (dismissedEpochDay != today.toEpochDay())
    }
}
