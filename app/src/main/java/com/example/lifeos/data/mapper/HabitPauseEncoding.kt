package com.example.lifeos.data.mapper

import com.example.lifeos.domain.model.HabitPause
import java.time.LocalDate

internal object HabitPauseEncoding {
    fun encode(pauses: List<HabitPause>): String =
        pauses.joinToString(",") { "${it.start}/${it.end}" }

    fun decode(value: String): List<HabitPause> = value.split(',').mapNotNull { range ->
        val (start, end) = range.split('/').takeIf { it.size == 2 } ?: return@mapNotNull null
        runCatching { HabitPause(LocalDate.parse(start), LocalDate.parse(end)) }.getOrNull()
    }
}
