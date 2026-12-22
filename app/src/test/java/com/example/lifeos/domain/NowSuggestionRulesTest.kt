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

    @Test
    fun eligiblePinsBeatOverdueAndHigherScoringTasksInSavedOrder() {
        val pinned = task(1, "Pinned", false, estimatedMinutes = 60, contextTag = ContextTags.ENERGY_HIGH)
        val secondPin = pinned.copy(id = 2, isStarred = true)
        val overdue = task(3, "Overdue", false, starred = true, estimatedMinutes = 5, contextTag = ContextTags.ENERGY_LOW)
        val hub = TodayHub(todayTasks = listOf(overdue.copy(id = 4), secondPin, pinned), overdueTasks = listOf(overdue))

        val suggestion = NowSuggestionRules.suggest(
            hub,
            pinnedIds = listOf(99L, pinned.id, secondPin.id),
            filter = TodayFocusFilter(10, ContextTags.ENERGY_LOW),
        )

        assertEquals(NowSuggestion.OpenTask(pinned, overdue = false), suggestion)
    }

    @Test
    fun todayAndOverdueSuggestionsRespectBothFilters() {
        val fit = task(1, "Fits", false, estimatedMinutes = 10, contextTag = ContextTags.ENERGY_LOW)
        val tooLong = fit.copy(id = 2, isStarred = true, estimatedMinutes = 11)
        val tooHigh = fit.copy(id = 3, isStarred = true, contextTag = ContextTags.ENERGY_HIGH)
        val hub = TodayHub(todayTasks = listOf(tooHigh, fit), overdueTasks = listOf(tooLong, tooHigh.copy(id = 4)))

        val suggestion = NowSuggestionRules.suggest(hub, filter = TodayFocusFilter(10, ContextTags.ENERGY_LOW))

        assertEquals(NowSuggestion.OpenTask(fit, overdue = false), suggestion)
    }

    @Test
    fun openPrerequisitesBlockOverdueAndPinnedTasksUntilResolved() {
        val blocker = task(8, "Undated prerequisite", false).copy(date = null)
        val completed = task(9, "Completed prerequisite", true)
        val pinned = task(1, "Pinned", false).copy(blockedByTaskId = blocker.id)
        val overdue = task(2, "Overdue", false)
            .copy(blockedByTaskId = completed.id, additionalPrerequisiteIds = listOf(blocker.id))
        val fallback = task(3, "Available", false)
        val hub = TodayHub(todayTasks = listOf(pinned, fallback), overdueTasks = listOf(overdue))
        val candidates = hub.todayTasks + hub.overdueTasks
        val blocked = TodayFocusRules.openPrerequisites(candidates, listOf(blocker, completed))
        val unlocked = TodayFocusRules.openPrerequisites(candidates, listOf(blocker.copy(isCompleted = true), completed))

        assertEquals(mapOf(pinned.id to listOf(blocker), overdue.id to listOf(blocker)), blocked)
        assertEquals(
            NowSuggestion.OpenTask(fallback, overdue = false),
            NowSuggestionRules.suggest(hub, listOf(pinned.id), openPrerequisites = blocked),
        )
        assertEquals(
            NowSuggestion.OpenTask(pinned, overdue = false),
            NowSuggestionRules.suggest(hub, listOf(pinned.id), openPrerequisites = unlocked),
        )
        assertEquals(
            NowSuggestion.OpenTask(overdue, overdue = true),
            NowSuggestionRules.suggest(hub, openPrerequisites = unlocked),
        )
    }

    @Test
    fun noMatchingTaskOffersNextAvailableHabitAndRelaxingFiltersRestoresTask() {
        val long = task(1, "Long", false, estimatedMinutes = 30)
        val habit = task(2, "Next habit", false, kind = LifeItemKind.HABIT)
        val hub = TodayHub(
            todayTasks = listOf(long),
            habits = listOf(
                TodayHabitStatus(habit.copy(id = 3), 0, 1, isPaused = true),
                TodayHabitStatus(habit.copy(id = 4), 1, 1),
                TodayHabitStatus(habit, 0, 1),
            ),
        )

        assertEquals(NowSuggestion.ToggleHabit(habit), NowSuggestionRules.suggest(hub, filter = TodayFocusFilter(10)))
        assertEquals(NowSuggestion.OpenTask(long, overdue = false), NowSuggestionRules.suggest(hub))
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
