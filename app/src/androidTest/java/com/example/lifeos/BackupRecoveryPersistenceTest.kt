package com.example.lifeos

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.insertRecovered
import com.example.lifeos.data.backup.readRecoveryData
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.backup.BackupRecoveryPlanner
import com.example.lifeos.domain.backup.RecoveryAttachment
import com.example.lifeos.domain.backup.RecoveryConflictPolicy
import com.example.lifeos.domain.backup.RecoveryData
import com.example.lifeos.domain.backup.RecoveryRecordKey
import com.example.lifeos.domain.backup.RecoveryRecordKind
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupRecoveryPersistenceTest {
    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(),
        TaskDatabase::class.java,
    ).build()
    private val backup = RecoveryData(
        categories = listOf(Category(id = 1, name = "Ev", color = 1)),
        projects = listOf(Project(id = 5, title = "Taşınma", categoryId = 1, createdAt = 50)),
        // Önkoşul, kendisini bekleyen görevden sonra gelir.
        tasks = listOf(
            Task(id = 10, title = "Kamyon", categoryId = 1, projectId = 5, blockedByTaskId = 11, createdAt = 100),
            Task(id = 11, title = "Kutular", categoryId = 1, projectId = 5, createdAt = 110),
        ),
        attachments = listOf(
            RecoveryAttachment(
                Attachment(
                    displayName = "plan.pdf",
                    relativePath = "attachments/plan.pdf",
                    mimeType = "application/pdf",
                    projectId = 5,
                ),
                hasContent = true,
            ),
        ),
    )
    private val selection = setOf(RecoveryRecordKey(RecoveryRecordKind.PROJECT, 5))

    @After
    fun close() = db.close()

    @Test
    fun projectIsRecoveredThenCopiedWithoutChangingTheFirstOne() = runBlocking {
        recover("attachments/first.pdf")
        assertEquals(11L, db.taskDao().getTaskById(10)?.blockedByTaskId)
        val before = db.readRecoveryData()

        recover("attachments/second.pdf")

        val after = db.readRecoveryData()
        assertTrue(after.projects.containsAll(before.projects))
        assertTrue(after.tasks.containsAll(before.tasks))
        val copy = after.projects.single { it.id != 5L }
        assertEquals(2, after.tasks.count { it.projectId == copy.id })
        assertEquals(
            setOf<Long?>(5L, copy.id),
            db.attachmentDao().getAllAttachments().map { it.projectId }.toSet(),
        )
    }

    @Test
    fun failedInsertLeavesTheDeviceUnchanged() = runBlocking {
        db.categoryDao().insertCategory(Category(id = 1, name = "Ev", color = 1).toEntity())
        val plan = BackupRecoveryPlanner.plan(
            backup, db.readRecoveryData(), selection, RecoveryConflictPolicy.CREATE_COPY,
        )
        db.taskDao().insertTask(Task(id = 11, title = "Araya giren", categoryId = 1).toEntity())
        val before = db.readRecoveryData()

        val result = runCatching { db.withTransaction { db.insertRecovered(plan, emptyList()) } }

        assertTrue(result.isFailure)
        assertEquals(before, db.readRecoveryData())
    }

    private suspend fun recover(path: String) = db.withTransaction {
        val plan = BackupRecoveryPlanner.plan(
            backup, db.readRecoveryData(), selection, RecoveryConflictPolicy.CREATE_COPY,
        )
        db.insertRecovered(plan, plan.attachments.map { it.attachment.copy(relativePath = path) })
    }
}
