package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeAssetRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.AssetDateKind
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SetAssetDateUseCaseTest {

    private val assets = FakeAssetRepository()
    private val tasks = FakeTaskRepository()
    private val useCase = SetAssetDateUseCase(
        assets,
        tasks,
        OneCategoryRepository,
        AddTaskUseCase(tasks, EnsureRepeatingTasksUseCase(tasks)),
    )
    private val purchase = LocalDate.of(2027, 1, 10)

    private suspend fun asset(): Long =
        assets.insertAsset(Asset(displayName = "Kulaklık", purchaseDate = purchase))

    @Test
    fun returnAndWarrantyAreSeparateAlerts() = runBlocking {
        val id = asset()

        useCase(id, AssetDateKind.RETURN, purchase.plusDays(14), listOf(0, 7))
        useCase(id, AssetDateKind.WARRANTY, purchase.plusYears(2), listOf(30))

        val saved = tasks.getTasksByAssetId(id).associateBy { it.assetDateKind }
        assertEquals(purchase.plusDays(14), saved[AssetDateKind.RETURN]!!.date)
        assertEquals(listOf(0, 7 * 1440), saved[AssetDateKind.RETURN]!!.remindBeforeOffsets)
        assertEquals(listOf(30 * 1440), saved[AssetDateKind.WARRANTY]!!.remindBeforeOffsets)
    }

    @Test
    fun renewalUpdatesTheSameReminderAndReopensIt() = runBlocking {
        val id = asset()
        val first = useCase(id, AssetDateKind.RENEWAL, purchase, listOf(30, 7))!!.task!!
        tasks.updateTaskCompletion(first.id, true)

        val renewed = useCase(id, AssetDateKind.RENEWAL, purchase.plusYears(10), listOf(30, 7))!!.task!!

        assertEquals(first.id, renewed.id)
        assertEquals(purchase.plusYears(10), renewed.date)
        assertEquals(false, renewed.isCompleted)
        assertEquals(1, tasks.getTasksByAssetId(id).size)
    }

    @Test
    fun removingDateReportsTheCancelledReminder() = runBlocking {
        val id = asset()
        val task = useCase(id, AssetDateKind.WARRANTY, purchase.plusYears(1), listOf(0))!!.task!!

        val result = useCase(id, AssetDateKind.WARRANTY, null)!!

        assertNull(result.task)
        assertEquals(listOf(task.id), result.removedIds)
    }

    @Test
    fun rejectsWarrantyBeforePurchaseWithoutWriting() = runBlocking {
        val id = asset()

        assertNull(useCase(id, AssetDateKind.WARRANTY, purchase.minusDays(1), listOf(0)))

        assertEquals(0, tasks.getTasksByAssetId(id).size)
        assertNotNull(useCase(id, AssetDateKind.RENEWAL, purchase.minusDays(1), listOf(0)))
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
