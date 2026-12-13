package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GetTaskStatsUseCaseTest {

    @Test
    fun aggregatesTodayAndWeekCounts() = runBlocking {
        val tasks = FakeTaskRepository()
        val today = LocalDate.of(2026, 3, 10)
        tasks.insertTask(
            Task(
                title = "Bugün 1",
                date = today,
                categoryId = 1L,
                kind = LifeItemKind.TASK,
                isCompleted = true,
            ),
        )
        tasks.insertTask(
            Task(
                title = "Bugün 2",
                date = today,
                categoryId = 1L,
                kind = LifeItemKind.TASK,
            ),
        )
        tasks.insertTask(
            Task(
                title = "Hafta",
                date = today.minusDays(2),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
                isCompleted = true,
            ),
        )
        val useCase = GetTaskStatsUseCase(tasks)

        val stats = useCase(today)

        assertEquals(1, stats.completedToday)
        assertEquals(2, stats.totalToday)
        assertEquals(2, stats.completedThisWeek)
        assertEquals(3, stats.totalThisWeek)
        assertTrue(stats.streakDays >= 1)
    }
}
