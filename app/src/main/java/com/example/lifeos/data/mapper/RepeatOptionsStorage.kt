package com.example.lifeos.data.mapper

import com.example.lifeos.domain.model.MonthlyRepeatPattern
import com.example.lifeos.domain.model.RepeatOptions
import java.time.LocalDate

internal object RepeatOptionsStorage {
    fun encode(options: RepeatOptions): String? {
        if (options == RepeatOptions()) return null
        val fields = listOf(
            options.weekDaysMask.toString(),
            options.monthlyPattern.name,
            options.endDate?.toString().orEmpty(),
            options.totalOccurrences?.toString().orEmpty(),
        )
        val schedule = listOf(options.scheduleOrigin, options.scheduleFrom, options.scheduleUntil, options.segmentStart)
        val successor = options.completionSuccessorId
        val scheduleFields = schedule.takeIf { successor != null || it.any { date -> date != null } }
            .orEmpty().map { it?.toString().orEmpty() }
        return (fields + scheduleFields + listOfNotNull(successor?.toString())).joinToString("|")
    }

    fun decode(value: String?): RepeatOptions {
        if (value.isNullOrEmpty()) return RepeatOptions()
        val fields = value.split('|')
        require(fields.size == 4 || fields.size == 8 || fields.size == 9) { "Invalid repeat options" }
        return RepeatOptions(
            weekDaysMask = fields[0].toInt(),
            monthlyPattern = MonthlyRepeatPattern.valueOf(fields[1]),
            endDate = fields[2].takeIf(String::isNotEmpty)?.let(LocalDate::parse),
            totalOccurrences = fields[3].takeIf(String::isNotEmpty)?.toInt(),
            scheduleOrigin = fields.getOrNull(4)?.takeIf(String::isNotEmpty)?.let(LocalDate::parse),
            scheduleFrom = fields.getOrNull(5)?.takeIf(String::isNotEmpty)?.let(LocalDate::parse),
            scheduleUntil = fields.getOrNull(6)?.takeIf(String::isNotEmpty)?.let(LocalDate::parse),
            segmentStart = fields.getOrNull(7)?.takeIf(String::isNotEmpty)?.let(LocalDate::parse),
            completionSuccessorId = fields.getOrNull(8)?.toLong(),
        )
    }
}
