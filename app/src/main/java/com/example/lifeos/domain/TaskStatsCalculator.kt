package com.example.lifeos.domain

import com.example.lifeos.domain.model.HabitPause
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
        pauses: List<HabitPause> = emptyList(),
    ): Int = calculateStreak(completedDates, today, maxForgivenMisses, pauses).days

    fun calculateStreak(
        completedDates: Set<LocalDate>,
        today: LocalDate = LocalDate.now(),
        maxForgivenMisses: Int = DEFAULT_MAX_FORGIVEN_MISSES,
        pauses: List<HabitPause> = emptyList(),
    ): StreakResult {
        if (completedDates.isEmpty()) return StreakResult(days = 0)

        fun skipPausedDays(date: LocalDate): LocalDate {
            var activeDay = date
            while (true) {
                val pause = pauses.firstOrNull { activeDay in it } ?: return activeDay
                activeDay = pause.start.minusDays(1)
            }
        }

        var day = skipPausedDays(today)
        if (day == today && day !in completedDates) {
            // Bugün henüz tamamlanmadıysa dünden başla; bu telafi sayılmaz.
            day = skipPausedDays(day.minusDays(1))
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
                day = skipPausedDays(day.minusDays(1))
                continue
            }

            val remainingForgiveness = allowedMisses - forgivenUsed
            if (remainingForgiveness <= 0) break

            var peek = day
            var missed = 0
            while (missed < remainingForgiveness && peek !in completedDates) {
                peek = skipPausedDays(peek.minusDays(1))
                missed++
            }
            if (peek !in completedDates || missed == 0) break

            forgivenUsed += missed
            day = peek
        }

        return StreakResult(days = streak, forgivenMisses = forgivenUsed)
    }
}
