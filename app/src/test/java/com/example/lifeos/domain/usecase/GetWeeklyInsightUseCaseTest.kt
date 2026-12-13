package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class GetWeeklyInsightUseCaseTest {

    @Test
    fun summarizesWeekTasksAndOverdue() = runBlocking {
        val tasks = FakeTaskRepository()
        val today = LocalDate.of(2026, 3, 10)
        tasks.insertTask(
            Task(
                title = "Haftalık",
                date = today.minusDays(1),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
                isCompleted = true,
            ),
        )
        tasks.insertTask(
            Task(
                title = "Gecikmiş",
                date = today.minusDays(10),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
            ),
        )
        val stats = GetTaskStatsUseCase(tasks)
        val useCase = GetWeeklyInsightUseCase(tasks, stats)

        val insight = useCase(today)

        assertEquals(1, insight.completedCount)
        assertEquals(1, insight.overdueCount)
    }
}
