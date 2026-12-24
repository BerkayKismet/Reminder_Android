package com.example.lifeos

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupTaskJson
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.repository.DefaultSharedListRepository
import com.example.lifeos.data.repository.SafSharedListPackageRepository
import com.example.lifeos.domain.model.SharedListPackage
import com.example.lifeos.domain.model.SharedTaskAssignment
import com.example.lifeos.domain.usecase.CreateSharedListUseCase
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedTaskAssignmentPersistenceTest {
    @Test
    fun aHandoffSurvivesFileTransferAndBackupWithoutRestartingTheRotation() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File.createTempFile("shared-assignment", ".json", context.cacheDir)
        val uri = Uri.fromFile(file).toString()
        val ownerDb = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        val peerDb = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        try {
            val ownerLists = DefaultSharedListRepository(ownerDb.sharedListDao())
            val peerLists = DefaultSharedListRepository(peerDb.sharedListDao())
            val owner = SafSharedListPackageRepository(context, ownerDb, CreateSharedListUseCase(ownerLists))
            val peer = SafSharedListPackageRepository(context, peerDb, CreateSharedListUseCase(peerLists))
            assertTrue(owner.importPackage(SharedListPackage(
                UUID.randomUUID().toString(), "Ev", listOf(SharedListPackage.Row("Bahçe", false)),
            )))
            val listId = ownerLists.getAllSharedLists().single().id
            val task = ownerDb.taskDao().getTasksBySharedListId(listId).single()
            val monday = LocalDate.of(2026, 12, 28)
            val rotation = SharedTaskAssignment(listOf("Ada", "Deniz"), monday)
            owner.updateAssignment(listId, task.id, null, rotation)
            owner.write(uri, owner.prepare(listId))
            val initial = peer.read(uri)
            assertEquals(rotation, initial.rows.single().assignment)
            assertTrue(peer.importPackage(initial))

            val handoff = rotation.copy(handoff = SharedTaskAssignment.WeeklyHandoff(monday, "Deniz"))
            owner.updateAssignment(listId, task.id, rotation, handoff)
            owner.write(uri, owner.prepare(listId))
            val update = peer.read(uri)
            val preview = checkNotNull(peer.previewMerge(update))
            assertFalse(preview.changes.single().isConflict)
            peer.merge(preview, emptyMap())

            val peerId = peerLists.getAllSharedLists().single().id
            val received = peerDb.taskDao().getTasksBySharedListId(peerId).single().toDomain()
            assertNotNull(received.sharedRowReceivedAt)
            val restored = BackupTaskJson.tasksFrom(BackupTaskJson.tasksToJson(listOf(received))).single()
            assertEquals(received.sharedRowReceivedAt, restored.sharedRowReceivedAt)
            assertEquals(handoff, restored.sharedAssignment)
            val assignment = checkNotNull(restored.sharedAssignment)
            assertEquals("Deniz", assignment.assigneeOn(monday))
            assertEquals("Deniz", assignment.assigneeOn(monday.plusWeeks(1)))
            assertTrue(checkNotNull(peer.previewMerge(update)).changes.isEmpty())
            assertTrue(checkNotNull(peer.previewMerge(initial)).changes.isEmpty())

            val legacy = BackupTaskJson.tasksFrom(JSONArray(
                """[{"id":1,"title":"Ev","categoryId":1,"sharedListId":1}]""",
            )).single()
            assertNull(legacy.sharedAssignment)
            assertNull(legacy.sharedRowReceivedAt)
        } finally {
            ownerDb.close()
            peerDb.close()
            file.delete()
        }
        Unit
    }
}
