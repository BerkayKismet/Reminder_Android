package com.example.lifeos.domain.model

import java.time.LocalDate

/** Both boundary dates are included. */
data class HabitPause(val start: LocalDate, val end: LocalDate) {
    init {
        require(start <= end)
    }

    operator fun contains(date: LocalDate): Boolean = date in start..end
}

val Task.supportsHabitPause: Boolean
    get() = kind == LifeItemKind.HABIT && !isMedication

fun Task.isHabitPausedOn(date: LocalDate): Boolean =
    supportsHabitPause && habitPauses.any { date in it }

fun Task.withHabitPause(pause: HabitPause?, today: LocalDate): Task {
    require(supportsHabitPause && !isArchived && !isInTrash)
    if (pause != null) {
        require(pause.start >= today && habitPauses.none { it.end >= today })
        return copy(habitPauses = habitPauses + pause)
    }
    return copy(
        habitPauses = habitPauses.mapNotNull {
            when {
                it.end < today -> it
                it.start < today -> it.copy(end = today.minusDays(1))
                else -> null
            }
        },
    )
}
