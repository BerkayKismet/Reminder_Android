package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeSharedListRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.SharedListTemplate
import com.example.lifeos.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateSharedListFromTemplateUseCaseTest {

    @Test
    fun createsShoppingListItemsFromTurkishDefaults() = runBlocking {
        val lists = FakeSharedListRepository()
        val tasks = FakeTaskRepository()
        val categories = FakeCategoryRepository(
            listOf(Category(id = 1L, name = "Ev", color = 1L, icon = "🏠")),
        )
        val useCase = CreateSharedListFromTemplateUseCase(
            createSharedList = CreateSharedListUseCase(lists),
            addTask = AddTaskUseCase(tasks, EnsureRepeatingTasksUseCase(tasks)),
            categoryRepository = categories,
        )

        val result = useCase(
            CreateSharedListFromTemplateParams(
                displayName = "Alışveriş",
                template = SharedListTemplate.SHOPPING,
            ),
        )

        assertNotNull(result)
        assertEquals(5, result!!.createdItemCount)
        assertEquals(5, tasks.tasks.count { it.sharedListId == result.list.id })
        assertTrue(tasks.tasks.any { it.title == "Süt" })
    }

    @Test
    fun usesExplicitItemTitles() = runBlocking {
        val lists = FakeSharedListRepository()
        val tasks = FakeTaskRepository()
        val categories = FakeCategoryRepository(
            listOf(Category(id = 1L, name = "Ev", color = 1L, icon = "🏠")),
        )
        val useCase = CreateSharedListFromTemplateUseCase(
            createSharedList = CreateSharedListUseCase(lists),
            addTask = AddTaskUseCase(tasks, EnsureRepeatingTasksUseCase(tasks)),
            categoryRepository = categories,
        )

        val result = useCase(
            CreateSharedListFromTemplateParams(
                displayName = "Özel",
                template = SharedListTemplate.NONE,
                itemTitles = listOf("  A  ", "", "B"),
            ),
        )

        assertEquals(2, result!!.createdItemCount)
        assertEquals(listOf("A", "B"), tasks.tasks.map { it.title })
    }

    @Test
    fun noneTemplateWithoutTitles_createsEmptyList() = runBlocking {
        val lists = FakeSharedListRepository()
        val tasks = FakeTaskRepository()
        val categories = FakeCategoryRepository(
            listOf(Category(id = 1L, name = "Ev", color = 1L, icon = "🏠")),
        )
        val useCase = CreateSharedListFromTemplateUseCase(
            createSharedList = CreateSharedListUseCase(lists),
            addTask = AddTaskUseCase(tasks, EnsureRepeatingTasksUseCase(tasks)),
            categoryRepository = categories,
        )

        val result = useCase(
            CreateSharedListFromTemplateParams(
                displayName = "Boş",
                template = SharedListTemplate.NONE,
            ),
        )

        assertEquals(0, result!!.createdItemCount)
        assertTrue(tasks.tasks.isEmpty())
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
