package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.FakeSharedListRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.sync.SyncConflictResolver
import com.example.lifeos.domain.sync.SyncDiffEntry
import com.example.lifeos.domain.sync.SyncDiffKind
import com.example.lifeos.domain.sync.SyncSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BuildSyncConflictPreviewUseCaseTest {

    @Test
    fun buildsPreviewFromLocalCountsAndRemoteJson() = runBlocking {
        val tasks = FakeTaskRepository()
        tasks.insertTask(Task(title = "A", date = LocalDate.of(2026, 3, 10), categoryId = 1))
        tasks.insertTask(Task(title = "B", date = LocalDate.of(2026, 3, 11), categoryId = 1))
        val people = FakePersonRepository()
        people.insertPerson(Person(displayName = "Ali"))
        val lists = FakeSharedListRepository()
        lists.insertSharedList(SharedList(displayName = "Ev", inviteCode = "ABCD2345"))
        val categories = FakeCategoryRepository(
            listOf(Category(id = 1, name = "Genel", color = 0L)),
        )
        val useCase = BuildSyncConflictPreviewUseCase(tasks, people, lists, categories)

        val preview = useCase(
            remote = SyncSnapshot(
                payloadUtf8 = "{}",
                contentVersion = 16,
                createdAtEpochMs = 1_700_000_000_000L,
            ),
            plainJson = """
                {
                  "tasks": [{}, {}, {}],
                  "people": [{}, {}],
                  "sharedLists": [{}],
                  "categories": [{}, {}, {}, {}]
                }
            """.trimIndent(),
        )

        assertEquals(1_700_000_000_000L, preview.remoteCreatedAtEpochMs)
        assertEquals(16, preview.remoteContentVersion)
        assertEquals(2, preview.localTaskCount)
        assertEquals(3, preview.remoteTaskCount)
        assertEquals(1, preview.localPeopleCount)
        assertEquals(2, preview.remotePeopleCount)
        assertEquals(1, preview.localSharedListCount)
        assertEquals(1, preview.remoteSharedListCount)
        assertEquals(1, preview.localCategoryCount)
        assertEquals(4, preview.remoteCategoryCount)
        assertEquals(SyncConflictResolver.DefaultPolicy, preview.policy)
        assertTrue(preview.recordDiffs.any { it is SyncDiffEntry.LocalOnly && it.kind == SyncDiffKind.TASK })
    }

    @Test
    fun equalCountsStillListChangedTitles() = runBlocking {
        val tasks = FakeTaskRepository()
        tasks.insertTask(
            Task(id = 5, title = "Yerel başlık", date = LocalDate.of(2026, 3, 10), categoryId = 1),
        )
        val useCase = BuildSyncConflictPreviewUseCase(
            tasks,
            FakePersonRepository(),
            FakeSharedListRepository(),
            FakeCategoryRepository(emptyList()),
        )

        val preview = useCase(
            remote = SyncSnapshot(
                payloadUtf8 = "x",
                contentVersion = 18,
                createdAtEpochMs = 42L,
            ),
            plainJson = """{"tasks":[{"id":5,"title":"Uzak başlık"}]}""",
        )

        assertEquals(1, preview.localTaskCount)
        assertEquals(1, preview.remoteTaskCount)
        assertTrue(preview.countsEqualButTitlesDiffer)
        assertEquals(
            listOf(
                SyncDiffEntry.ChangedTitle(
                    kind = SyncDiffKind.TASK,
                    id = 5,
                    localTitle = "Yerel başlık",
                    remoteTitle = "Uzak başlık",
                ),
            ),
            preview.recordDiffs,
        )
    }

    @Test
    fun treatsInvalidJsonAsEmptyRemoteCounts() = runBlocking {
        val useCase = BuildSyncConflictPreviewUseCase(
            FakeTaskRepository(),
            FakePersonRepository(),
            FakeSharedListRepository(),
            FakeCategoryRepository(emptyList()),
        )

        val preview = useCase(
            remote = SyncSnapshot(
                payloadUtf8 = "x",
                contentVersion = 1,
                createdAtEpochMs = 0L,
            ),
            plainJson = "not-json",
        )

        assertEquals(0L, preview.remoteCreatedAtEpochMs)
        assertEquals(1, preview.remoteContentVersion)
        assertEquals(0, preview.localTaskCount)
        assertEquals(0, preview.remoteTaskCount)
        assertEquals(0, preview.localPeopleCount)
        assertEquals(0, preview.remotePeopleCount)
        assertEquals(0, preview.localSharedListCount)
        assertEquals(0, preview.remoteSharedListCount)
        assertEquals(0, preview.localCategoryCount)
        assertEquals(0, preview.remoteCategoryCount)
        assertEquals(SyncConflictResolver.DefaultPolicy, preview.policy)
        assertTrue(preview.recordDiffs.isEmpty())
    }

    private class FakeCategoryRepository(
        private val categories: List<Category>,
    ) : CategoryRepository {
        override fun getAllCategories(): Flow<List<Category>> = flowOf(categories)

        override suspend fun getAllCategoriesSync(): List<Category> = categories

        override suspend fun insertCategory(category: Category): Long = error("unused")

        override suspend fun updateCategory(category: Category) = error("unused")

        override suspend fun deleteCategory(category: Category) = error("unused")

        override suspend fun replaceAllCategories(categories: List<Category>) = error("unused")
    }
}
