package com.example.lifeos.domain

import com.example.lifeos.domain.model.ContextTags
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TodayHabitStatus
import com.example.lifeos.domain.model.TodayHub
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NowSuggestionRulesTest {

    @Test
    fun prefersOverdueOverToday() {
        val overdue = task(id = 1, title = "Geciken", completed = false)
        val today = task(
            id = 2,
            title = "Bugün yıldız",
            completed = false,
            starred = true,
        )
        val suggestion = NowSuggestionRules.suggest(
            TodayHub(
                overdueTasks = listOf(overdue),
                todayTasks = listOf(today),
            ),
        )
        assertTrue(suggestion is NowSuggestion.OpenTask)
        val open = suggestion as NowSuggestion.OpenTask
        assertEquals(1L, open.task.id)
        assertTrue(open.overdue)
    }

    @Test
    fun prefersStarredWithinToday() {
        val plain = task(id = 1, title = "Düz", completed = false)
        val starred = task(id = 2, title = "Yıldız", completed = false, starred = true)
        val suggestion = NowSuggestionRules.suggest(
            TodayHub(todayTasks = listOf(plain, starred)),
        )
        assertEquals(2L, (suggestion as NowSuggestion.OpenTask).task.id)
    }

    @Test
    fun prefersShorterEstimateWithinToday() {
        val longTask = task(
            id = 1,
            title = "Uzun",
            completed = false,
            estimatedMinutes = 60,
        )
        val shortTask = task(
            id = 2,
            title = "Kısa",
            completed = false,
            estimatedMinutes = 10,
        )
        val suggestion = NowSuggestionRules.suggest(
            TodayHub(todayTasks = listOf(longTask, shortTask)),
        )
        assertEquals(2L, (suggestion as NowSuggestion.OpenTask).task.id)
    }

    @Test
    fun prefersHighEnergyWhenTiedOtherwise() {
        val low = task(
            id = 1,
            title = "Düşük",
            completed = false,
            contextTag = ContextTags.ENERGY_LOW,
        )
        val high = task(
            id = 2,
            title = "Yüksek",
            completed = false,
            contextTag = ContextTags.ENERGY_HIGH,
        )
        val suggestion = NowSuggestionRules.suggest(
            TodayHub(todayTasks = listOf(low, high)),
        )
        assertEquals(2L, (suggestion as NowSuggestion.OpenTask).task.id)
    }

    @Test
    fun fallsBackToHabitThenAdd() {
        val habit = task(id = 3, title = "Su", completed = false, kind = LifeItemKind.HABIT)
        val withHabit = NowSuggestionRules.suggest(
            TodayHub(
                habits = listOf(
                    TodayHabitStatus(habit = habit, completionCount = 0, targetPerDay = 1),
                ),
            ),
        )
        assertTrue(withHabit is NowSuggestion.ToggleHabit)
        assertEquals(3L, (withHabit as NowSuggestion.ToggleHabit).habit.id)

        val empty = NowSuggestionRules.suggest(TodayHub())
        assertEquals(NowSuggestion.AddSomething, empty)
    }

    @Test
    fun skipsCompletedTodayTasks() {
        val done = task(id = 4, title = "Bitti", completed = true)
        val open = task(id = 5, title = "Açık", completed = false)
        val suggestion = NowSuggestionRules.suggest(
            TodayHub(todayTasks = listOf(done, open)),
        )
        assertEquals(5L, (suggestion as NowSuggestion.OpenTask).task.id)
    }

    private fun task(
        id: Long,
        title: String,
        completed: Boolean,
        kind: LifeItemKind = LifeItemKind.TASK,
        starred: Boolean = false,
        estimatedMinutes: Int? = null,
        contextTag: String? = null,
    ) = Task(
        id = id,
        title = title,
        description = "",
        date = LocalDate.of(2026, 12, 13),
        isCompleted = completed,
        categoryId = 1L,
        kind = kind,
        isStarred = starred,
        estimatedMinutes = estimatedMinutes,
        contextTag = contextTag,
    )
}
