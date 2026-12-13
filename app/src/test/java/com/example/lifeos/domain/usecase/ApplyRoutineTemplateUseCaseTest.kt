package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.BuiltInRoutines
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ApplyRoutineTemplateUseCaseTest {

    @Test
    fun createsMorningRoutineItemsOnce() = runBlocking {
        val tasks = FakeTaskRepository()
        val habits = FakeHabitRepository(tasks)
        val categories = FakeCategoryRepository(
            listOf(Category(id = 1L, name = "Kişisel", color = 1L, icon = "✨"))
        )
        val useCase = ApplyRoutineTemplateUseCase(
            addTaskUseCase = AddTaskUseCase(tasks, EnsureRepeatingTasksUseCase(tasks)),
            taskRepository = tasks,
            habitRepository = habits,
            categoryRepository = categories,
        )

        val first = useCase(BuiltInRoutines.morning, date = LocalDate.of(2026, 3, 9))
        val second = useCase(BuiltInRoutines.morning, date = LocalDate.of(2026, 3, 9))

        assertEquals(3, first.created.size)
        assertEquals(0, first.skippedExisting)
        assertEquals(0, second.created.size)
        assertEquals(3, second.skippedExisting)
        assertTrue(tasks.tasks.any { it.kind == LifeItemKind.HABIT && it.title == "Su iç" })
        assertTrue(tasks.tasks.any { it.kind == LifeItemKind.TASK && it.title == "Günü gözden geçir" })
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

    private class FakeHabitRepository(
        private val tasks: FakeTaskRepository,
    ) : HabitRepository {
        override fun observeActiveHabits(): Flow<List<Task>> = emptyFlow()
        override suspend fun getActiveHabits(): List<Task> =
            tasks.tasks.filter { it.kind == LifeItemKind.HABIT && !it.isArchived }
        override fun observeCompletionsForDate(date: LocalDate): Flow<List<HabitCompletion>> =
            emptyFlow()
        override suspend fun getCompletionsForDate(date: LocalDate): List<HabitCompletion> =
            emptyList()
        override suspend fun getCompletion(habitId: Long, date: LocalDate): HabitCompletion? = null
        override suspend fun upsertCompletion(completion: HabitCompletion) = Unit
        override suspend fun deleteCompletion(habitId: Long, date: LocalDate) = Unit
        override suspend fun getAllCompletions(): List<HabitCompletion> = emptyList()
        override fun observeAllCompletions(): Flow<List<HabitCompletion>> = emptyFlow()
        override suspend fun replaceAllCompletions(completions: List<HabitCompletion>) = Unit
    }
}
