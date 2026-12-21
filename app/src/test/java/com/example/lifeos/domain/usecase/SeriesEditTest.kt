package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.RepeatOptions
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SeriesEditTest {
    private val tasks = FakeTaskRepository()
    private val ensure = EnsureRepeatingTasksUseCase(tasks)
    private val update = UpdateTaskUseCase(tasks, ensure)
    private val first = LocalDate.of(2027, 1, 31)

    @Test
    fun editingTheFirstOccurrenceKeepsTheOriginalSchedule() = runBlocking {
        val anchor = addSeries(RepeatType.MONTHLY)
        val moved = first.plusDays(2)
        val result = update(params(anchor, SeriesEditScope.ONLY_THIS).copy(date = moved))

        assertEquals(anchor.id, result.task.id)
        assertEquals(moved, result.task.date)
        assertEquals("Edited", result.task.title)
        assertTrue(ensure(first).isEmpty())
        assertEquals("Original", ensure(first.plusMonths(1)).single().title)
        assertEquals("Original", ensure(first.plusMonths(2)).single().title)
        assertEquals(setOf(anchor.id), result.changedIds)
    }

    @Test
    fun conflictingSingleEditLeavesRowsUntouchedAndCanBeRetried() = runBlocking {
        val anchor = addSeries(RepeatType.WEEKLY)
        val before = tasks.getAllTasks()

        val failure = runCatching {
            update(params(anchor, SeriesEditScope.ONLY_THIS).copy(date = first.plusWeeks(1)))
        }.exceptionOrNull()

        assertTrue(failure is SeriesEditConflict)
        assertEquals(before, tasks.getAllTasks())
        assertEquals(first.plusDays(1), update(
            params(anchor, SeriesEditScope.ONLY_THIS).copy(date = first.plusDays(1)),
        ).task.date)
    }

    @Test
    fun followingScopePreservesMonthlyPhaseAndOriginalCount() = runBlocking {
        val anchor = addSeries(RepeatType.MONTHLY)
        val february = ensure(first.plusMonths(1)).single()

        val result = update(params(february, SeriesEditScope.THIS_AND_FOLLOWING))

        assertEquals("Original", tasks.getTaskById(anchor.id)?.title)
        assertEquals("Edited", tasks.getTaskById(february.id)?.title)
        assertEquals(setOf(first.plusMonths(1), first.plusMonths(2), first.plusMonths(3)),
            result.tasksToSchedule.mapNotNull { it.date }.toSet())
        assertEquals(3, result.tasksToSchedule.size)
        assertTrue(ensure(first.plusMonths(2)).isEmpty())
        assertTrue(ensure(first.plusMonths(4)).isEmpty())

        val earlier = tasks.getTaskById(anchor.id)!!
        update(params(earlier, SeriesEditScope.ENTIRE_SERIES).copy(title = "Earlier segment"))
        assertEquals(1, tasks.getTasksByDateSync(first.plusMonths(2)).size)
        assertEquals("Edited", tasks.getTasksByDateSync(first.plusMonths(2)).single().title)
    }

    @Test
    fun wholeSeriesKeepsCompletedAndSkippedHistoryWhenTheRuleChanges() = runBlocking {
        val anchor = addSeries(RepeatType.DAILY)
        val second = ensure(first.plusDays(1)).single()
        val skipped = ensure(first.plusDays(2)).single()
        tasks.updateTask(anchor.copy(isCompleted = true))
        tasks.updateTask(skipped.copy(isSkipped = true))

        val result = update(params(second, SeriesEditScope.ENTIRE_SERIES).copy(
            repeatType = RepeatType.CUSTOM,
            repeatInterval = 2,
        ))

        val completed = tasks.getTaskById(anchor.id)!!
        val preservedSkip = tasks.getTaskById(skipped.id)!!
        assertEquals(anchor.copy(isCompleted = true, seriesId = completed.seriesId), completed)
        assertEquals(skipped.copy(isSkipped = true, seriesId = preservedSkip.seriesId), preservedSkip)
        assertFalse(result.changedIds.contains(anchor.id))
        assertFalse(result.tasksToSchedule.any { it.id == skipped.id || it.id == anchor.id })
        assertEquals(result.tasksToSchedule.size, result.tasksToSchedule.map { it.date }.distinct().size)
    }

    private suspend fun addSeries(type: RepeatType): Task {
        val anchor = tasks.insertTask(Task(
            title = "Original",
            date = first,
            categoryId = 1,
            isRepeating = true,
            repeatType = type,
            repeatInterval = 1,
            repeatOptions = RepeatOptions(totalOccurrences = 4),
        ))
        tasks.assignSeriesId(anchor.id, anchor.id)
        return tasks.getTaskById(anchor.id)!!
    }

    private fun params(task: Task, scope: SeriesEditScope) = UpdateTaskParams(
        existing = task,
        title = "Edited",
        description = task.description,
        isRepeating = task.isRepeating,
        repeatType = task.repeatType,
        repeatInterval = task.repeatInterval,
        notificationTime = task.notificationTime,
        hasNotification = task.hasNotification,
        remindBeforeOffsets = task.remindBeforeOffsets,
        categoryId = task.categoryId,
        seriesScope = scope,
    )
}
