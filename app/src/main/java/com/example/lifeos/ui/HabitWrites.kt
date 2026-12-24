package com.example.lifeos.ui

import com.example.lifeos.domain.model.HabitPause
import com.example.lifeos.domain.model.withHabitPause
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.usecase.HabitAmountEdit
import com.example.lifeos.domain.usecase.ToggleHabitCompletionResult
import com.example.lifeos.domain.usecase.ToggleHabitCompletionUseCase
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException

/** Alışkanlık tamamlama, miktar ve ara verme yazmaları. */
class HabitWrites @Inject constructor(
    private val taskRepository: TaskRepository,
    private val toggleHabitCompletionUseCase: ToggleHabitCompletionUseCase,
    private val schedule: TaskScheduleCommands,
) {
    suspend fun toggleHabit(habitId: Long, date: LocalDate): TaskWriteOutcome =
        afterHabitWrite(toggleHabitCompletionUseCase(habitId, date), date)

    suspend fun editHabitAmount(habitId: Long, date: LocalDate, edit: HabitAmountEdit): TaskWriteOutcome =
        afterHabitWrite(toggleHabitCompletionUseCase.editAmount(habitId, date, edit), date)

    suspend fun setHabitPause(habitId: Long, pause: HabitPause?): TaskWriteOutcome {
        val habit = taskRepository.withTaskTransaction {
            val current = requireNotNull(taskRepository.getTaskById(habitId))
            current.withHabitPause(pause, LocalDate.now()).also { taskRepository.updateTask(it) }
        }
        val message = try {
            if (habit.hasNotification) schedule.schedule(habit)
            null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            TaskUserMessage.TaskUpdatedAlarmSyncFailed
        }
        return TaskWriteOutcome(message = message, refreshStats = true, refreshWidget = true)
    }

    private fun afterHabitWrite(result: ToggleHabitCompletionResult, date: LocalDate): TaskWriteOutcome {
        val (habit, isDoneForDate) = result
        var message: TaskUserMessage? = null
        if (habit != null && habit.hasNotification && date == LocalDate.now()) {
            try {
                if (isDoneForDate) {
                    schedule.cancel(habit.id)
                } else if (!habit.isArchived) {
                    schedule.schedule(habit)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                message = TaskUserMessage.TaskUpdatedAlarmSyncFailed
            }
        }
        return TaskWriteOutcome(message = message, refreshStats = true, refreshWidget = true)
    }
}
