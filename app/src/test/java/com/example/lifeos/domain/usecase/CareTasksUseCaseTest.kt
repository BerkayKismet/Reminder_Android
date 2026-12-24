package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.CareTemplates
import com.example.lifeos.domain.FakeAssetRepository
import com.example.lifeos.domain.FakeSharedListRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.SharedListActivityComposer
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.AssetType
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SharedListPackage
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

class CareTasksUseCaseTest {

    private val assets = FakeAssetRepository()
    private val tasks = FakeTaskRepository()
    private val lists = FakeSharedListRepository()
    private val create = CreateCareTasksUseCase(
        assets,
        tasks,
        HomeCategoryRepository,
        lists,
        CreateSharedListUseCase(lists),
        AddTaskUseCase(tasks, EnsureRepeatingTasksUseCase(tasks)),
    )
    private val toggle = ToggleTaskCompletionUseCase(tasks)
    private val setMember = SetSharedCompletionMemberUseCase(tasks)
    private val today = LocalDate.now()
    private val petTemplates = CareTemplates.forType(AssetType.PET)

    private suspend fun cat(): Long =
        assets.insertAsset(Asset(displayName = "Boncuk", assetType = AssetType.PET))

    @Test
    fun selectedTemplatesBecomeSharedTasksAndRetryDoesNotDuplicate() = runBlocking {
        val id = cat()
        val chosen = petTemplates.take(2)

        val created = create(id, chosen, null, "Boncuk bakımı", today)!!

        assertEquals(listOf("Boncuk: Mama ver", "Boncuk: Suyunu tazele"), created.map { it.title })
        assertTrue(created.all { it.assetId == id && it.sharedListId != null && it.date == today })
        assertTrue(created.all { it.repeatType == RepeatType.AFTER_COMPLETION && it.repeatInterval == 1 })

        val again = create(id, petTemplates.take(3), created.first().sharedListId, "", today)!!
        assertEquals(listOf("Boncuk: Kum veya kafes temizliği"), again.map { it.title })
        assertEquals(3, tasks.tasks.size)
    }

    @Test
    fun unusableInputWritesNothing() = runBlocking {
        val id = cat()

        assertNull(create(id, CareTemplates.forType(AssetType.PLANT).take(1), null, "Liste", today))
        assertNull(create(id, petTemplates.take(1), 99L, "Liste", today))
        assertNull(create(id, petTemplates.take(1), null, "  ", today))
        assertNull(create(id, emptyList(), null, "Liste", today))
        assertTrue(tasks.tasks.isEmpty())
    }

    @Test
    fun completionRecordsMemberAndNextOccurrenceStartsClean() = runBlocking {
        val task = create(cat(), petTemplates.take(1), null, "Boncuk bakımı", today)!!.single()

        val result = toggle(task.id, isCompleted = true, completedOn = today, completedBy = " Ayşe ")

        assertEquals("Ayşe", result.task?.sharedCompletion?.by)
        assertNull(result.successor?.sharedCompletion)
        assertEquals(today.plusDays(1), result.successor?.date)
        val list = lists.getSharedListById(task.sharedListId!!)!!
        val board = SharedListActivityComposer.compose(listOf(list), mapOf(list.id to tasks.tasks.toList()))
        assertEquals(task.id, board.listActivities.single().lastDone?.id)
        val row = SharedListPackage.shareableRows(list, tasks.tasks.toList()).getValue(task.id)
        assertEquals("Ayşe", row.completion?.by)

        val reopened = toggle(task.id, isCompleted = false)
        assertNull(reopened.task?.sharedCompletion)
    }

    @Test
    fun memberCanBeAddedLaterWithoutMovingTheCompletionTime() = runBlocking {
        val task = create(cat(), petTemplates.take(1), null, "Boncuk bakımı", today)!!.single()
        assertEquals(false, setMember(task.id, "Ali"))

        val completed = toggle(task.id, isCompleted = true).task!!
        assertNotNull(completed.sharedCompletion)
        assertNull(completed.sharedCompletion?.by)

        assertEquals(false, setMember(task.id, "   "))
        assertTrue(setMember(task.id, "Ali"))
        val saved = tasks.getTaskById(task.id)!!.sharedCompletion!!
        assertEquals("Ali", saved.by)
        assertEquals(completed.sharedCompletion?.at, saved.at)
    }

    private object HomeCategoryRepository : CategoryRepository {
        private val home = Category(id = 1, name = "Ev", color = 0L)
        override fun getAllCategories(): Flow<List<Category>> = flowOf(listOf(home))
        override suspend fun getAllCategoriesSync(): List<Category> = listOf(home)
        override suspend fun insertCategory(category: Category): Long = 0
        override suspend fun updateCategory(category: Category) = Unit
        override suspend fun deleteCategory(category: Category) = Unit
        override suspend fun replaceAllCategories(categories: List<Category>) = Unit
    }
}
