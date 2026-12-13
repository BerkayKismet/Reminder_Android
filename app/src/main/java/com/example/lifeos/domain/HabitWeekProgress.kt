package com.example.lifeos.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Haftalık alışkanlık hedefi (ör. haftada 5 gün yeter).
 * Günlük hedef bozulmaz; bu yalnızca hafta içi gün sayısını ölçer.
 */
object HabitWeekProgress {
    fun normalizeTargetPerWeek(value: Int): Int = value.coerceIn(0, 7)

    fun weekStartMonday(today: LocalDate): LocalDate =
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun weekEndSunday(today: LocalDate): LocalDate =
        today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))

    /**
     * Bu hafta (Pzt–Paz) içinde günlük hedefi karşılanan gün sayısı.
     * [doneDates] günlük hedefi karşılanmış tarihler.
     */
    fun daysMetThisWeek(
        doneDates: Set<LocalDate>,
        today: LocalDate = LocalDate.now(),
    ): Int {
        val start = weekStartMonday(today)
        val end = minOf(today, weekEndSunday(today))
        if (end.isBefore(start)) return 0
        var count = 0
        var day = start
        while (!day.isAfter(end)) {
            if (day in doneDates) count++
            day = day.plusDays(1)
        }
        return count
    }

    fun isWeekGoalMet(daysMet: Int, targetPerWeek: Int): Boolean {
        val target = normalizeTargetPerWeek(targetPerWeek)
        return (target > 0) && (daysMet >= target)
    }
}
