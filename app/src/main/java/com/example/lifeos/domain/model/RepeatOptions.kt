package com.example.lifeos.domain.model

import java.time.LocalDate

enum class MonthlyRepeatPattern {
    DAY_OF_MONTH,
    LAST_WORKDAY,
    SECOND_MONDAY,
}

data class RepeatOptions(
    val weekDaysMask: Int = 0,
    val monthlyPattern: MonthlyRepeatPattern = MonthlyRepeatPattern.DAY_OF_MONTH,
    val endDate: LocalDate? = null,
    val totalOccurrences: Int? = null,
) {
    init {
        require(weekDaysMask in 0..127)
        require(totalOccurrences == null || totalOccurrences > 0)
    }

    fun forType(type: RepeatType): RepeatOptions = if (type == RepeatType.NONE) {
        RepeatOptions()
    } else {
        copy(
            weekDaysMask = if (type == RepeatType.WEEKLY) weekDaysMask else 0,
            monthlyPattern = if (type == RepeatType.MONTHLY) monthlyPattern
            else MonthlyRepeatPattern.DAY_OF_MONTH,
        )
    }
}
