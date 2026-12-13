package com.example.lifeos.domain.model

/** Hedef dönemi (Room / yedekte [name]). */
enum class GoalPeriod {
    WEEKLY,
    MONTHLY,
    QUARTERLY,
    YEARLY,
    CUSTOM,
    ;

    companion object {
        fun fromStorage(value: String?): GoalPeriod =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MONTHLY
    }
}
