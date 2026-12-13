package com.example.lifeos.ui

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskPlanStateTest {
    @Test
    fun slowMonthLoadCannotOverwriteTheVisibleMonth() = runBlocking {
        val marchQueryStarted = CompletableDeferred<Unit>()
        val allowMarchToFinish = CompletableDeferred<Unit>()
        val march = LocalDate.of(2026, 3, 1)
        val august = LocalDate.of(2026, 8, 1)
        val repository = object : TaskRepository by FakeTaskRepository() {
            override suspend fun getTaskDatesInRange(
                startDate: LocalDate,
                endDate: LocalDate,
            ): Set<LocalDate> {
                val month = startDate.plusMonths(1)
                if (month == march) {
                    marchQueryStarted.complete(Unit)
                    withContext(NonCancellable) { allowMarchToFinish.await() }
                }
                return setOf(month)
            }

            override suspend fun getEventDatesInRange(
                startDate: LocalDate,
                endDate: LocalDate,
            ): Set<LocalDate> = emptySet()
        }
        val plan = coroutineScope {
            val state = TaskPlanState(repository, this, march)
            state.refreshDates()
            try {
                withTimeout(5_000) {
                    marchQueryStarted.await()
                    state.showMonth(YearMonth.from(august))
                    state.state.first { it.taskDates == setOf(august) }
                }
                state.selectPane(PlanPane.AGENDA)
            } finally {
                allowMarchToFinish.complete(Unit)
            }
            state
        }
        assertEquals(march, plan.selectedDate)
        assertEquals(TaskPlanUiState(PlanPane.AGENDA, taskDates = setOf(august)), plan.state.value)
    }
}
