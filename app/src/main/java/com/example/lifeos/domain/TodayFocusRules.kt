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

    fun openPrerequisites(tasks: List<Task>, activeTasks: List<Task>): Map<Long, List<Task>> {
        val openById = activeTasks.filter(Task::isOpenPrerequisite).associateBy(Task::id)
        return buildMap {
            tasks.filter { it.kind == LifeItemKind.TASK && it.isOpenPrerequisite }.forEach { task ->
                val blockers = task.prerequisiteIds.mapNotNull(openById::get)
                if (blockers.isNotEmpty()) put(task.id, blockers)
            }
        }
    }

    fun eligibleTasks(tasks: List<Task>, openPrerequisites: Map<Long, List<Task>>): List<Task> =
        tasks.filter { it.kind == LifeItemKind.TASK && it.isOpenPrerequisite && it.id !in openPrerequisites }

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
