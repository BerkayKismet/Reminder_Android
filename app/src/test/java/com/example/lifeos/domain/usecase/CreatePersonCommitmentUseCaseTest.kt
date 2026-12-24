package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.PersonCommitmentKind
import com.example.lifeos.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CreatePersonCommitmentUseCaseTest {
    private val people = FakePersonRepository()
    private val tasks = FakeTaskRepository()
    private val categories = object : CategoryRepository {
        private val entries = listOf(Category(id = 7, name = "İlişkiler", color = 0L))
        override fun getAllCategories() = flowOf(entries)
        override suspend fun getAllCategoriesSync() = entries
        override suspend fun insertCategory(category: Category) = category.id
        override suspend fun updateCategory(category: Category) = Unit
        override suspend fun deleteCategory(category: Category) = Unit
        override suspend fun replaceAllCategories(categories: List<Category>) = Unit
    }
    private val create = CreatePersonCommitmentUseCase(
        people, categories, AddTaskUseCase(tasks, EnsureRepeatingTasksUseCase(tasks)),
    )
    private val due = LocalDate.of(2026, 4, 12)

    @Test
    fun loansRetainDirectionAndCompleteThroughReminderWorkflow() = runBlocking {
        val personId = people.insertPerson(Person(displayName = "Ada"))
        for (kind in listOf(PersonCommitmentKind.BORROWED, PersonCommitmentKind.LENT)) {
            val loan = requireNotNull(create(personId, kind, " Kitap ", due))
            assertEquals("Kitap", loan.title)
            assertEquals(personId, loan.personId)
            assertEquals(due, loan.date)
            assertEquals(kind, loan.personCommitment)
            assertEquals(LifeItemKind.REMINDER, loan.kind)
            assertTrue(loan.hasNotification)
            assertTrue(loan.isPrivate)
            assertNull(loan.sharedListId)

            val returned = ToggleTaskCompletionUseCase(tasks)(loan.id, isCompleted = true)
            assertTrue(returned.isCompleted)
            assertTrue(requireNotNull(tasks.getTaskById(loan.id)).isCompleted)
            assertNull(returned.successor)
        }
    }

    @Test
    fun blankPromiseCanBeRetriedAndArchivedPersonRejectsNewCommitment() = runBlocking {
        val personId = people.insertPerson(Person(displayName = "Ada"))
        assertNull(create(personId, PersonCommitmentKind.PROMISE, "  ", due))
        assertTrue(tasks.tasks.isEmpty())

        val promise = requireNotNull(create(personId, PersonCommitmentKind.PROMISE, "Kitabı getir", due))
        assertEquals(LifeItemKind.TASK, promise.kind)
        assertEquals(PersonCommitmentKind.PROMISE, promise.personCommitment)
        assertFalse(promise.isCompleted)

        people.archivePerson(personId)
        assertNull(create(personId, PersonCommitmentKind.BORROWED, "Kalem", due))
        assertEquals(1, tasks.tasks.size)
    }
}
