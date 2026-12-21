package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import com.example.lifeos.domain.model.UserPreferences
import java.time.ZoneId

class FocusSessionRulesTest {

    private val today = LocalDate.of(2026, 12, 10)

    @Test
    fun canFocusOnlyOpenTimedKinds() {
        assertTrue(FocusSessionRules.canFocus(task(LifeItemKind.TASK)))
        assertTrue(FocusSessionRules.canFocus(task(LifeItemKind.EVENT)))
        assertTrue(FocusSessionRules.canFocus(task(LifeItemKind.HABIT)))
        assertFalse(FocusSessionRules.canFocus(task(LifeItemKind.NOTE)))
        assertFalse(FocusSessionRules.canFocus(task(LifeItemKind.REMINDER)))
        assertFalse(FocusSessionRules.canFocus(task(LifeItemKind.TASK, completed = true)))
        assertFalse(FocusSessionRules.canFocus(null))
    }

    @Test
    fun resolveDurationPrefersRequestThenEstimateThenDefault() {
        val withEstimate = task(LifeItemKind.TASK, estimatedMinutes = 40)
        assertEquals(15, FocusSessionRules.resolveDurationMinutes(15, withEstimate))
        assertEquals(40, FocusSessionRules.resolveDurationMinutes(null, withEstimate))
        assertEquals(
            FocusSessionRules.DEFAULT_MINUTES,
            FocusSessionRules.resolveDurationMinutes(null, task(LifeItemKind.TASK)),
        )
        assertEquals(180, FocusSessionRules.resolveDurationMinutes(999, withEstimate))
    }

    @Test
    fun quietHoursNoteReflectsActiveWindow() {
        val zone = ZoneId.systemDefault()
        val preferences = UserPreferences(
            quietHoursEnabled = true,
            quietHoursWeekendStart = java.time.LocalTime.of(19, 0),
        )
        val saturday = LocalDate.of(2026, 12, 12)
        val note = FocusSessionRules.quietHoursNote(preferences, saturday.atTime(20, 0).atZone(zone).toInstant().toEpochMilli())
        assertTrue(note.quietHoursActive)

        val outside = FocusSessionRules.quietHoursNote(preferences, saturday.atTime(12, 0).atZone(zone).toInstant().toEpochMilli())
        assertFalse(outside.quietHoursActive)
    }

    private fun task(
        kind: LifeItemKind,
        completed: Boolean = false,
        estimatedMinutes: Int? = null,
    ) = Task(
        id = 1L,
        title = "focus",
        date = today,
        categoryId = 1L,
        kind = kind,
        isCompleted = completed,
        estimatedMinutes = estimatedMinutes,
    )
}
