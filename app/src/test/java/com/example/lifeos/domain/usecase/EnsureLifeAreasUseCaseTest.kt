package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.LifeAreas
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnsureLifeAreasUseCaseTest {

    @Test
    fun insertsMissingLifeAreaSeeds() = runBlocking {
        val repo = FakeCategoryRepository()
        val useCase = EnsureLifeAreasUseCase(repo)

        useCase()

        val names = repo.getAllCategoriesSync().map { it.name }.toSet()
        assertTrue(names.containsAll(LifeAreas.DEFAULT_SEEDS.map { it.name }))
        assertEquals(LifeAreas.DEFAULT_SEEDS.size, repo.getAllCategoriesSync().size)
    }

    @Test
    fun doesNotDuplicateExistingAreas() = runBlocking {
        val existingSeed = LifeAreas.DEFAULT_SEEDS.first()
        val repo = FakeCategoryRepository(
            mutableListOf(
                Category(
                    id = 10L,
                    name = existingSeed.name,
                    color = existingSeed.color,
                    icon = existingSeed.icon,
                ),
            ),
        )
        val useCase = EnsureLifeAreasUseCase(repo)

        useCase()

        assertEquals(LifeAreas.DEFAULT_SEEDS.size, repo.getAllCategoriesSync().size)
        assertEquals(
            1,
            repo.getAllCategoriesSync().count { it.name.equals(existingSeed.name, ignoreCase = true) },
        )
    }

    private class FakeCategoryRepository(
        private val categories: MutableList<Category> = mutableListOf(),
    ) : CategoryRepository {
        private var nextId = 1L

        override fun getAllCategories(): Flow<List<Category>> = flowOf(categories)
        override suspend fun getAllCategoriesSync(): List<Category> = categories.toList()

        override suspend fun insertCategory(category: Category): Long {
            val id = if (category.id == 0L) nextId++ else category.id
            categories += category.copy(id = id)
            return id
        }

        override suspend fun updateCategory(category: Category) = Unit
        override suspend fun deleteCategory(category: Category) = Unit
        override suspend fun replaceAllCategories(categories: List<Category>) {
            this.categories.clear()
            this.categories += categories
        }
    }
}
