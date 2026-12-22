package com.example.lifeos.domain

import com.example.lifeos.domain.model.ContextTags
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TodayHub

/**
 * Bugün hub üstündeki tek “Şimdi ne?” önerisi.
 * Önce uygun sabitlemeler, ardından odak filtresine uyan geciken ve bugünkü görevler.
 * Aynı katmanda: yıldız · kısa tahmini süre · yüksek enerji.
 */
sealed interface NowSuggestion {
    data class OpenTask(
        val task: Task,
        val overdue: Boolean,
    ) : NowSuggestion

    data class ToggleHabit(
        val habit: Task,
    ) : NowSuggestion

    data object AddSomething : NowSuggestion
}

object NowSuggestionRules {
    fun suggest(
        hub: TodayHub,
        pinnedIds: List<Long> = emptyList(),
        filter: TodayFocusFilter = TodayFocusFilter(),
        openPrerequisites: Map<Long, List<Task>> = TodayFocusRules.openPrerequisites(
            hub.todayTasks + hub.overdueTasks,
            hub.todayTasks + hub.overdueTasks,
        ),
    ): NowSuggestion {
        val today = TodayFocusRules.eligibleTasks(hub.todayTasks, openPrerequisites)
        TodayFocusRules.pinnedTasks(today, pinnedIds).firstOrNull()?.let { task ->
            return NowSuggestion.OpenTask(task = task, overdue = false)
        }
        pickBest(
            tasks = TodayFocusRules.eligibleTasks(hub.overdueTasks, openPrerequisites).filter(filter::matches),
            overdue = true,
        )?.let { task ->
            return NowSuggestion.OpenTask(task = task, overdue = true)
        }
        pickBest(
            tasks = today.filter(filter::matches),
            overdue = false,
        )?.let { task ->
            return NowSuggestion.OpenTask(task = task, overdue = false)
        }
        hub.habits.firstOrNull { it.needsCompletion }?.let { status ->
            return NowSuggestion.ToggleHabit(habit = status.habit)
        }
        return NowSuggestion.AddSomething
    }

    /** Test ve sıralama için görünür skor. */
    fun score(task: Task, overdue: Boolean): Int {
        var total = if (overdue) OVERDUE_BASE else 0
        if (task.isStarred) {
            total += STARRED_BONUS
        }
        task.estimatedMinutes?.let { minutes ->
            val capped = minutes.coerceIn(0, MAX_ESTIMATE_FOR_SCORE)
            total += (MAX_ESTIMATE_FOR_SCORE - capped)
        }
        total += when (ContextTags.normalize(task.contextTag)) {
            ContextTags.ENERGY_HIGH -> ENERGY_HIGH_BONUS
            ContextTags.ENERGY_MEDIUM -> ENERGY_MEDIUM_BONUS
            ContextTags.ENERGY_LOW -> ENERGY_LOW_BONUS
            else -> 0
        }
        return total
    }

    private fun pickBest(tasks: List<Task>, overdue: Boolean): Task? =
        // Beraberlikte listedeki ilk (maxByOrNull davranışı).
        tasks.maxByOrNull { score(it, overdue) }

    private const val OVERDUE_BASE = 1_000
    private const val STARRED_BONUS = 100
    private const val MAX_ESTIMATE_FOR_SCORE = 90
    private const val ENERGY_HIGH_BONUS = 30
    private const val ENERGY_MEDIUM_BONUS = 15
    private const val ENERGY_LOW_BONUS = 5
}
