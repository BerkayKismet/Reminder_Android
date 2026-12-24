package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeAssetRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.AssetDateKind
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.MaintenanceRecord
import com.example.lifeos.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class UpdateAssetMaintenanceUseCaseTest {

    private val assets = FakeAssetRepository()
    private val tasks = FakeTaskRepository()
    private val useCase = UpdateAssetMaintenanceUseCase(
        assets,
        tasks,
        OneCategoryRepository,
        AddTaskUseCase(tasks, EnsureRepeatingTasksUseCase(tasks)),
    )
    private val today = LocalDate.now()

    private suspend fun car(next: LocalDate? = null, everyDays: Int? = null): Long =
        assets.insertAsset(
            Asset(displayName = "Araba", nextMaintenanceAt = next, maintenanceEveryDays = everyDays),
        )

    private suspend fun change(id: Long, change: MaintenanceChange) = useCase(id, change, today)!!

    private fun record(id: String, date: LocalDate, km: Int? = null) =
        MaintenanceRecord(id = id, date = date, work = "Yağ değişimi", km = km, costMinor = 150_000)

    private fun openTasks() = tasks.tasks.filter { !it.isCompleted && !it.isInTrash }

    private fun plan(
        nextDate: LocalDate? = null,
        dueKm: Int? = null,
        everyKm: Int? = null,
        odometer: Int? = null,
        everyDays: Int? = null,
    ) = MaintenanceChange.SavePlan(nextDate, everyDays, dueKm, everyKm, odometer)

    @Test
    fun correctingAndDeletingARecordRecalculatesTheNextDate() = runBlocking {
        val manual = today.plusDays(5)
        val id = car(next = manual, everyDays = 180)

        val added = change(id, MaintenanceChange.SaveRecord(record("a", today.minusDays(100))))
        assertEquals(today.plusDays(80), added.asset.nextMaintenanceAt)

        val corrected = change(id, MaintenanceChange.SaveRecord(record("a", today.minusDays(10))))
        assertEquals(today.plusDays(170), corrected.asset.nextMaintenanceAt)
        assertEquals(1, corrected.asset.maintenance.records.size)
        assertEquals(today.plusDays(170), openTasks().single().date)

        val deleted = change(id, MaintenanceChange.DeleteRecord("a"))
        assertEquals(manual, deleted.asset.nextMaintenanceAt)
        assertEquals(manual, openTasks().single().date)
    }

    @Test
    fun dateAndKilometreShareOneTask() = runBlocking {
        val id = car()
        change(id, plan(nextDate = today.plusDays(30), dueKm = 60_000, odometer = 50_000))
        val first = openTasks().single()
        assertEquals(AssetDateKind.MAINTENANCE, first.assetDateKind)
        assertEquals(today.plusDays(30), first.date)

        change(id, plan(nextDate = today.plusDays(30), dueKm = 60_000, odometer = 61_000))
        assertEquals(today, openTasks().single().date)

        change(id, plan(nextDate = today.minusDays(1), dueKm = 60_000, odometer = 61_000))
        change(id, MaintenanceChange.OpenNow)
        assertEquals(first.id, openTasks().single().id)
        assertEquals(1, tasks.tasks.size)
    }

    @Test
    fun kilometreOnlyPlanOpensWhenReachedAndCompletedJobIsNotReopened() = runBlocking {
        val id = car()
        change(id, plan(everyKm = 10_000, odometer = 50_000))
        assertEquals(0, tasks.tasks.size)

        change(id, plan(dueKm = 60_000, everyKm = 10_000, odometer = 60_000))
        val job = openTasks().single()
        tasks.updateTask(job.copy(isCompleted = true))

        change(id, plan(dueKm = 60_000, everyKm = 10_000, odometer = 60_500))
        assertEquals(1, tasks.tasks.size)
    }

    @Test
    fun newRecordClosesTheDueJobAndOpensTheNextOne() = runBlocking {
        val id = car()
        change(id, plan(nextDate = today, everyDays = 90))
        val due = openTasks().single()

        val result = change(id, MaintenanceChange.SaveRecord(record("a", today)))

        assertEquals(true, tasks.getTaskById(due.id)!!.isCompleted)
        assertEquals(listOf(due.id), result.cancelledIds)
        assertEquals(today.plusDays(90), openTasks().single().date)
    }

    @Test
    fun olderHistoryOnlyReschedulesTheOpenJob() = runBlocking {
        val id = car()
        change(id, plan(nextDate = today.plusDays(3), everyDays = 90))
        val job = openTasks().single()

        change(id, MaintenanceChange.SaveRecord(record("old", today.minusDays(30))))

        assertEquals(job.id, openTasks().single().id)
        assertEquals(today.plusDays(60), openTasks().single().date)
    }

    @Test
    fun changingTheIntervalRecalculatesFromTheLastRecord() = runBlocking {
        val id = car(everyDays = 90)
        change(id, MaintenanceChange.SaveRecord(record("a", today)))

        val result = change(id, plan(nextDate = today.plusDays(90), everyDays = 30))

        assertEquals(today.plusDays(30), result.asset.nextMaintenanceAt)
        assertEquals(today.plusDays(30), openTasks().single().date)
    }

    @Test
    fun editingTheCardKeepsTheLedger() = runBlocking {
        val id = car()
        change(id, MaintenanceChange.SaveRecord(record("a", today, km = 1_000)))

        val edited = change(id, MaintenanceChange.EditAsset(Asset(id = id, displayName = "Yeni ad")))

        assertEquals(1, edited.asset.maintenance.records.size)
        assertEquals("Yeni ad", edited.asset.displayName)
    }

    @Test
    fun blankWorkIsRejected() = runBlocking {
        val id = car()

        assertNull(useCase(id, MaintenanceChange.SaveRecord(record("a", today).copy(work = " ")), today))
        assertEquals(0, assets.getAssetById(id)!!.maintenance.records.size)
    }

    private object OneCategoryRepository : CategoryRepository {
        private val category = Category(id = 1L, name = "Ev", color = 0L)
        override fun getAllCategories(): Flow<List<Category>> = flowOf(listOf(category))
        override suspend fun getAllCategoriesSync(): List<Category> = listOf(category)
        override suspend fun insertCategory(category: Category): Long = error("unused")
        override suspend fun updateCategory(category: Category) = error("unused")
        override suspend fun deleteCategory(category: Category) = error("unused")
        override suspend fun replaceAllCategories(categories: List<Category>) = error("unused")
    }
}
