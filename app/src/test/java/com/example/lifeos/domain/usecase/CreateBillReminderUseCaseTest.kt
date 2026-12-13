package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeAssetRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CreateBillReminderUseCaseTest {

    @Test
    fun createsMonthlyTaskInFinanceArea() = runBlocking {
        val tasks = FakeTaskRepository()
        val assets = FakeAssetRepository()
        val categories = FakeCategoryRepository(
            listOf(
                Category(id = 1L, name = "Ev", color = 1L),
                Category(id = 2L, name = "Finans", color = 2L),
            ),
        )
        val ensure = EnsureRepeatingTasksUseCase(tasks)
        val useCase = CreateBillReminderUseCase(
            categories,
            assets,
            AddTaskUseCase(tasks, ensure),
        )

        val task = useCase(
            title = "Netflix",
            startDate = LocalDate.of(2026, 3, 10),
        )

        requireNotNull(task)
        assertEquals("Netflix", task.title)
        assertEquals(LifeItemKind.TASK, task.kind)
        assertEquals(2L, task.categoryId)
        assertEquals(RepeatType.MONTHLY, task.repeatType)
        assertEquals(true, task.isRepeating)
        assertNull(task.assetId)
    }

    @Test
    fun linksOptionalAsset() = runBlocking {
        val tasks = FakeTaskRepository()
        val assets = FakeAssetRepository()
        val assetId = assets.insertAsset(Asset(displayName = "Araba"))
        val categories = FakeCategoryRepository(
            listOf(Category(id = 9L, name = "Finans", color = 1L)),
        )
        val ensure = EnsureRepeatingTasksUseCase(tasks)
        val useCase = CreateBillReminderUseCase(
            categories,
            assets,
            AddTaskUseCase(tasks, ensure),
        )

        val task = useCase(title = "Kasko", assetId = assetId)

        assertEquals(assetId, task?.assetId)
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
