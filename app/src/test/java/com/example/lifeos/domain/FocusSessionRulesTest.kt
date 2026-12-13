package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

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
        val note = FocusSessionRules.quietHoursNote(
            enabled = true,
            start = LocalTime.of(22, 0),
            end = LocalTime.of(7, 0),
            now = LocalTime.of(23, 0),
        )
        assertTrue(note.quietHoursActive)

        val outside = FocusSessionRules.quietHoursNote(
            enabled = true,
            start = LocalTime.of(22, 0),
            end = LocalTime.of(7, 0),
            now = LocalTime.of(12, 0),
        )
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
