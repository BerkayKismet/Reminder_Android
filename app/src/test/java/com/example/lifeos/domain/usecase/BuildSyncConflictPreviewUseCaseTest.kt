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
import com.example.lifeos.domain.sync.SyncSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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

        val (
            remoteCreatedAtEpochMs,
            remoteContentVersion,
            localTaskCount,
            remoteTaskCount,
            localPeopleCount,
            remotePeopleCount,
            localSharedListCount,
            remoteSharedListCount,
            localCategoryCount,
            remoteCategoryCount,
            policy,
        ) = useCase(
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

        assertEquals(1_700_000_000_000L, remoteCreatedAtEpochMs)
        assertEquals(16, remoteContentVersion)
        assertEquals(2, localTaskCount)
        assertEquals(3, remoteTaskCount)
        assertEquals(1, localPeopleCount)
        assertEquals(2, remotePeopleCount)
        assertEquals(1, localSharedListCount)
        assertEquals(1, remoteSharedListCount)
        assertEquals(1, localCategoryCount)
        assertEquals(4, remoteCategoryCount)
        assertEquals(SyncConflictResolver.DefaultPolicy, policy)
    }

    @Test
    fun treatsInvalidJsonAsEmptyRemoteCounts() = runBlocking {
        val useCase = BuildSyncConflictPreviewUseCase(
            FakeTaskRepository(),
            FakePersonRepository(),
            FakeSharedListRepository(),
            FakeCategoryRepository(emptyList()),
        )

        val (
            remoteCreatedAtEpochMs,
            remoteContentVersion,
            localTaskCount,
            remoteTaskCount,
            localPeopleCount,
            remotePeopleCount,
            localSharedListCount,
            remoteSharedListCount,
            localCategoryCount,
            remoteCategoryCount,
            policy,
        ) = useCase(
            remote = SyncSnapshot(
                payloadUtf8 = "x",
                contentVersion = 1,
                createdAtEpochMs = 0L,
            ),
            plainJson = "not-json",
        )

        assertEquals(0L, remoteCreatedAtEpochMs)
        assertEquals(1, remoteContentVersion)
        assertEquals(0, localTaskCount)
        assertEquals(0, remoteTaskCount)
        assertEquals(0, localPeopleCount)
        assertEquals(0, remotePeopleCount)
        assertEquals(0, localSharedListCount)
        assertEquals(0, remoteSharedListCount)
        assertEquals(0, localCategoryCount)
        assertEquals(0, remoteCategoryCount)
        assertEquals(SyncConflictResolver.DefaultPolicy, policy)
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
