package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.RepeatOccurrenceCalculator
import com.example.lifeos.domain.model.RepeatOptions
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CompletionRepeatTest {
    private val repository = FakeTaskRepository()
    private val complete = ToggleTaskCompletionUseCase(repository)
    private val due = LocalDate.of(2026, 11, 1)
    private val completedOn = due.plusDays(12)

    @Test
    fun createsOnlyOneSuccessorFromActualCompletionAndUndoAllowsRetry() = runBlocking {
        val source = add()
        assertTrue(RepeatOccurrenceCalculator.upcomingThrough(source, due.plusYears(1)).isEmpty())
        assertTrue(EnsureRepeatingTasksUseCase(repository)(due.plusDays(30)).isEmpty())

        val successor = checkNotNull(complete(source.id, true, completedOn = completedOn).successor)
        assertEquals(completedOn.plusDays(30), successor.date)
        assertNull(complete(source.id, true, completedOn = completedOn).successor)
        assertEquals(2, repository.getAllTasks().size)

        val reopened = complete(source.id, false, completedOn = completedOn)
        assertEquals(successor.id, reopened.removedSuccessorId)
        assertFalse(reopened.isCompleted)
        assertEquals(listOf(source.id), repository.getAllTasks().map { it.id })

        val retried = checkNotNull(complete(source.id, true, completedOn = completedOn.plusDays(1)).successor)
        assertEquals(completedOn.plusDays(31), retried.date)
        assertEquals(2, repository.getAllTasks().size)
    }

    @Test
    fun lastSubtaskCreatesSuccessorAndReopeningRestoresSingleOpenTask() = runBlocking {
        val source = add(subtasks = listOf(SubTask(id = "check", title = "Check")))
        val toggleSubtask = ToggleSubTaskUseCase(repository)
        val completed = toggleSubtask(source.id, "check", true, completedOn)
        val successor = checkNotNull(completed.completion?.successor)
        assertFalse(successor.subtasks.single().isCompleted)
        assertEquals(completedOn.plusDays(30), successor.date)

        val undone = toggleSubtask(source.id, "check", false, completedOn)
        assertEquals(successor.id, undone.completion?.removedSuccessorId)
        assertNull(repository.getTaskById(successor.id))
    }

    @Test
    fun respectsCountAndEndDateAndProtectsCompletedSuccessor() = runBlocking {
        val source = add(RepeatOptions(totalOccurrences = 2, endDate = completedOn.plusDays(30)))
        val successor = checkNotNull(complete(source.id, true, completedOn = completedOn).successor)
        assertEquals(1, successor.repeatOptions.totalOccurrences)
        assertNull(complete(successor.id, true, completedOn = completedOn.plusDays(30)).successor)
        assertTrue(complete(source.id, false, completedOn = completedOn).reopenConflict)
        assertTrue(checkNotNull(repository.getTaskById(source.id)).isCompleted)

        val expired = add(RepeatOptions(endDate = completedOn.plusDays(29)))
        assertNull(complete(expired.id, true, completedOn = completedOn).successor)
    }

    private suspend fun add(
        options: RepeatOptions = RepeatOptions(),
        subtasks: List<SubTask> = emptyList(),
    ): Task = AddTaskUseCase(repository, EnsureRepeatingTasksUseCase(repository))(
        AddTaskParams(
            title = "Maintenance",
            description = "",
            date = due,
            notificationTime = java.time.LocalTime.of(9, 0),
            hasNotification = true,
            remindBeforeOffsets = listOf(0),
            categoryId = 1,
            isRepeating = true,
            repeatType = RepeatType.AFTER_COMPLETION,
            repeatInterval = 30,
            repeatOptions = options,
            subtasks = subtasks,
        ),
    ).primary
}
