package com.example.lifeos.domain.sync

import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.FakeSharedListRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.FakeUserPreferencesRepository
import com.example.lifeos.domain.backup.BackupEnvelope
import com.example.lifeos.domain.backup.IcsImportPreview
import com.example.lifeos.domain.backup.IcsImportResult
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.BackupRepository
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.usecase.BuildSyncConflictPreviewUseCase
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EncryptedSnapshotSyncTest {
    @Test
    fun existingUnknownSnapshotDoesNotReplaceLocalChangesOrGetOverwritten() = runBlocking {
        val original = SyncSnapshot("existing remote copy", 17, 1L)
        val fixture = Fixture(remote = original)

        assertEquals(SyncResult.Skipped, fixture.sync.uploadAutomatically(fixture.secret))

        assertEquals(Fixture.LOCAL, fixture.backup.local)
        assertEquals(original, fixture.transport.remote)
        assertEquals(0, fixture.transport.uploads)
        assertNull(fixture.checkpoints.value)
    }

    @Test
    fun emptyDestinationAndLastUploadedSnapshotAcceptLocalUpdates() = runBlocking {
        val fixture = Fixture()

        assertEquals(SyncResult.Success, fixture.sync.uploadAutomatically(fixture.secret))
        fixture.backup.local = """{"tasks":[{"title":"new local task"}]}"""
        assertEquals(SyncResult.Success, fixture.sync.uploadAutomatically(fixture.secret))

        assertEquals(2, fixture.transport.uploads)
        val uploaded = checkNotNull(fixture.transport.remote)
        assertEquals(fixture.backup.local, BackupEnvelope.decryptDocument(uploaded.payloadUtf8, fixture.secret))

        fixture.transport.remote = uploaded.copy(payloadUtf8 = "updated on another device")
        assertEquals(SyncResult.Skipped, fixture.sync.uploadAutomatically(fixture.secret))
        assertEquals(2, fixture.transport.uploads)
    }

    @Test
    fun pullChangesLocalDataOnlyAfterConfirmationAndRecordsAcceptedSnapshot() = runBlocking {
        val fixture = Fixture()
        val remote = """{"tasks":[{"id":1,"title":"Sesli not"}],"attachments":[{"taskId":1,"mimeType":"audio/mp4","contentBase64":"AQID"}]}"""
        fixture.transport.remote = SyncSnapshot(
            BackupEnvelope.encryptDocument(remote, fixture.secret),
            17,
            1L,
        )

        val prepared = fixture.sync.preparePull(fixture.secret) as PreparedSyncPull.Ready
        assertEquals(1, prepared.preview.remoteTaskCount)
        assertEquals(Fixture.LOCAL, fixture.backup.local)
        assertNull(fixture.checkpoints.value)

        assertEquals(1, fixture.sync.confirmPull(prepared))
        assertEquals(remote, fixture.backup.local)
        assertEquals(SyncResult.Success, fixture.sync.uploadAutomatically(fixture.secret))
    }

    @Test
    fun leavingPullPreviewKeepsBothCopiesAndBlocksAutomaticOverwrite() = runBlocking {
        val fixture = Fixture()
        val remotePlain = """{"tasks":[{"id":9,"title":"uzak başlık"}]}"""
        val remoteSnapshot = SyncSnapshot(
            BackupEnvelope.encryptDocument(remotePlain, fixture.secret),
            18,
            2L,
        )
        fixture.transport.remote = remoteSnapshot

        val prepared = fixture.sync.preparePull(fixture.secret) as PreparedSyncPull.Ready
        assertTrue(prepared.preview.hasRecordDiffs)
        // İncelemeden çık = confirmPull çağırma
        assertEquals(Fixture.LOCAL, fixture.backup.local)
        assertEquals(remoteSnapshot, fixture.transport.remote)
        assertNull(fixture.checkpoints.value)

        assertEquals(SyncResult.Skipped, fixture.sync.uploadAutomatically(fixture.secret))
        assertEquals(Fixture.LOCAL, fixture.backup.local)
        assertEquals(remoteSnapshot, fixture.transport.remote)
        assertEquals(0, fixture.transport.uploads)
    }

    @Test
    fun failedPullDoesNotUploadOrAdvanceCheckpoint() = runBlocking {
        val fixture = Fixture()
        fixture.transport.pullFailure = SyncPullResult.Failed("unavailable")

        assertEquals(SyncResult.Failed("unavailable"), fixture.sync.uploadAutomatically(fixture.secret))

        assertEquals(0, fixture.transport.uploads)
        assertNull(fixture.checkpoints.value)
    }

    private class Fixture(remote: SyncSnapshot? = null) {
        val secret = "test passphrase".toCharArray()
        val backup = MemoryBackup(LOCAL)
        val transport = MemoryTransport(remote)
        val checkpoints = MemoryCheckpoints()
        val sync = EncryptedSnapshotSync(
            transport,
            backup,
            FakeUserPreferencesRepository(UserPreferences(syncOptInEnabled = true, syncFolderUri = "folder")),
            checkpoints,
            BuildSyncConflictPreviewUseCase(
                FakeTaskRepository(),
                FakePersonRepository(),
                FakeSharedListRepository(),
                EmptyCategories,
            ),
        )

        companion object {
            const val LOCAL = """{"tasks":[{"title":"local task"}]}"""
        }
    }

    private class MemoryBackup(var local: String) : BackupRepository {
        override suspend fun createSnapshotJson(): String = local
        override suspend fun restoreSnapshotJson(json: String): Int {
            local = json
            return 1
        }

        override suspend fun exportToUri(uriString: String) = error("unused")
        override suspend fun exportEncryptedToUri(uriString: String, passphrase: CharArray) = error("unused")
        override suspend fun exportIcsToUri(uriString: String) = error("unused")
        override suspend fun prepareIcsImport(uriString: String): IcsImportPreview = error("unused")
        override suspend fun confirmIcsImport(preview: IcsImportPreview, defaultCategoryId: Long): IcsImportResult =
            error("unused")
        override suspend fun prepareRestore(uriString: String, passphrase: CharArray?) = error("unused")
        override suspend fun listVersionedBackups(folderUriString: String) = error("unused")
        override suspend fun exportVerifiedVersionedEncrypted(
            folderUriString: String,
            passphrase: CharArray,
            nowEpochMillis: Long,
        ) = error("unused")
        override fun takeVersionedBackupFolderPermission(folderUriString: String) = error("unused")
    }

    private class MemoryTransport(var remote: SyncSnapshot?) : SyncTransport {
        override val id = SyncTransportId.USER_OWNED_STORAGE
        var uploads = 0
        var pullFailure: SyncPullResult.Failed? = null

        override suspend fun isReady() = true
        override suspend fun pull(): SyncPullResult =
            pullFailure ?: remote?.let { SyncPullResult.Available(it) } ?: SyncPullResult.Empty

        override suspend fun push(snapshot: SyncSnapshot): SyncResult {
            uploads++
            remote = snapshot
            return SyncResult.Success
        }
    }

    private class MemoryCheckpoints : SyncCheckpointStore {
        var value: String? = null
        override suspend fun readSyncCheckpoint(): String? = value

        override suspend fun recordSyncCheckpoint(fingerprint: String, epochMillis: Long) {
            value = fingerprint
        }
    }

    private object EmptyCategories : CategoryRepository {
        override fun getAllCategories() = flowOf(emptyList<Category>())
        override suspend fun getAllCategoriesSync(): List<Category> = emptyList()
        override suspend fun insertCategory(category: Category): Long = error("unused")
        override suspend fun updateCategory(category: Category) = error("unused")
        override suspend fun deleteCategory(category: Category) = error("unused")
        override suspend fun replaceAllCategories(categories: List<Category>) = error("unused")
    }
}
