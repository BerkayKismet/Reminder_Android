package com.example.lifeos

import android.content.Context
import android.net.Uri
import com.example.lifeos.data.local.entity.CategoryEntity
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupCatalogJson
import com.example.lifeos.data.backup.BackupTaskJson
import com.example.lifeos.data.backup.SharedListPackageJson
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.repository.DefaultSharedListRepository
import com.example.lifeos.data.repository.SafSharedListPackageRepository
import com.example.lifeos.domain.model.SharedCompletion
import com.example.lifeos.domain.model.SharedListPackage
import com.example.lifeos.domain.model.SharedListRevision
import com.example.lifeos.domain.model.ShoppingItem
import com.example.lifeos.domain.usecase.CreateSharedListUseCase
import java.util.UUID
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedListPackagePersistenceTest {
    private val snapshot = SharedListPackage(
        packageId = UUID.randomUUID().toString(),
        displayName = "Alışveriş",
        rows = listOf(SharedListPackage.Row("Süt", true), SharedListPackage.Row("Ekmek", false)),
    )

    @Test
    fun duplicateImportsPreserveExistingListsAndCreateOneCopy() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        try {
            val lists = DefaultSharedListRepository(db.sharedListDao())
            val create = CreateSharedListUseCase(lists)
            val original = checkNotNull(create(snapshot.displayName))
            val packages = SafSharedListPackageRepository(context, db, create)
            val decoded = SharedListPackageJson.decode(SharedListPackageJson.encode(snapshot))

            val results = List(2) { async { packages.importPackage(decoded) } }.awaitAll()
            assertEquals(1, results.count { it })
            assertFalse(packages.importPackage(decoded))
            assertEquals(original, lists.getSharedListById(original.id))
            val copy = lists.getAllSharedLists().single { it.id != original.id }
            assertEquals(snapshot.packageId, copy.sourcePackageId)
            val rows = db.taskDao().getTasksBySharedListId(copy.id).sortedBy { it.manualOrder }
            assertEquals(snapshot.rows, rows.map { SharedListPackage.Row(it.title, it.isCompleted) })
            assertTrue(rows.all { !it.hasNotification && it.toDomain().description.isEmpty() })
            assertEquals(
                copy,
                BackupCatalogJson.sharedListsFrom(BackupCatalogJson.sharedListsToJson(listOf(copy))).single(),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun shoppingDetailsSurvivePackageRoomAndBackupRoundTrip() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val item = checkNotNull(ShoppingItem.parse("1,25", "kg", "Manav"))
        val row = SharedListPackage.Row("Domates", true, shoppingItem = item)
        val packageWithShopping = snapshot.copy(
            rows = listOf(row),
            revisions = listOf(
                SharedListRevision(UUID.randomUUID().toString(), UUID.randomUUID().toString(), emptySet(), row),
            ),
        )
        val db = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        try {
            val lists = DefaultSharedListRepository(db.sharedListDao())
            val packages = SafSharedListPackageRepository(context, db, CreateSharedListUseCase(lists))
            val decoded = SharedListPackageJson.decode(SharedListPackageJson.encode(packageWithShopping))
            assertEquals(packageWithShopping, decoded)
            assertTrue(packages.importPackage(decoded))
            val list = lists.getAllSharedLists().single()
            val task = db.taskDao().getTasksBySharedListId(list.id).single().toDomain()
            assertEquals(item, task.shoppingItem)

            val backup = BackupTaskJson.tasksToJson(listOf(task))
            assertEquals(item, BackupTaskJson.tasksFrom(backup).single().shoppingItem)
            backup.getJSONObject(0).remove("shoppingItem")
            assertNull(BackupTaskJson.tasksFrom(backup).single().shoppingItem)
        } finally {
            db.close()
        }
    }

    @Test
    fun completionSurvivesPackageRoomAndBackupRoundTrip() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val completion = SharedCompletion(at = 1_000, by = "Ayşe")
        val row = SharedListPackage.Row("Boncuk: Mama ver", true, completion = completion)
        val packageWithCompletion = snapshot.copy(
            rows = listOf(row),
            revisions = listOf(
                SharedListRevision(UUID.randomUUID().toString(), UUID.randomUUID().toString(), emptySet(), row),
            ),
        )
        val db = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        try {
            val lists = DefaultSharedListRepository(db.sharedListDao())
            val packages = SafSharedListPackageRepository(context, db, CreateSharedListUseCase(lists))
            val decoded = SharedListPackageJson.decode(SharedListPackageJson.encode(packageWithCompletion))
            assertEquals(packageWithCompletion, decoded)
            assertTrue(packages.importPackage(decoded))
            val list = lists.getAllSharedLists().single()
            val task = db.taskDao().getTasksBySharedListId(list.id).single().toDomain()
            assertEquals(completion, task.sharedCompletion)

            val backup = BackupTaskJson.tasksToJson(listOf(task))
            assertEquals(completion, BackupTaskJson.tasksFrom(backup).single().sharedCompletion)
            backup.getJSONObject(0).remove("sharedCompletion")
            assertNull(BackupTaskJson.tasksFrom(backup).single().sharedCompletion)
        } finally {
            db.close()
        }
    }

    @Test
    fun incomingCompletionOpensTheNextCareTaskOnce() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        try {
            val lists = DefaultSharedListRepository(db.sharedListDao())
            val create = CreateSharedListUseCase(lists)
            val packages = SafSharedListPackageRepository(context, db, create)
            val list = checkNotNull(create("Bakım"))
            val categoryId = db.categoryDao().insertCategory(CategoryEntity(name = "Ev", color = 0))
            db.taskDao().insertTask(
                Task(
                    title = "Boncuk: Mama ver",
                    date = LocalDate.of(2026, 1, 1),
                    isRepeating = true,
                    repeatInterval = 1,
                    repeatType = RepeatType.AFTER_COMPLETION,
                    categoryId = categoryId,
                    sharedListId = list.id,
                ).toEntity(),
            )
            val outgoing = packages.prepare(list.id)
            val file = context.cacheDir.resolve("care-list.json")
            packages.write(Uri.fromFile(file).toString(), outgoing)
            val original = outgoing.snapshot.revisions.orEmpty().single()
            val done = checkNotNull(original.row).copy(
                isCompleted = true,
                completion = SharedCompletion(at = System.currentTimeMillis(), by = "Ali"),
            )
            val incoming = outgoing.snapshot.copy(
                rows = listOf(done),
                revisions = listOf(
                    SharedListRevision(
                        original.rowId,
                        UUID.randomUUID().toString(),
                        original.ancestors + original.revisionId,
                        done,
                    ),
                ),
            )

            packages.merge(checkNotNull(packages.previewMerge(incoming)), emptyMap())
            packages.merge(checkNotNull(packages.previewMerge(incoming)), emptyMap())

            val rows = db.taskDao().getTasksBySharedListId(list.id).map { it.toDomain() }
            assertEquals(2, rows.size)
            assertEquals("Ali", rows.single { it.isCompleted }.sharedCompletion?.by)
            assertEquals(LocalDate.now().plusDays(1), rows.single { !it.isCompleted }.date)
            file.delete()
            Unit
        } finally {
            db.close()
        }
    }

    @Test
    fun rejectsNonPackageThenAcceptsValidPackageAndReadsOldBackup() {
        assertThrows(Exception::class.java) {
            SharedListPackageJson.decode("""{"version":46,"tasks":[]}""".toByteArray())
        }
        val bytes = SharedListPackageJson.encode(snapshot)
        assertEquals(snapshot, SharedListPackageJson.decode(bytes))
        val legacy = JSONArray("""[{"id":5,"displayName":"Ev","inviteCode":"ABCDEFGH"}]""")
        assertNull(BackupCatalogJson.sharedListsFrom(legacy).single().sourcePackageId)
    }
}
