package com.example.lifeos.domain

import com.example.lifeos.domain.model.ContextTags
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.isOpenPrerequisite
import com.example.lifeos.domain.model.prerequisiteIds

data class TodayFocusSplit(
    val focus: List<Task>,
    val later: List<Task>,
)

data class TodayFocusFilter(
    val maxMinutes: Int? = null,
    val maxEnergy: String? = null,
) {
    val isActive: Boolean get() = maxMinutes != null || maxEnergy != null

    fun matches(task: Task): Boolean {
        if (maxMinutes != null && task.estimatedMinutes?.let { it in 1..maxMinutes } != true) {
            return false
        }
        if (maxEnergy == null) return true
        val levels = ContextTags.energyEntries
        val energy = ContextTags.normalize(task.contextTag) ?: return false
        return levels.indexOf(energy) in 0..levels.indexOf(maxEnergy)
    }
}

object TodayFocusRules {
    const val DEFAULT_LIMIT: Int = 3

    fun eligibleTasks(todayTasks: List<Task>, activeTasks: List<Task>): List<Task> {
        val openIds = activeTasks.filter(Task::isOpenPrerequisite).mapTo(hashSetOf(), Task::id)
        return todayTasks.filter { task ->
            task.kind == LifeItemKind.TASK && task.isOpenPrerequisite &&
                task.prerequisiteIds.none(openIds::contains)
        }
    }

    fun split(
        openTasks: List<Task>,
        eligibleTasks: List<Task> = openTasks,
        pinnedIds: List<Long> = emptyList(),
        filter: TodayFocusFilter = TodayFocusFilter(),
        limit: Int = DEFAULT_LIMIT,
    ): TodayFocusSplit {
        val eligibleById = eligibleTasks.associateBy(Task::id)
        val pinned = pinnedIds.distinct().mapNotNull(eligibleById::get)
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
