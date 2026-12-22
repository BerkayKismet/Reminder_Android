package com.example.lifeos.domain

import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.isHabitPausedOn
import java.time.LocalDate


enum class TodayWidgetItemKind {
    TASK,
    EVENT,
    HABIT,
}

data class TodayWidgetItem(
    val id: Long,
    val title: String,
    val itemKind: TodayWidgetItemKind,
    val checked: Boolean,
    val showSnooze: Boolean,
    val subtitle: String? = null,
    val canToggle: Boolean = true,
)

/**
 * Widget listesi: habit tamamlamayı task [isCompleted] ile karıştırmaz.
 * Tarih sorgusundaki HABIT satırları yok sayılır; aktif alışkanlıklar habit_logs ile gelir.
 */
object TodayWidgetComposer {
    fun compose(
        dayTasks: Collection<Task>,
        habits: Collection<Task>,
        completions: Collection<HabitCompletion>,
        maxItems: Int = 8,
        today: LocalDate = LocalDate.now(),
    ): List<TodayWidgetItem> {
        val completionByHabit = completions.associateBy { it.habitId }
        val timed = dayTasks
            .asSequence()
            .filterNot { it.isArchived }
            .filter(PrivateContentRules::visibleInWidget)
            .filter {
                it.kind == LifeItemKind.TASK || it.kind == LifeItemKind.EVENT
            }
            .map { task ->
                TodayWidgetItem(
                    id = task.id,
                    title = task.title,
                    itemKind = if (task.kind == LifeItemKind.EVENT) {
                        TodayWidgetItemKind.EVENT
                    } else {
                        TodayWidgetItemKind.TASK
                    },
                    checked = task.isCompleted,
                    showSnooze = !task.isCompleted && task.hasNotification,
                    subtitle = task.subtaskProgressLabel,
                )
            }
        val habitItems = habits
            .asSequence()
            .filterNot { it.isArchived }
            .filter(PrivateContentRules::visibleInWidget)
            .filter { it.kind == LifeItemKind.HABIT && !it.isHabitPausedOn(today) }
            .map { habit ->
                val target = habit.habitTargetPerDay.coerceAtLeast(1)
                val completion = completionByHabit[habit.id]
                val count = completion?.count ?: 0
                val done = count >= target
                TodayWidgetItem(
                    id = habit.id,
                    title = habit.title,
                    itemKind = TodayWidgetItemKind.HABIT,
                    checked = done,
                    showSnooze = false,
                    subtitle = if (target > 1) "$count/$target" else null,
                    canToggle = !done || (completion?.quickAmount ?: 0) > 0 || habit.isMedication,
                )
            }
        return (timed + habitItems)
            .sortedWith(
                compareBy<TodayWidgetItem> { it.checked }
                    .thenBy { it.itemKind != TodayWidgetItemKind.HABIT }
                    .thenBy { it.title.lowercase() },
            )
            .take(maxItems.coerceAtLeast(0))
            .toList()
    }
}
