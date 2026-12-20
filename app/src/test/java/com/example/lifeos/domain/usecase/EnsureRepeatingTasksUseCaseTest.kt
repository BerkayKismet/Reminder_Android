package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.RepeatOptions
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class EnsureRepeatingTasksUseCaseTest {

    @Test
    fun addAndLazyGenerationUseSelectedDaysAndStopAtTotalCount() = runBlocking {
        val repository = FakeTaskRepository()
        val ensure = EnsureRepeatingTasksUseCase(repository)
        val start = LocalDate.of(2026, 3, 9)
        val result = AddTaskUseCase(repository, ensure)(
            AddTaskParams(
                title = "Weekly",
                description = "",
                date = start,
                isRepeating = true,
                repeatType = RepeatType.WEEKLY,
                repeatInterval = 1,
                repeatOptions = RepeatOptions(weekDaysMask = 2 or 8, totalOccurrences = 4),
                notificationTime = LocalTime.of(9, 0),
                hasNotification = true,
                remindBeforeOffsets = listOf(0),
                categoryId = 1L,
            ),
        )

        assertEquals(start.plusDays(1), result.primary.date)
        assertEquals(listOf(1L, 3L, 8L, 10L).map(start::plusDays), result.tasksToSchedule.map { it.date })
        assertTrue(ensure(start.plusDays(3)).isEmpty())
        assertTrue(ensure(start.plusDays(15)).isEmpty())
        assertEquals(4, repository.tasks.size)
    }

    @Test
    fun lazyGenerationIncludesEndDateAndSkipsFollowingMatchingDate() = runBlocking {
        val repository = FakeTaskRepository()
        val start = LocalDate.of(2026, 3, 9)
        val anchor = repository.insertTask(
            Task(
                title = "Weekly",
                date = start,
                categoryId = 1L,
                isRepeating = true,
                repeatType = RepeatType.WEEKLY,
                repeatInterval = 1,
                repeatOptions = RepeatOptions(weekDaysMask = 1, endDate = start.plusWeeks(1)),
            ),
        )
        repository.assignSeriesId(anchor.id, anchor.id)
        val ensure = EnsureRepeatingTasksUseCase(repository)

        assertEquals(start.plusWeeks(1), ensure(start.plusWeeks(1)).single().date)
        assertTrue(ensure(start.plusWeeks(2)).isEmpty())
    }

    @Test
    fun invoke_createsMissingOccurrenceForTargetDate() = runBlocking {
        val repository = FakeTaskRepository()
        val start = LocalDate.of(2026, 1, 1)
        val anchor = repository.insertTask(
            Task(
                title = "Daily",
                date = start,
                categoryId = 1L,
                isRepeating = true,
                repeatType = RepeatType.DAILY,
                repeatInterval = 1,
            )
        ).let { saved ->
            repository.assignSeriesId(saved.id, saved.id)
            repository.getTaskById(saved.id)!!
        }
        val useCase = EnsureRepeatingTasksUseCase(repository)
        val target = start.plusDays(2)

        val created = useCase(target)

        assertEquals(1, created.size)
        assertEquals(target, created.single().date)
        assertEquals(anchor.id, created.single().seriesId)
        assertFalse(created.single().isCompleted)
        assertTrue(repository.hasOccurrence(anchor.id, target))
    }

    @Test
    fun invoke_skipsWhenOccurrenceAlreadyExists() = runBlocking {
        val repository = FakeTaskRepository()
        val start = LocalDate.of(2026, 1, 1)
        val anchor = repository.insertTask(
            Task(
                title = "Daily",
                date = start,
                categoryId = 1L,
                isRepeating = true,
                repeatType = RepeatType.DAILY,
                repeatInterval = 1,
            )
        ).let { saved ->
            repository.assignSeriesId(saved.id, saved.id)
            repository.getTaskById(saved.id)!!
        }
        val target = start.plusDays(1)
        repository.insertTask(
            anchor.copy(
                id = 0,
                date = target,
                seriesId = anchor.id,
                isCompleted = false,
            )
        )
        val beforeCount = repository.tasks.size
        val useCase = EnsureRepeatingTasksUseCase(repository)

        val created = useCase(target)

        assertTrue(created.isEmpty())
        assertEquals(beforeCount, repository.tasks.size)
    }

    @Test
    fun materializeUpcoming_resetsSubtasksAndSkipsAnchorDate() = runBlocking {
        val repository = FakeTaskRepository()
        val start = LocalDate.of(2026, 3, 1)
        val anchor = repository.insertTask(
            Task(
                title = "Weekly",
                date = start,
                categoryId = 1L,
                isRepeating = true,
                repeatType = RepeatType.WEEKLY,
                repeatInterval = 1,
                isCompleted = true,
                subtasks = listOf(
                    SubTask(id = "old", title = "Prep", isCompleted = true),
                ),
            )
        ).let { saved ->
            repository.assignSeriesId(saved.id, saved.id)
            repository.getTaskById(saved.id)!!
        }
        val useCase = EnsureRepeatingTasksUseCase(repository)

        val created = useCase.materializeUpcoming(
            anchor = anchor,
            until = start.plusWeeks(2),
        )

        assertTrue(created.isNotEmpty())
        assertFalse(created.any { it.date == start })
        assertTrue(created.all { it.seriesId == anchor.id })
        assertTrue(created.all { !it.isCompleted })
        assertTrue(created.all { occurrence ->
            occurrence.subtasks.size == 1 &&
                occurrence.subtasks.single().title == "Prep" &&
                !occurrence.subtasks.single().isCompleted &&
                occurrence.subtasks.single().id != "old"
        })
    }
}
