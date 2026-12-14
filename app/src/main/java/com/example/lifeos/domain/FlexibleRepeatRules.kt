package com.example.lifeos.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Seçili hafta günleriyle esnek tekrar (T4 NL girişi; U8 tam kuralları bunun üzerine kurulur).
 * Maske 0 = yalnızca çapın günü (mevcut WEEKLY); aksi halde bit maskesi (Pzt=1 … Paz=64).
 */
object FlexibleRepeatRules {
    fun bit(day: DayOfWeek): Int = 1 shl (day.value - 1)

    fun toMask(days: Set<DayOfWeek>): Int =
        days.fold(0) { acc, day -> acc or bit(day) }

    fun fromMask(mask: Int): Set<DayOfWeek> =
        DayOfWeek.entries.filter { day -> (mask and bit(day)) != 0 }.toSet()

    /** Bugün dahil seçili günlerden en yakın tarih. */
    fun nextOnOrAfter(from: LocalDate, days: Set<DayOfWeek>): LocalDate? {
        if (days.isEmpty()) return null
        var cursor = from
        repeat(8) {
            if (cursor.dayOfWeek in days) return cursor
            cursor = cursor.plusDays(1)
        }
        return null
    }

    fun shortLabels(
        days: Set<DayOfWeek>,
        locale: Locale = Locale.forLanguageTag("tr"),
    ): List<String> {
        val order = listOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY,
            DayOfWeek.SUNDAY,
        )
        return order.filter { it in days }.map { day ->
            when (day) {
                DayOfWeek.MONDAY -> "Pzt"
                DayOfWeek.TUESDAY -> "Sal"
                DayOfWeek.WEDNESDAY -> "Çar"
                DayOfWeek.THURSDAY -> "Per"
                DayOfWeek.FRIDAY -> "Cum"
                DayOfWeek.SATURDAY -> "Cmt"
                DayOfWeek.SUNDAY -> "Paz"
            }
        }.ifEmpty {
            days.map { it.getDisplayName(java.time.format.TextStyle.SHORT, locale) }
        }
    }

    fun chipLabel(
        days: Set<DayOfWeek>,
        recurring: Boolean,
        locale: Locale = Locale.forLanguageTag("tr"),
    ): String {
        val joined = shortLabels(days, locale).joinToString(", ")
        return if (recurring) "Her $joined" else joined
    }

    /**
     * Maske doluysa hedef gün maskede olmalı ve hafta aralığı çapın haftasına uymalı.
     * Maske 0 ise çağıran mevcut WEEKLY (aynı DOW) kuralını kullanır.
     */
    fun occursOnMaskedWeekdays(
        anchorDate: LocalDate,
        weekDaysMask: Int,
        intervalWeeks: Int,
        targetDate: LocalDate,
    ): Boolean {
        if (!targetDate.isAfter(anchorDate)) return false
        val days = fromMask(weekDaysMask)
        if (days.isEmpty()) return false
        if (targetDate.dayOfWeek !in days) return false
        val interval = intervalWeeks.coerceAtLeast(1)
        val anchorWeek = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val targetWeek = targetDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weeks = ChronoUnit.WEEKS.between(anchorWeek, targetWeek)
        return (weeks >= 0L) && ((weeks % interval) == 0L)
    }
}
