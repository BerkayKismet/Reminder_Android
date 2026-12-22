package com.example.lifeos.domain

import com.example.lifeos.data.mapper.HabitPauseEncoding
import com.example.lifeos.domain.model.HabitPause
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.isHabitPausedOn
import com.example.lifeos.domain.model.withHabitPause
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HabitPauseTest {
    private val start = LocalDate.of(2026, 12, 14)
    private val end = start.plusDays(4)
    private val habit = Task(id = 1, title = "Reading", categoryId = 1, kind = LifeItemKind.HABIT)
    private val paused = habit.withHabitPause(HabitPause(start, end), start)

    @Test
    fun pausePreservesStreakWithoutCountingItsDays() {
        val before = start.minusDays(1)
        val after = end.plusDays(1)
        assertEquals(StreakResult(1), TaskStatsCalculator.calculateStreak(setOf(before), end, pauses = paused.habitPauses))
        assertEquals(
            StreakResult(2),
            TaskStatsCalculator.calculateStreak(setOf(before, start, end, after), after, pauses = paused.habitPauses),
        )
        assertTrue(paused.isHabitPausedOn(start))
        assertTrue(paused.isHabitPausedOn(end))
        assertFalse(paused.isHabitPausedOn(after))
    }

    @Test
    fun earlyReturnKeepsPastDaysAndAllowsAnotherPause() {
        val resume = start.plusDays(2)
        val resumed = paused.withHabitPause(null, resume)
        assertEquals(listOf(HabitPause(start, resume.minusDays(1))), resumed.habitPauses)
        assertFalse(resumed.isHabitPausedOn(resume))
        val newPause = HabitPause(resume.plusDays(1), end)
        assertEquals(2, resumed.withHabitPause(newPause, resume).habitPauses.size)
        assertEquals(emptyList<HabitPause>(), paused.withHabitPause(null, start.minusDays(1)).habitPauses)
    }

    @Test
    fun reminderChecksBothOccurrenceAndTriggerDayForOnlyTheSelectedHabit() {
        val scheduled = paused.copy(date = end)
        val zone = scheduled.scheduleZone()
        val during = start.atStartOfDay(zone).toInstant().toEpochMilli()
        val later = end.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        assertTrue(HabitReminderRules.suppressesTimedReminder(scheduled, later))
        assertTrue(HabitReminderRules.suppressesTimedReminder(scheduled.copy(date = end.plusDays(1)), during))
        assertFalse(HabitReminderRules.suppressesTimedReminder(scheduled.copy(date = end.plusDays(1)), later))
        assertFalse(HabitReminderRules.suppressesTimedReminder(habit.copy(id = 2, date = end), during))
        assertFalse(HabitReminderRules.suppressesTimedReminder(scheduled.copy(isMedication = true), during))
        assertThrows(IllegalArgumentException::class.java) {
            habit.copy(isMedication = true).withHabitPause(HabitPause(start, end), start)
        }
    }

    @Test
    fun persistedRangesRoundTripAndMissingFieldDefaultsToEmpty() {
        val encoded = HabitPauseEncoding.encode(paused.habitPauses)
        assertEquals(paused.habitPauses, HabitPauseEncoding.decode(encoded))
        assertEquals(emptyList<HabitPause>(), HabitPauseEncoding.decode(""))
    }

    @Test
    fun widgetOmitsPausedHabitAndShowsItAgainOnReturn() {
        assertTrue(TodayWidgetComposer.compose(emptyList(), listOf(paused), emptyList(), today = end).isEmpty())
        assertEquals(
            listOf(habit.id),
            TodayWidgetComposer.compose(emptyList(), listOf(paused), emptyList(), today = end.plusDays(1)).map { it.id },
        )
    }
}
