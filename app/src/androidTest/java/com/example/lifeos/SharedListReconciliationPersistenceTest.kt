package com.example.lifeos

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupCatalogJson
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.local.dao.TaskDao
import com.example.lifeos.data.local.entity.TaskEntity
import com.example.lifeos.data.repository.DefaultSharedListRepository
import com.example.lifeos.data.repository.SafSharedListPackageRepository
import com.example.lifeos.domain.model.SharedListChoice
import com.example.lifeos.domain.model.SharedListMembership
import com.example.lifeos.domain.model.SharedListPackage
import com.example.lifeos.domain.repository.SharedListAccessEndedException
import com.example.lifeos.domain.repository.SharedListPreviewChangedException
import com.example.lifeos.domain.usecase.CreateSharedListUseCase
import com.example.lifeos.domain.usecase.JoinSharedListByInviteCodeUseCase
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedListReconciliationPersistenceTest {
    @Test
    fun twoLocalCopiesMergeWithExplicitDeleteChoiceAndIgnoreReplayedFiles() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File.createTempFile("shared-list", ".json", context.cacheDir)
        val uri = Uri.fromFile(file).toString()
        val ownerDb = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        val peerDb = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        try {
            val ownerLists = DefaultSharedListRepository(ownerDb.sharedListDao())
            val peerLists = DefaultSharedListRepository(peerDb.sharedListDao())
            val createOwnerList = CreateSharedListUseCase(ownerLists)
            val owner = SafSharedListPackageRepository(context, ownerDb, createOwnerList)
            val peer = SafSharedListPackageRepository(context, peerDb, CreateSharedListUseCase(peerLists))
            val legacyCopy = SharedListPackage(java.util.UUID.randomUUID().toString(), "Ev", listOf(
                SharedListPackage.Row("Süt", false), SharedListPackage.Row("Ekmek", false),
            ))
            assertTrue(owner.importPackage(legacyCopy))
            val ownerId = ownerLists.getAllSharedLists().single().id

            val initialExport = owner.prepare(ownerId)
            assertNull(ownerLists.getSharedListById(ownerId)?.sharingId)
            owner.write(uri, initialExport)
            val initial = peer.read(uri)
            assertTrue(peer.importPackage(initial))
            val peerId = peerLists.getAllSharedLists().single().id

            val ownerTasks = ownerDb.taskDao()
            val peerTasks = peerDb.taskDao()
            val ownerMilk = ownerTasks.row(ownerId, "Süt")
            val peerMilk = peerTasks.row(peerId, "Süt")
            val peerBread = peerTasks.row(peerId, "Ekmek")
            ownerTasks.updateDeletedAt(ownerMilk.id, 1)
            peerTasks.updateTask(peerMilk.copy(title = "Yulaf sütü"))
            peerTasks.updateTask(peerBread.copy(isCompleted = true))
            peer.write(uri, peer.prepare(peerId))
            val update = owner.read(uri)

            val stale = checkNotNull(owner.previewMerge(update))
            val ownerBread = ownerTasks.row(ownerId, "Ekmek")
            ownerTasks.updateTask(ownerBread.copy(title = "Tam buğday ekmeği"))
            try {
                owner.merge(stale, emptyMap())
                error("Stale preview applied")
            } catch (_: SharedListPreviewChangedException) {
                assertEquals("Tam buğday ekmeği", ownerTasks.getTasksBySharedListId(ownerId).single().title)
            }

            val fresh = checkNotNull(owner.previewMerge(update))
            val choices = fresh.changes.associate { change ->
                assertTrue(change.isConflict)
                change.incoming.rowId to if (change.local?.row == null) {
                    SharedListChoice.LOCAL
                } else {
                    SharedListChoice.INCOMING
                }
            }
            owner.merge(fresh, choices)
            assertTrue(ownerTasks.row(ownerId, "Ekmek").isCompleted)
            assertTrue(checkNotNull(owner.previewMerge(update)).changes.isEmpty())
            assertTrue(checkNotNull(owner.previewMerge(initial)).changes.isEmpty())
            assertEquals(1, ownerTasks.getTasksBySharedListId(ownerId).size)

            owner.write(uri, owner.prepare(ownerId))
            val resolved = checkNotNull(peer.previewMerge(peer.read(uri)))
            assertTrue(resolved.changes.none { it.isConflict })
            peer.merge(resolved, emptyMap())
            assertEquals(listOf("Ekmek"), peerTasks.getTasksBySharedListId(peerId).map { it.title })

            val stored = ownerLists.getAllSharedLists().single()
            val backupLists = BackupCatalogJson.sharedListsToJson(listOf(stored))
            assertEquals(stored, BackupCatalogJson.sharedListsFrom(backupLists).single())
            val old = BackupCatalogJson.sharedListsFrom(JSONArray(
                """[{"id":1,"displayName":"Ev","inviteCode":"ABCDEFGH"}]""",
            )).single()
            assertNull(old.sharingId)
            assertTrue(old.trackedRows.isEmpty())
            assertFalse(old.sharingPaused)
            assertTrue(old.revokedPackageIds.isEmpty())
        } finally {
            ownerDb.close()
            peerDb.close()
            file.delete()
        }
    }

    @Test
    fun ownerCanStopSendingAndRestartWithNewAccess() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File.createTempFile("shared-list-access", ".json", context.cacheDir)
        val uri = Uri.fromFile(file).toString()
        val ownerDb = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        val peerDb = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        try {
            val ownerLists = DefaultSharedListRepository(ownerDb.sharedListDao())
            val peerLists = DefaultSharedListRepository(peerDb.sharedListDao())
            val createOwnerList = CreateSharedListUseCase(ownerLists)
            val owner = SafSharedListPackageRepository(context, ownerDb, createOwnerList)
            val peer = SafSharedListPackageRepository(context, peerDb, CreateSharedListUseCase(peerLists))
            val row = SharedListPackage.Row("Ekmek", false)
            val seed = SharedListPackage(java.util.UUID.randomUUID().toString(), "Ev", listOf(row))
            assertTrue(owner.importPackage(seed))
            val list = ownerLists.getAllSharedLists().single()
            owner.write(uri, owner.prepare(list.id))
            val original = peer.read(uri)
            assertTrue(peer.importPackage(original))
            val member = peerLists.getAllSharedLists().single()
            assertEquals(SharedListMembership.MEMBER, member.membership)
            assertTrue(runCatching { peer.pauseSharing(member.id) }.isFailure)

            val stagedSend = owner.prepare(list.id)
            val stagedMerge = checkNotNull(owner.previewMerge(original))
            val originalBytes = file.readBytes()
            owner.pauseSharing(list.id)
            owner.pauseSharing(list.id)
            assertNull(JoinSharedListByInviteCodeUseCase(ownerLists)(list.inviteCode))
            assertNull(JoinSharedListByInviteCodeUseCase(peerLists)(list.inviteCode))
            assertTrue(runCatching { owner.prepare(list.id) }.exceptionOrNull() is SharedListAccessEndedException)
            assertTrue(runCatching { owner.write(uri, stagedSend) }.exceptionOrNull() is SharedListAccessEndedException)
            assertTrue(runCatching { owner.merge(stagedMerge, emptyMap()) }.exceptionOrNull() is SharedListAccessEndedException)
            assertTrue(originalBytes.contentEquals(file.readBytes()))
            assertEquals("Ekmek", ownerDb.taskDao().getTasksBySharedListId(list.id).single().title)

            val paused = ownerLists.getAllSharedLists().single()
            assertTrue(paused.sharingPaused)
            assertEquals(setOf(original.packageId), paused.revokedPackageIds)
            val backup = BackupCatalogJson.sharedListsToJson(listOf(paused))
            peerLists.replaceAllSharedLists(BackupCatalogJson.sharedListsFrom(backup))
            assertEquals(paused, peerLists.getAllSharedLists().single())
            assertTrue(runCatching { peer.importPackage(original) }.exceptionOrNull() is SharedListAccessEndedException)

            owner.resumeSharing(list.id)
            val resumed = ownerLists.getAllSharedLists().single()
            assertFalse(resumed.sharingPaused)
            assertNotEquals(list.inviteCode, resumed.inviteCode)
            assertNull(JoinSharedListByInviteCodeUseCase(ownerLists)(list.inviteCode))
            assertTrue(runCatching { owner.importPackage(original) }.exceptionOrNull() is SharedListAccessEndedException)
            val next = owner.prepare(list.id)
            assertNotEquals(original.packageId, next.snapshot.packageId)
            assertEquals(listOf(row), next.snapshot.rows)
            owner.write(uri, next)
            assertTrue(peer.importPackage(peer.read(uri)))
        } finally {
            ownerDb.close()
            peerDb.close()
            file.delete()
        }
    }

    private suspend fun TaskDao.row(listId: Long, title: String): TaskEntity =
        getTasksBySharedListId(listId).single { it.title == title }
}
