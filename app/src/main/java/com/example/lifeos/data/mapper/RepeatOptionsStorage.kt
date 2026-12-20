package com.example.lifeos.data.mapper

import com.example.lifeos.domain.model.MonthlyRepeatPattern
import com.example.lifeos.domain.model.RepeatOptions
import java.time.LocalDate

internal object RepeatOptionsStorage {
    fun encode(options: RepeatOptions): String? {
        if (options == RepeatOptions()) return null
        return listOf(
            options.weekDaysMask.toString(),
            options.monthlyPattern.name,
            options.endDate?.toString().orEmpty(),
            options.totalOccurrences?.toString().orEmpty(),
        ).joinToString("|")
    }

    fun decode(value: String?): RepeatOptions {
        if (value.isNullOrEmpty()) return RepeatOptions()
        val fields = value.split('|')
        require(fields.size == 4) { "Invalid repeat options" }
        return RepeatOptions(
            weekDaysMask = fields[0].toInt(),
            monthlyPattern = MonthlyRepeatPattern.valueOf(fields[1]),
            endDate = fields[2].takeIf(String::isNotEmpty)?.let(LocalDate::parse),
            totalOccurrences = fields[3].takeIf(String::isNotEmpty)?.toInt(),
        )
    }
}
