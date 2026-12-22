package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.HabitRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.model.isHabitPausedOn
import java.time.LocalDate
import javax.inject.Inject

data class ToggleHabitCompletionResult(
    val habit: Task?,
    val isDoneForDate: Boolean = false,
)

sealed interface HabitAmountEdit {
    data class Add(val amount: Int) : HabitAmountEdit
    data class SetTotal(val amount: Int, val expected: HabitCompletion?) : HabitAmountEdit
    data class UndoLast(val expected: HabitCompletion) : HabitAmountEdit
}

class ToggleHabitCompletionUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val habitRepository: HabitRepository,
) {
    suspend operator fun invoke(
        habitId: Long,
        date: LocalDate = LocalDate.now(),
    ): ToggleHabitCompletionResult = taskRepository.withTaskTransaction {
        val habit = taskRepository.getTaskById(habitId)
        if (habit?.kind != LifeItemKind.HABIT || habit.isArchived) {
            return@withTaskTransaction ToggleHabitCompletionResult(habit)
        }
        if (habit.isHabitPausedOn(date)) return@withTaskTransaction ToggleHabitCompletionResult(null)
        val target = habit.habitTargetPerDay.coerceAtLeast(1)
        val completion = habitRepository.updateCompletion(habitId, date) { previous ->
            val log = previous ?: HabitCompletion(habitId = habitId, date = date, count = 0)
            when {
                habit.isMedication && previous != null -> null
                log.quickAmount > 0 -> log.updated(log.count - log.quickAmount, quickAmount = 0)
                log.count < target -> log.updated(target, quickAmount = target - log.count)
                else -> previous
            }
        }
        ToggleHabitCompletionResult(habit, (completion?.count ?: 0) >= target)
    }

    suspend fun editAmount(habitId: Long, date: LocalDate, edit: HabitAmountEdit): ToggleHabitCompletionResult =
        taskRepository.withTaskTransaction {
            require(date <= LocalDate.now())
            val habit = taskRepository.getTaskById(habitId)
            check(habit?.kind == LifeItemKind.HABIT && !habit.isArchived && !habit.isMedication && !habit.isHabitPausedOn(date))
            val completion = habitRepository.updateCompletion(habitId, date) { previous ->
                val log = previous ?: HabitCompletion(habitId = habitId, date = date, count = 0)
                when (edit) {
                    is HabitAmountEdit.Add -> {
                        require(edit.amount > 0 && edit.amount <= Int.MAX_VALUE - log.count)
                        log.updated(log.count + edit.amount, amounts = log.amounts + edit.amount)
                    }
                    is HabitAmountEdit.SetTotal -> {
                        check(previous == edit.expected)
                        require(edit.amount >= 0)
                        if (edit.amount == log.count) {
                            previous
                        } else {
                            log.updated(
                                edit.amount,
                                amounts = listOf(edit.amount).filter { it > 0 },
                                quickAmount = 0,
                            )
                        }
                    }
                    is HabitAmountEdit.UndoLast -> {
                        check(previous == edit.expected)
                        val last = log.amounts.last()
                        log.updated(log.count - last, amounts = log.amounts.dropLast(1))
                    }
                }
            }
            ToggleHabitCompletionResult(habit, (completion?.count ?: 0) >= habit.habitTargetPerDay.coerceAtLeast(1))
        }

    private fun HabitCompletion.updated(
        count: Int,
        amounts: List<Int> = this.amounts,
        quickAmount: Int = this.quickAmount,
    ): HabitCompletion? = if (count == 0) null else copy(
        completedAt = System.currentTimeMillis(),
        count = count,
        amounts = amounts,
        quickAmount = quickAmount,
    )
}
