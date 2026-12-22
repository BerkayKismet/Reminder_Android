package com.example.lifeos.data.preferences

import com.example.lifeos.domain.WorkAvailability
import com.example.lifeos.domain.WorkDay
import com.example.lifeos.domain.WorkWindow
import java.time.DayOfWeek
import java.time.LocalDate

internal object WorkAvailabilityCodec {
    fun encode(rules: Map<WorkDay, List<WorkWindow>>): Set<String> =
        rules.mapTo(mutableSetOf()) { (day, windows) ->
            val key = when (day) {
                is WorkDay.Weekly -> day.weekday.name
                is WorkDay.Exception -> day.date.toString()
            }
            "$key=" + windows.joinToString(",") { "${it.startMinute}-${it.endMinute}" }
        }

    fun decode(entries: Set<String>): WorkAvailability =
        WorkAvailability(entries.mapNotNull(::decodeRule).toMap())

    private fun decodeRule(entry: String): Pair<WorkDay, List<WorkWindow>>? = runCatching {
        val (key, value) = entry.split('=', limit = 2)
        val weekday = DayOfWeek.entries.firstOrNull { it.name == key }
        val day = weekday?.let(WorkDay::Weekly) ?: WorkDay.Exception(LocalDate.parse(key))
        val windows = if (value.isEmpty()) emptyList() else value.split(',').map { window ->
            val (start, end) = window.split('-', limit = 2)
            WorkWindow(start.toInt(), end.toInt())
        }
        require(WorkAvailability.validWindows(windows))
        day to windows
    }.getOrNull()
}
