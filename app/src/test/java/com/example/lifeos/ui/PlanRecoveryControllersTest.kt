package com.example.lifeos.ui

import com.example.lifeos.domain.DayRecoveryPreview
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.FakeUserPreferencesRepository
import com.example.lifeos.domain.WeeklyDistribution
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.TodayFocusRepository
import com.example.lifeos.domain.repository.WeeklyDistributionRepository
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Haftalık dağıtım ve gün toparlama akışları. */
class PlanRecoveryControllersTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val stored = FakeTaskRepository()
    private var loadFails = false
    private val tasks = object : TaskRepository by stored {
        override suspend fun getAllTasks(): List<Task> {
            check(!loadFails)
            return stored.getAllTasks()
        }
    }
    private val preferences = FakeUserPreferencesRepository(UserPreferences())
    private var capacity = 480
    private var save: (List<Task>) -> List<Task>? = { it }
    private val distribution = object : WeeklyDistributionRepository {
        override suspend fun apply(preview: WeeklyDistribution) = save(preview.placements.map { it.task })
        override suspend fun applyDayRecovery(preview: DayRecoveryPreview) =
            save(preview.placements.map { it.task })
    }
    private val applied = mutableListOf<List<Long>>()

    private val weekly = WeeklyDistributionController(
        taskRepository = tasks,
        userPreferencesRepository = preferences,
        distributionRepository = distribution,
        scope = scope,
        dailyCapacityMinutes = { capacity },
        onApplied = { applied += it.map(Task::id) },
    )
    private val recovery = DayRecoveryController(
        taskRepository = tasks,
        todayFocusRepository = object : TodayFocusRepository {
            override fun observePinnedIds(date: LocalDate): Flow<List<Long>> = flowOf(emptyList())
            override suspend fun savePinnedIds(date: LocalDate, taskIds: List<Long>) = Unit
        },
        userPreferencesRepository = preferences,
        distributionRepository = distribution,
        scope = scope,
        dailyCapacityMinutes = { capacity },
        onApplied = { applied += it.map(Task::id) },
    )

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun weeklyPreviewAndSaveCanBeRetriedAfterFailure() {
        addOverdueTask()
        weekly.openWeeklyDistribution()

        loadFails = true
        weekly.previewWeeklyDistribution(setOf(1))
        assertEquals(WeeklyDistributionState(error = WeeklyDistributionState.Error.RETRY), weekly.state.value)

        loadFails = false
        weekly.previewWeeklyDistribution(setOf(1))
        val preview = weekly.state.value?.preview
        assertEquals(1, preview?.placements?.size)

        save = { error("db") }
        weekly.applyWeeklyDistribution()
        assertEquals(
            WeeklyDistributionState(preview = preview, error = WeeklyDistributionState.Error.RETRY),
            weekly.state.value,
        )

        save = { it }
        weekly.applyWeeklyDistribution()
        assertNull(weekly.state.value)
        assertEquals(listOf(listOf(1L)), applied)
    }

    @Test
    fun staleWeeklyPreviewIsNotApplied() {
        addOverdueTask()
        weekly.openWeeklyDistribution()
        val stale = WeeklyDistributionState(error = WeeklyDistributionState.Error.STALE)

        weekly.previewWeeklyDistribution(setOf(1, 99))
        assertEquals(stale, weekly.state.value)

        weekly.previewWeeklyDistribution(setOf(1))
        capacity = 60
        weekly.applyWeeklyDistribution()
        assertEquals(stale, weekly.state.value)

        weekly.previewWeeklyDistribution(setOf(1))
        save = { null }
        weekly.applyWeeklyDistribution()
        assertEquals(stale, weekly.state.value)
        assertTrue(applied.isEmpty())
    }

    @Test
    fun dayRecoveryCanBeRetriedAfterLoadAndSaveFailures() = runBlocking {
        addConflict()
        loadFails = true
        recovery.openDayRecovery(tomorrow)
        assertTrue(awaitRecovery().failed)

        loadFails = false
        recovery.refreshDayRecovery()
        assertFalse(awaitRecovery().failed)
        recovery.toggleDayRecoveryTask(2)
        recovery.applyDayRecovery()
        assertTrue("Seçim önizlenmeden uygulanmaz", applied.isEmpty())
        recovery.refreshDayRecovery()
        assertEquals(listOf(2L), awaitRecovery().preview?.placements?.map { it.task.id })

        save = { error("db") }
        recovery.applyDayRecovery()
        val failed = awaitRecovery()
        assertTrue(failed.failed)
        assertNotNull(failed.preview)

        save = { it }
        recovery.applyDayRecovery()
        assertNull(recovery.state.value)
        assertEquals(listOf(listOf(2L)), applied)
    }

    @Test
    fun staleDayRecoveryNeedsRefresh() = runBlocking {
        addConflict()
        recovery.openDayRecovery(tomorrow)
        awaitRecovery()
        recovery.toggleDayRecoveryTask(2)
        recovery.refreshDayRecovery()
        awaitRecovery()

        save = { null }
        recovery.applyDayRecovery()
        assertTrue(awaitRecovery().stale)
        save = { it }
        recovery.applyDayRecovery()
        assertTrue(applied.isEmpty())

        recovery.refreshDayRecovery()
        assertFalse(awaitRecovery().stale)
        recovery.applyDayRecovery()
        assertEquals(listOf(listOf(2L)), applied)
    }

    @Test
    fun pastDayCannotBeRecovered() {
        recovery.openDayRecovery(LocalDate.now().minusDays(1))
        assertNull(recovery.state.value)
    }

    private val tomorrow = LocalDate.now().plusDays(1)

    private fun addOverdueTask() {
        stored.tasks += Task(
            id = 1, title = "Geciken", categoryId = 1,
            date = LocalDate.now().minusDays(1), estimatedMinutes = 30,
        )
    }

    private fun addConflict() {
        for (id in 1L..2L) {
            stored.tasks += Task(
                id = id, title = "Görev $id", categoryId = 1, date = tomorrow,
                planTime = LocalTime.of(10, 0), estimatedMinutes = 60,
            )
        }
    }

    private suspend fun awaitRecovery(): DayRecoveryState = withTimeout(5_000) {
        checkNotNull(recovery.state.first { it?.busy == false })
    }
}
