package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeAssetRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.AssetType
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CreateMaintenanceReminderUseCaseTest {

    private val today = LocalDate.of(2026, 3, 10)

    @Test
    fun createsTaskLinkedToAssetAndAdvancesNextDate() = runBlocking {
        val assets = FakeAssetRepository()
        val tasks = FakeTaskRepository()
        val categories = FakeCategoryRepository(
            listOf(Category(id = 5L, name = "Ev", color = 1L)),
        )
        val assetId = assets.insertAsset(
            Asset(
                displayName = "Araba",
                assetType = AssetType.VEHICLE,
                nextMaintenanceAt = today,
                maintenanceEveryDays = 30,
            ),
        )
        val ensure = EnsureRepeatingTasksUseCase(tasks)
        val add = AddTaskUseCase(tasks, ensure)
        val useCase = CreateMaintenanceReminderUseCase(assets, categories, add)

        val result = useCase(assetId, today)

        requireNotNull(result)
        assertEquals(LifeItemKind.TASK, result.task.kind)
        assertEquals(assetId, result.task.assetId)
        assertEquals(today, result.task.date)
        assertTrue(result.task.isRepeating)
        assertEquals(RepeatType.CUSTOM, result.task.repeatType)
        assertEquals(today.plusDays(30), result.asset.nextMaintenanceAt)
    }

    @Test
    fun returnsNullForArchivedAsset() = runBlocking {
        val assets = FakeAssetRepository()
        val tasks = FakeTaskRepository()
        val categories = FakeCategoryRepository(
            listOf(Category(id = 1L, name = "Ev", color = 1L)),
        )
        val assetId = assets.insertAsset(
            Asset(displayName = "Eski", isArchived = true),
        )
        val ensure = EnsureRepeatingTasksUseCase(tasks)
        val useCase = CreateMaintenanceReminderUseCase(
            assets,
            categories,
            AddTaskUseCase(tasks, ensure),
        )

        assertNull(useCase(assetId, today))
        assertTrue(tasks.tasks.isEmpty())
    }

    @Test
    fun clearsPastOneOffNextDate() = runBlocking {
        val assets = FakeAssetRepository()
        val tasks = FakeTaskRepository()
        val categories = FakeCategoryRepository(
            listOf(Category(id = 1L, name = "Ev", color = 1L)),
        )
        val assetId = assets.insertAsset(
            Asset(
                displayName = "Klima",
                nextMaintenanceAt = today.minusDays(2),
            ),
        )
        val ensure = EnsureRepeatingTasksUseCase(tasks)
        val useCase = CreateMaintenanceReminderUseCase(
            assets,
            categories,
            AddTaskUseCase(tasks, ensure),
        )

        val result = useCase(assetId, today)
        assertNotNull(result)
        assertNull(result!!.asset.nextMaintenanceAt)
    }

    private class FakeCategoryRepository(
        private val categories: List<Category>,
    ) : CategoryRepository {
        override fun getAllCategories(): Flow<List<Category>> = flowOf(categories)
        override suspend fun getAllCategoriesSync(): List<Category> = categories
        override suspend fun insertCategory(category: Category): Long = category.id
        override suspend fun updateCategory(category: Category) = Unit
        override suspend fun deleteCategory(category: Category) = Unit
        override suspend fun replaceAllCategories(categories: List<Category>) = Unit
    }
}
