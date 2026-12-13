package com.example.lifeos.domain

import com.example.lifeos.domain.model.MedicationDoseStatus
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TodayHabitStatus
import java.time.LocalTime

/**
 * İlaç alışkanlıkları için doz penceresi / kaçırma durumu (pure).
 */
object MedicationDoseCalculator {
    const val DEFAULT_WINDOW_MINUTES = 60
    private const val MINUTES_PER_DAY = 24 * 60
    private const val HALF_DAY_MINUTES = MINUTES_PER_DAY / 2

    fun status(
        habit: Task,
        completionCount: Int,
        now: LocalTime = LocalTime.now(),
    ): MedicationDoseStatus {
        if (!habit.isMedication) return MedicationDoseStatus.NONE
        val target = habit.habitTargetPerDay.coerceAtLeast(1)
        if (completionCount >= target) return MedicationDoseStatus.TAKEN

        val window = (habit.doseWindowMinutes ?: DEFAULT_WINDOW_MINUTES).coerceIn(5, 24 * 60)
        val halfWindow = window / 2
        // Circular minute delta avoids LocalTime wrap false MISSED/UPCOMING around midnight.
        val delta = circularMinuteDelta(
            nowMinutes = now.toSecondOfDay() / 60,
            dueMinutes = habit.notificationTime.toSecondOfDay() / 60,
        )

        return when {
            delta < -halfWindow -> MedicationDoseStatus.UPCOMING
            delta <= halfWindow -> MedicationDoseStatus.DUE
            else -> MedicationDoseStatus.MISSED
        }
    }

    /** Signed minutes from due → now on a 24h circle, in `[-720, 720)`. */
    internal fun circularMinuteDelta(nowMinutes: Int, dueMinutes: Int): Int {
        var delta = (nowMinutes - dueMinutes) % MINUTES_PER_DAY
        if (delta < -HALF_DAY_MINUTES) delta += MINUTES_PER_DAY
        if (delta >= HALF_DAY_MINUTES) delta -= MINUTES_PER_DAY
        return delta
    }

    fun status(status: TodayHabitStatus, now: LocalTime = LocalTime.now()): MedicationDoseStatus =
        status(
            habit = status.habit,
            completionCount = status.completionCount,
            now = now,
        )
}
