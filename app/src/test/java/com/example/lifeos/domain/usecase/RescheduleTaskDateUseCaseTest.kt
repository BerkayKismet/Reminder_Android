package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class RescheduleTaskDateUseCaseTest {

    private val today = LocalDate.of(2026, 3, 10) // Salı

    @Test
    fun movesPreparationToTonightAfterNineteenWithoutEnablingNotification() = runBlocking {
        val tasks = FakeTaskRepository()
        val task = tasks.insertTask(
            Task(title = "Hazırlık", categoryId = 1, deadlineDate = today.plusDays(1), hasNotification = false),
        )
        val useCase = RescheduleTaskDateUseCase(tasks)
        val now = ZonedDateTime.of(today, LocalTime.of(21, 5), ZoneId.systemDefault())

        val updated = requireNotNull(useCase.movePreparationToEvening(task, now)).after

        assertEquals(task.id, updated.id)
        assertEquals(today, updated.date)
        assertEquals(LocalTime.of(21, 5), updated.planTime)
        assertEquals(task.deadlineDate, updated.deadlineDate)
        assertEquals(task.notificationTime, updated.notificationTime)
        assertFalse(updated.hasNotification)
        assertNull(useCase.movePreparationToEvening(task, now))
        assertNull(useCase.movePreparationToEvening(updated, now))
        assertEquals(updated, tasks.getTaskById(task.id))
    }

    @Test
    fun toTomorrow_movesDateAndIncrementsCount() = runBlocking {
        val tasks = FakeTaskRepository()
        val task = tasks.insertTask(
            Task(
                title = "Ara",
                date = today.minusDays(2),
                categoryId = 1L,
                rescheduleCount = 1,
            ),
        )
        val useCase = RescheduleTaskDateUseCase(tasks)

        val updated = useCase.toTomorrow(task.id, today)

        assertEquals(today.plusDays(1), updated?.date)
        assertEquals(2, updated?.rescheduleCount)
        assertEquals(today.plusDays(1), tasks.getTaskById(task.id)?.date)
    }

    @Test
    fun movingWednesdayTaskPastFridayDeadlineKeepsDeadlineAndShowsMiss() = runBlocking {
        val wednesday = today.plusDays(1)
        val friday = wednesday.plusDays(2)
        val saturday = friday.plusDays(1)
        val tasks = FakeTaskRepository()
        val task = tasks.insertTask(
            Task(title = "Teslim", date = wednesday, deadlineDate = friday, categoryId = 1L),
        )

        assertFalse(task.missesDeadline(wednesday))
        assertFalse(task.copy(date = friday).missesDeadline(friday))
        assertTrue(task.copy(date = null).missesDeadline(saturday))

        val updated = requireNotNull(RescheduleTaskDateUseCase(tasks)(task.id, saturday))

        assertEquals(saturday, updated.date)
        assertEquals(friday, tasks.getTaskById(task.id)?.deadlineDate)
        assertTrue(updated.missesDeadline(wednesday))
        assertFalse(updated.copy(isCompleted = true).missesDeadline(saturday))
    }

    @Test
    fun toToday_setsToday() = runBlocking {
        val tasks = FakeTaskRepository()
        val task = tasks.insertTask(
            Task(title = "Gecikmiş", date = today.minusDays(3), categoryId = 1L),
        )
        val useCase = RescheduleTaskDateUseCase(tasks)

        val updated = useCase.toToday(task.id, today)

        assertEquals(today, updated?.date)
        assertEquals(1, updated?.rescheduleCount)
    }

    @Test
    fun shiftByDays_addsToCurrentDate() = runBlocking {
        val tasks = FakeTaskRepository()
        val task = tasks.insertTask(
            Task(title = "Kaydır", date = today, categoryId = 1L),
        )
        val useCase = RescheduleTaskDateUseCase(tasks)

        val updated = useCase.shiftByDays(task.id, 3)

        assertEquals(today.plusDays(3), updated?.date)
    }

    @Test
    fun sameDate_isNoOpWithoutIncrement() = runBlocking {
        val tasks = FakeTaskRepository()
        val task = tasks.insertTask(
            Task(
                title = "Aynı",
                date = today,
                categoryId = 1L,
                rescheduleCount = 4,
            ),
        )
        val useCase = RescheduleTaskDateUseCase(tasks)

        val updated = useCase.toToday(task.id, today)

        assertEquals(today, updated?.date)
        assertEquals(4, updated?.rescheduleCount)
    }

    @Test
    fun completedOrHabit_returnsNull() = runBlocking {
        val tasks = FakeTaskRepository()
        val done = tasks.insertTask(
            Task(title = "Bitti", date = today, categoryId = 1L, isCompleted = true),
        )
        val habit = tasks.insertTask(
            Task(
                title = "Su",
                date = today,
                categoryId = 1L,
                kind = LifeItemKind.HABIT,
            ),
        )
        val useCase = RescheduleTaskDateUseCase(tasks)

        assertNull(useCase.toTomorrow(done.id, today))
        assertNull(useCase.toTomorrow(habit.id, today))
    }

    @Test
    fun rescheduleMany_updatesOpenTasks() = runBlocking {
        val tasks = FakeTaskRepository()
        val a = tasks.insertTask(Task(title = "A", date = today.minusDays(1), categoryId = 1L))
        val b = tasks.insertTask(Task(title = "B", date = today.minusDays(2), categoryId = 1L))
        val useCase = RescheduleTaskDateUseCase(tasks)

        val updated = useCase.rescheduleMany(listOf(a.id, b.id), today.plusDays(1))

        assertEquals(2, updated.size)
        assertTrue(updated.all { it.date == today.plusDays(1) })
    }

    @Test
    fun nextWeekend_fromTuesday_isSaturday() {
        assertEquals(DayOfWeek.SATURDAY, RescheduleTaskDateUseCase.nextWeekend(today).dayOfWeek)
        assertEquals(LocalDate.of(2026, 3, 14), RescheduleTaskDateUseCase.nextWeekend(today))
    }

    @Test
    fun nextWeekend_onSaturday_stays() {
        val saturday = LocalDate.of(2026, 3, 14)
        assertEquals(saturday, RescheduleTaskDateUseCase.nextWeekend(saturday))
    }

    @Test
    fun toThisEvening_beforeNineteen_usesToday() = runBlocking {
        val tasks = FakeTaskRepository()
        val task = tasks.insertTask(
            Task(
                title = "Akşam",
                date = today,
                categoryId = 1L,
                notificationTime = LocalTime.of(9, 0),
                hasNotification = false,
            ),
        )
        val useCase = RescheduleTaskDateUseCase(tasks)
        val now = LocalDateTime.of(today, LocalTime.of(16, 0))

        val updated = useCase.toThisEvening(task.id, now)

        assertEquals(today, updated?.date)
        assertEquals(LocalTime.of(19, 0), updated?.notificationTime)
        assertEquals(true, updated?.hasNotification)
        assertEquals(1, updated?.rescheduleCount)
    }

    @Test
    fun toThisEvening_afterNineteen_usesTomorrow() = runBlocking {
        val tasks = FakeTaskRepository()
        val task = tasks.insertTask(
            Task(title = "Geç", date = today, categoryId = 1L),
        )
        val useCase = RescheduleTaskDateUseCase(tasks)
        val now = LocalDateTime.of(today, LocalTime.of(20, 30))

        val updated = useCase.toThisEvening(task.id, now)

        assertEquals(today.plusDays(1), updated?.date)
        assertEquals(LocalTime.of(19, 0), updated?.notificationTime)
    }

    @Test
    fun thisEveningTarget_atBoundary() {
        val atSeven = LocalDateTime.of(today, LocalTime.of(19, 0))
        val target = RescheduleTaskDateUseCase.thisEveningTarget(atSeven)
        assertEquals(today, target.date)
        assertEquals(LocalTime.of(19, 0), target.time)
    }
}
