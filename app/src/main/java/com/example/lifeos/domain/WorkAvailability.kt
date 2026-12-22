package com.example.lifeos.domain

import java.time.DayOfWeek
import java.time.LocalDate

/** Minutes from local midnight. An end of 1440 denotes the next midnight. */
data class WorkWindow(val startMinute: Int, val endMinute: Int) {
    init {
        require(startMinute in 0 until endMinute && endMinute <= 1440)
    }

    val minutes: Int get() = endMinute - startMinute

    fun on(date: LocalDate): PlanInterval = PlanInterval(
        date.atStartOfDay().plusMinutes(startMinute.toLong()),
        date.atStartOfDay().plusMinutes(endMinute.toLong()),
    )
}

sealed interface WorkDay {
    data class Weekly(val weekday: DayOfWeek) : WorkDay
    data class Exception(val date: LocalDate) : WorkDay
}

data class WorkAvailability(val rules: Map<WorkDay, List<WorkWindow>> = emptyMap()) {
    init {
        require(rules.values.all(::validWindows))
    }

    /** Null uses the caller's default. An empty list explicitly closes the day. */
    fun windowsOn(date: LocalDate): List<WorkWindow>? =
        (rules[WorkDay.Exception(date)] ?: rules[WorkDay.Weekly(date.dayOfWeek)])
            ?.sortedBy { it.startMinute }
            ?.fold(mutableListOf<WorkWindow>()) { merged, next ->
                val previous = merged.lastOrNull()
                if (previous != null && previous.endMinute == next.startMinute) {
                    merged[merged.lastIndex] = WorkWindow(previous.startMinute, next.endMinute)
                } else {
                    merged.add(next)
                }
                merged
            }

    fun capacityOn(date: LocalDate, defaultMinutes: Int): Int =
        windowsOn(date)?.sumOf { it.minutes } ?: defaultMinutes

    companion object {
        fun validWindows(windows: List<WorkWindow>): Boolean =
            windows.sortedBy { it.startMinute }.zipWithNext().all { (first, second) ->
                first.endMinute <= second.startMinute
            }
    }
}
