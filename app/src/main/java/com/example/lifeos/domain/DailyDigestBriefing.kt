package com.example.lifeos.domain

import com.example.lifeos.domain.model.TodayHub

/**
 * Günlük digest içeriğini Bugün hub brifingi ile hizalar.
 */
data class DailyDigestBriefing(
    val lines: List<String>,
    val openTaskCount: Int,
    val openEventCount: Int,
    val pendingHabitCount: Int,
    val noteCount: Int,
) {
    val totalFocusCount: Int
        get() = openTaskCount + openEventCount + pendingHabitCount + noteCount

    val isEmpty: Boolean
        get() = totalFocusCount == 0

    companion object {
        fun from(
            hub: TodayHub,
            privatePlaceholder: String = "",
        ): DailyDigestBriefing {
            val openTasks = hub.overdueTasks.filter { !it.isCompleted } +
                hub.todayTasks.filter { !it.isCompleted }
            val openEvents = hub.todayEvents.filter { !it.isCompleted }
            val pendingHabits = hub.habits.filter { it.needsCompletion }
            val notes = hub.inboxNotes

            val lines = buildList {
                openTasks.forEach {
                    add(
                        PrivateContentRules.digestLine(
                            title = it.title,
                            isPrivate = it.isPrivate,
                            privatePlaceholder = privatePlaceholder,
                        ),
                    )
                }
                openEvents.forEach {
                    add(
                        PrivateContentRules.digestLine(
                            title = it.title,
                            isPrivate = it.isPrivate,
                            privatePlaceholder = privatePlaceholder,
                        ),
                    )
                }
                pendingHabits.forEach {
                    add(
                        PrivateContentRules.digestLine(
                            title = it.habit.title,
                            isPrivate = it.habit.isPrivate,
                            privatePlaceholder = privatePlaceholder,
                        ),
                    )
                }
                notes.forEach { add(it.title) }
            }

            return DailyDigestBriefing(
                lines = lines,
                openTaskCount = openTasks.size,
                openEventCount = openEvents.size,
                pendingHabitCount = pendingHabits.size,
                noteCount = notes.size,
            )
        }
    }
}
