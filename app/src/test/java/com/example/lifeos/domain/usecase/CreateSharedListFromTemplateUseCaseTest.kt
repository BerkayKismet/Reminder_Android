package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeSharedListRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.SharedListTemplate
import com.example.lifeos.domain.model.ShoppingItem
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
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

    @Test
    fun shoppingMergeRequiresConfirmationAndSupportsSeparateRows() = runBlocking {
        val lists = FakeSharedListRepository()
        val tasks = FakeTaskRepository()
        val create = CreateSharedListUseCase(lists)
        val list = checkNotNull(create("Market"))
        val categories = FakeCategoryRepository(listOf(Category(id = 1, name = "Ev", color = 1)))
        val shopping = ManageShoppingListUseCase(tasks, lists, categories, create)
        val milk = checkNotNull(ShoppingItem.parse("1,25", "L", "Süt"))
        val extra = checkNotNull(ShoppingItem.parse("0.5", "l", "süt"))

        assertNull(shopping.add(list.id, "Süt", milk))
        val candidate = checkNotNull(shopping.add(list.id, " SÜT ", extra))
        assertEquals(milk, tasks.tasks.single().shoppingItem)

        shopping.add(list.id, "SÜT", extra, mergeWith = candidate)
        assertEquals("1.75", tasks.tasks.single().shoppingItem?.amount?.toPlainString())
        val stale = runCatching { shopping.add(list.id, "SÜT", extra, mergeWith = candidate) }
        assertTrue(stale.exceptionOrNull() is IllegalStateException)

        shopping.add(list.id, "SÜT", extra, separate = true)
        assertNull(shopping.add(list.id, "Süt", extra.copy(unit = "adet")))
        assertNull(shopping.add(list.id, "Süt", extra.copy(aisle = "Soğuk")))
        assertEquals(4, tasks.tasks.size)
    }

    @Test
    fun shoppingCopyUsesSelectedRowsAndResetsCompletion() = runBlocking {
        val lists = FakeSharedListRepository()
        val tasks = FakeTaskRepository()
        val create = CreateSharedListUseCase(lists)
        val source = checkNotNull(create("Geçen hafta"))
        val shopping = ManageShoppingListUseCase(tasks, lists, FakeCategoryRepository(emptyList()), create)
        val item = checkNotNull(ShoppingItem.parse("2", "adet", "Sebze"))
        val checked = tasks.insertTask(
            Task(title = "Domates", categoryId = 1, sharedListId = source.id, shoppingItem = item, isCompleted = true),
        )
        val other = tasks.insertTask(Task(title = "Ekmek", categoryId = 1, sharedListId = source.id))

        val destination = shopping.copyToNewList(source.id, setOf(checked.id), "Bu hafta")
        val copy = tasks.getTasksBySharedListId(destination).single()
        assertEquals(item, copy.shoppingItem)
        assertEquals(checked.title, copy.title)
        assertFalse(copy.isCompleted)
        assertTrue(copy.id != checked.id)
        assertEquals(listOf(checked, other), tasks.getTasksBySharedListId(source.id))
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
