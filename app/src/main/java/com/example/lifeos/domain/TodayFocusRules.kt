package com.example.lifeos.domain

import com.example.lifeos.domain.model.ContextTags
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.isOpenWork

data class TodayFocusSplit(
    val focus: List<Task>,
    val later: List<Task>,
)

data class TodayFocusFilter(
    val maxEnergy: String? = null,
) {
    val isActive: Boolean get() = maxEnergy != null

    fun matches(task: Task): Boolean {
        if (maxEnergy == null) return true
        val levels = ContextTags.energyEntries
        val energy = ContextTags.normalize(task.contextTag) ?: return false
        return levels.indexOf(energy) in 0..levels.indexOf(maxEnergy)
    }
}

object TodayFocusRules {
    const val DEFAULT_LIMIT: Int = 3

    fun eligibleTasks(tasks: List<Task>): List<Task> =
        tasks.filter { it.kind == LifeItemKind.TASK && it.isOpenWork }

    internal fun pinnedTasks(eligibleTasks: List<Task>, pinnedIds: List<Long>): List<Task> {
        val eligibleById = eligibleTasks.associateBy(Task::id)
        return pinnedIds.distinct().mapNotNull(eligibleById::get)
    }

    fun split(
        openTasks: List<Task>,
        eligibleTasks: List<Task> = openTasks,
        pinnedIds: List<Long> = emptyList(),
        filter: TodayFocusFilter = TodayFocusFilter(),
        limit: Int = DEFAULT_LIMIT,
    ): TodayFocusSplit {
        val pinned = pinnedTasks(eligibleTasks, pinnedIds)
        val ranked = eligibleTasks
            .filter { it.id !in pinnedIds && filter.matches(it) }
            .sortedByDescending { NowSuggestionRules.score(it, overdue = false) }
        val focus = (pinned + ranked).take(limit.coerceAtLeast(1))
        val focusIds = focus.mapTo(hashSetOf(), Task::id)
        return TodayFocusSplit(
            focus = focus,
            later = openTasks.filter { it.id !in focusIds }
                .sortedByDescending { NowSuggestionRules.score(it, overdue = false) },
        )
    }
}
