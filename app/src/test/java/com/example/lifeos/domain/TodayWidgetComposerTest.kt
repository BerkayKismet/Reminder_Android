package com.example.lifeos.domain

import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TodayWidgetComposerTest {

    private val today = LocalDate.of(2026, 12, 10)

    @Test
    fun excludesHabitRowsFromDayQueryAndUsesHabitLogs() {
        val dayTasks = listOf(
            task(1, "Rapor", LifeItemKind.TASK),
            task(2, "Yanlış habit satırı", LifeItemKind.HABIT, completed = true),
            task(3, "Toplantı", LifeItemKind.EVENT),
            task(4, "Not", LifeItemKind.NOTE),
        )
        val habits = listOf(task(10, "Su", LifeItemKind.HABIT, target = 2))
        val completions = listOf(
            HabitCompletion(habitId = 10, date = today, count = 2),
        )
        val items = TodayWidgetComposer.compose(dayTasks, habits, completions)
        assertEquals(listOf(1L, 3L, 10L), items.map { it.id })
        val habit = items.first { it.id == 10L }
        assertEquals(TodayWidgetItemKind.HABIT, habit.itemKind)
        assertTrue(habit.checked)
        assertFalse(habit.showSnooze)
        assertEquals("2/2", habit.subtitle)
    }

    @Test
    fun incompleteHabitsSortBeforeCompletedTasks() {
        val items = TodayWidgetComposer.compose(
            dayTasks = listOf(task(1, "Bitti", LifeItemKind.TASK, completed = true)),
            habits = listOf(task(2, "Açık habit", LifeItemKind.HABIT)),
            completions = emptyList(),
        )
        assertEquals(listOf(2L, 1L), items.map { it.id })
    }

    private fun task(
        id: Long,
        title: String,
        kind: LifeItemKind,
        completed: Boolean = false,
        target: Int = 1,
    ) = Task(
        id = id,
        title = title,
        date = today,
        categoryId = 1L,
        kind = kind,
        isCompleted = completed,
        habitTargetPerDay = target,
        hasNotification = true,
    )
}
