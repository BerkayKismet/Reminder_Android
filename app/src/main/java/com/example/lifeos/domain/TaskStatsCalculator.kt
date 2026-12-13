package com.example.lifeos.domain

import java.time.LocalDate

data class StreakResult(
    val days: Int,
    val forgivenMisses: Int = 0,
)

object TaskStatsCalculator {
    /** Seri içinde peş peşe tolere edilen en fazla kaçırılan gün. */
    const val DEFAULT_MAX_FORGIVEN_MISSES: Int = 1

    fun streakDays(
        completedDates: Set<LocalDate>,
        today: LocalDate = LocalDate.now(),
        maxForgivenMisses: Int = DEFAULT_MAX_FORGIVEN_MISSES,
    ): Int = calculateStreak(completedDates, today, maxForgivenMisses).days

    fun calculateStreak(
        completedDates: Set<LocalDate>,
        today: LocalDate = LocalDate.now(),
        maxForgivenMisses: Int = DEFAULT_MAX_FORGIVEN_MISSES,
    ): StreakResult {
        if (completedDates.isEmpty()) return StreakResult(days = 0)

        var day = today
        if (day !in completedDates) {
            // Bugün henüz tamamlanmadıysa dünden başla; bu telafi sayılmaz.
            day = day.minusDays(1)
        }
        if (day !in completedDates && maxForgivenMisses <= 0) {
            return StreakResult(days = 0)
        }

        var streak = 0
        var forgivenUsed = 0
        val allowedMisses = maxForgivenMisses.coerceAtLeast(0)

        while (true) {
            if (day in completedDates) {
                streak++
                day = day.minusDays(1)
                continue
            }

            val remainingForgiveness = allowedMisses - forgivenUsed
            if (remainingForgiveness <= 0) break

            var peek = day
            var missed = 0
            while (missed < remainingForgiveness && peek !in completedDates) {
                peek = peek.minusDays(1)
                missed++
            }
            if (peek !in completedDates || missed == 0) break

            forgivenUsed += missed
            day = peek
        }

        return StreakResult(days = streak, forgivenMisses = forgivenUsed)
    }
}
