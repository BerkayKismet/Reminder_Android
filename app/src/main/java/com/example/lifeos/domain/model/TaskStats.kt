package com.example.lifeos.domain.model

data class TaskStats(
    val completedToday: Int = 0,
    val totalToday: Int = 0,
    val completedThisWeek: Int = 0,
    val totalThisWeek: Int = 0,
    val streakDays: Int = 0,
    /** Seriyi korumak için kullanılan kaçırma telafisi günü. */
    val streakForgivenMisses: Int = 0,
) {
    val todayProgress: Float
        get() = if (totalToday == 0) 0f else completedToday.toFloat() / totalToday

    val weekProgress: Float
        get() = if (totalThisWeek == 0) 0f else completedThisWeek.toFloat() / totalThisWeek
}
