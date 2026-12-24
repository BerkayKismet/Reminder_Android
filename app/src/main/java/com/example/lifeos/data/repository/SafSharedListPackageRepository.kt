package com.example.lifeos.data.repository

import android.content.Context
import androidx.core.net.toUri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.lifeos.data.backup.FamilyCalendarJson
import com.example.lifeos.domain.model.BusyMinutes
import com.example.lifeos.domain.model.FamilyCalendar
import com.example.lifeos.domain.model.FamilyCalendarDay
import com.example.lifeos.domain.model.FamilyCalendarResponse
import com.example.lifeos.domain.repository.FamilyCalendarRepository
import java.time.Instant
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import androidx.room.withTransaction
import com.example.lifeos.data.backup.SharedListPackageJson
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.local.entity.CategoryEntity
import com.example.lifeos.data.local.entity.SharedListEntity
import com.example.lifeos.data.mapper.SharedListAccessJson
import com.example.lifeos.data.mapper.SharedCompletionJson
import com.example.lifeos.data.mapper.SharedListRevisionJson
import com.example.lifeos.data.mapper.SharedTaskAssignmentJson
import com.example.lifeos.data.mapper.ShoppingItemJson
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.SharedListInviteCode
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.SharedListMembership
import com.example.lifeos.domain.model.SharedListChoice
import com.example.lifeos.domain.model.SharedListExport
import com.example.lifeos.domain.model.SharedListLocalSnapshot
import com.example.lifeos.domain.model.SharedListMerge
import com.example.lifeos.domain.model.SharedListMergeResult
import com.example.lifeos.domain.model.SharedListPackage
import com.example.lifeos.domain.model.SharedListTrackedRow
import com.example.lifeos.domain.model.SharedTaskAssignment
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.newSharedListId
import com.example.lifeos.domain.repository.SharedListAccessEndedException
import com.example.lifeos.domain.repository.SharedListPackageRepository
import com.example.lifeos.domain.repository.SharedListPreviewChangedException
import com.example.lifeos.domain.usecase.CreateSharedListUseCase
import com.example.lifeos.domain.usecase.RenewSharedListInviteUseCase
import com.example.lifeos.domain.usecase.completionSuccessor
import com.example.lifeos.domain.model.SharedCompletion
import java.time.LocalDate
import java.time.ZoneId
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class SafSharedListPackageRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: TaskDatabase,
    private val createSharedList: CreateSharedListUseCase,
) : SharedListPackageRepository, FamilyCalendarRepository {
    private val lists get() = database.sharedListDao()
    private val tasks get() = database.taskDao()

    private val sending = Mutex()
    private val calendar = PreferenceDataStoreFactory.create {
        context.noBackupFilesDir.resolve("family_calendar.preferences_pb")
    }

    override suspend fun responses(listId: Long, day: FamilyCalendarDay): List<FamilyCalendarResponse> =
        sending.withLock {
            val sharingId = calendarSharingId(listId)
            decodeCalendar(calendar.data.first()[calendarKey(sharingId, day)])
        }

    override suspend fun receive(listId: Long, day: FamilyCalendarDay, uri: String): Boolean =
        withContext(Dispatchers.IO) {
            val stream = checkNotNull(context.contentResolver.openInputStream(uri.toUri()))
            val bytes = stream.use { it.readNBytes(FamilyCalendarJson.MAX_BYTES + 1) }
            require(bytes.size <= FamilyCalendarJson.MAX_BYTES)
            val incoming = FamilyCalendarJson.decode(JSONObject(bytes.decodeToString()))
            sending.withLock {
                require(incoming.sharingId == calendarSharingId(listId) && incoming.day == day)
                storeCalendarResponse(incoming)
            }
        }

    override suspend fun send(
        listId: Long,
        sharingId: String,
        day: FamilyCalendarDay,
        member: String,
        busy: List<BusyMinutes>,
        uri: String,
    ) = withContext(Dispatchers.IO) {
        sending.withLock {
            check(sharingId == calendarSharingId(listId))
            val response = FamilyCalendarResponse(
                sharingId, day, member, Instant.ofEpochMilli(System.currentTimeMillis()), busy,
            )
            val bytes = FamilyCalendarJson.encode(response).toString().encodeToByteArray()
            val stream = checkNotNull(context.contentResolver.openOutputStream(uri.toUri(), "wt"))
            stream.use { it.write(bytes) }
            storeCalendarResponse(response)
        }
        Unit
    }

    private suspend fun calendarSharingId(listId: Long): String {
        val list = checkNotNull(lists.getSharedListById(listId)).toDomain()
        if (list.isArchived || list.sharingPaused) throw SharedListAccessEndedException()
        return checkNotNull(list.sharingId).also { checkPackageAccess(it) }
    }

    private suspend fun storeCalendarResponse(response: FamilyCalendarResponse): Boolean {
        val key = calendarKey(response.sharingId, response.day)
        var changed = false
        calendar.edit { prefs ->
            val previous = decodeCalendar(prefs[key])
            val latest = FamilyCalendar.latest(previous, response)
            if (latest != previous) {
                require(latest.size <= 100)
                prefs[key] = JSONArray(latest.map(FamilyCalendarJson::encode)).toString()
                changed = true
            }
        }
        return changed
    }

    private fun calendarKey(sharingId: String, day: FamilyCalendarDay) =
        stringPreferencesKey("$sharingId/${day.date}/${day.zone.id}")

    private fun decodeCalendar(value: String?): List<FamilyCalendarResponse> {
        val array = JSONArray(value ?: "[]")
        return List(array.length()) { FamilyCalendarJson.decode(array.getJSONObject(it)) }
    }

    override suspend fun updateAssignment(
        listId: Long,
        taskId: Long,
        expected: SharedTaskAssignment?,
        assignment: SharedTaskAssignment?,
    ) = database.withTransaction {
        val list = checkNotNull(lists.getSharedListById(listId)).toDomain()
        val task = checkNotNull(tasks.getTaskById(taskId)).toDomain()
        check(taskId in SharedListPackage.shareableRows(list, listOf(task)) && !list.isArchived && !task.isCompleted)
        if (task.sharedAssignment != expected) throw SharedListPreviewChangedException()
        tasks.updateSharedAssignment(taskId, assignment?.let { SharedTaskAssignmentJson.encode(it).toString() })
    }

    override suspend fun pauseSharing(listId: Long) = sending.withLock {
        database.withTransaction {
            val list = activeOwner(listId)
            if (list.sharingPaused) return@withTransaction
            val revoked = list.revokedPackageIds + list.sharingId?.let(::setOf).orEmpty()
            lists.pauseSharing(listId, revoked.takeIf { it.isNotEmpty() }?.let { JSONArray(it).toString() })
        }
    }

    override suspend fun resumeSharing(listId: Long) = sending.withLock {
        database.withTransaction {
            val list = activeOwner(listId)
            if (!list.sharingPaused) return@withTransaction
            val code = SharedListInviteCode.generate()
            check(code != list.inviteCode)
            val validity = Duration.ofDays(RenewSharedListInviteUseCase.DEFAULT_VALIDITY_DAYS)
            lists.resumeSharing(listId, code, System.currentTimeMillis() + validity.toMillis())
        }
    }

    private suspend fun activeOwner(listId: Long) =
        checkNotNull(lists.getSharedListById(listId))
            .also { check(it.membership == SharedListMembership.OWNER && !it.isArchived) }
            .toDomain()

    private suspend fun checkPackageAccess(packageId: String) {
        if (lists.revokedPackageIds().any { packageId in SharedListAccessJson.decode(JSONArray(it)) }) {
            throw SharedListAccessEndedException()
        }
    }

    override suspend fun prepare(listId: Long): SharedListExport = database.withTransaction {
        val local = loadLocal(checkNotNull(lists.getSharedListById(listId)))
        val captured = local.capture()
        val snapshot = packageFor(local.packageId ?: newSharedListId(), local.displayName, captured)
        SharedListExport(local, captured, snapshot)
    }

    override suspend fun write(uri: String, export: SharedListExport) = withContext(Dispatchers.IO) {
        sending.withLock {
            val bytes = SharedListPackageJson.encode(export.snapshot)
            database.withTransaction {
                val current = readCurrent(export.local.listId)
                // A failed SAF write can retry with the same committed revisions.
                val committed = export.local.copy(packageId = export.snapshot.packageId, tracked = export.captured)
                if (current != export.local && current != committed) throw SharedListPreviewChangedException()
                saveTracking(export.local.listId, export.snapshot.packageId, export.captured)
            }
            val stream = checkNotNull(context.contentResolver.openOutputStream(uri.toUri(), "wt"))
            stream.use { it.write(bytes) }
        }
    }

    override suspend fun read(uri: String): SharedListPackage = withContext(Dispatchers.IO) {
        val stream = checkNotNull(context.contentResolver.openInputStream(uri.toUri()))
        val bytes = stream.use { it.readNBytes(SharedListPackageJson.MAX_BYTES + 1) }
        SharedListPackageJson.decode(bytes)
    }

    override suspend fun previewMerge(snapshot: SharedListPackage): SharedListMerge? = database.withTransaction {
        checkPackageAccess(snapshot.packageId)
        val versions = snapshot.revisions ?: return@withTransaction null
        val list = lists.getBySharingId(snapshot.packageId) ?: return@withTransaction null
        SharedListMerge.preview(loadLocal(list), versions)
    }

    override suspend fun importPackage(snapshot: SharedListPackage): Boolean = database.withTransaction {
        checkPackageAccess(snapshot.packageId)
        val versions = snapshot.revisions
        if (versions == null && lists.hasImportedPackage(snapshot.packageId)) return@withTransaction false
        if (versions != null && lists.getBySharingId(snapshot.packageId) != null) {
            throw SharedListPreviewChangedException()
        }

        val list = checkNotNull(createSharedList(snapshot.displayName))
        val receivedAt = System.currentTimeMillis()
        if (versions == null) {
            lists.updateSharedList(list.copy(sourcePackageId = snapshot.packageId).toEntity())
            snapshot.rows.forEachIndexed { index, row ->
                insertRow(list.id, list.displayName, row, index, receivedAt)
            }
        } else {
            lists.updateSharedList(list.copy(membership = SharedListMembership.MEMBER).toEntity())
            var index = 0
            val tracked = versions.map { revision ->
                val taskId = revision.row?.let { insertRow(list.id, list.displayName, it, index++, receivedAt) }
                SharedListTrackedRow(taskId, revision)
            }
            saveTracking(list.id, snapshot.packageId, tracked)
        }
        true
    }

    override suspend fun merge(
        preview: SharedListMerge,
        choices: Map<String, SharedListChoice>,
    ): SharedListMergeResult = database.withTransaction {
        val local = preview.local
        checkPackageAccess(checkNotNull(local.packageId))
        if (readCurrent(local.listId) != local) throw SharedListPreviewChangedException()
        if (preview.changes.isEmpty()) return@withTransaction SharedListMergeResult(emptyList(), emptyList())

        val tracked = preview.captured.associateByTo(linkedMapOf()) { it.revision.rowId }
        val active = tasks.getTasksBySharedListId(local.listId)
            .filter { it.id in local.active }.associateBy { it.id }
        var nextOrder = (active.values.maxOfOrNull { it.manualOrder } ?: -1) + 1
        val deleted = mutableListOf<Long>()
        val updated = mutableListOf<Task>()

        val receivedAt = System.currentTimeMillis()
        preview.changes.forEach { change ->
            val rowId = change.incoming.rowId
            val entry = tracked[rowId]
            val revision = change.resolve(choices[rowId])
            val task = active[entry?.taskId]
            val row = revision.row
            val taskId = when {
                row == change.local?.row -> entry?.taskId
                row == null -> {
                    if (task != null) {
                        tasks.updateDeletedAt(task.id, System.currentTimeMillis())
                        deleted.add(task.id)
                    }
                    entry?.taskId
                }
                task != null -> {
                    val edited = task.copy(
                        title = row.title,
                        isCompleted = row.isCompleted,
                        shoppingItemJson = row.shoppingItem?.let { ShoppingItemJson.encode(it).toString() },
                        sharedAssignmentJson = row.assignment?.let { SharedTaskAssignmentJson.encode(it).toString() },
                        sharedRowReceivedAt = receivedAt,
                        sharedCompletionJson = row.completion?.let { SharedCompletionJson.encode(it).toString() },
                    )
                    // Başka cihazdan gelen tamamlanma da sıradaki bakım işini açar.
                    val current = task.toDomain()
                    val next = if (!current.isCompleted && row.isCompleted &&
                        current.repeatOptions.completionSuccessorId == null
                    ) {
                        completionSuccessor(current, completionDate(row.completion, receivedAt))
                    } else {
                        null
                    }
                    var saved = edited.toDomain()
                    if (next != null) {
                        val successor = next.copy(manualOrder = nextOrder++)
                        val successorId = tasks.insertTask(successor.toEntity())
                        saved = saved.copy(
                            repeatOptions = saved.repeatOptions.copy(completionSuccessorId = successorId),
                        )
                        updated.add(successor.copy(id = successorId))
                    }
                    tasks.updateTask(saved.toEntity())
                    updated.add(saved)
                    task.id
                }
                else -> insertRow(local.listId, local.displayName, row, nextOrder++, receivedAt)
            }
            tracked[rowId] = SharedListTrackedRow(taskId, revision)
        }

        val packageId = checkNotNull(local.packageId)
        val revisions = tracked.values.toList()
        SharedListPackageJson.encode(packageFor(packageId, local.displayName, revisions))
        saveTracking(local.listId, packageId, revisions)
        SharedListMergeResult(deleted, updated)
    }

    private fun completionDate(completion: SharedCompletion?, receivedAt: Long): LocalDate =
        Instant.ofEpochMilli(completion?.at ?: receivedAt).atZone(ZoneId.systemDefault()).toLocalDate()

    private suspend fun readCurrent(listId: Long): SharedListLocalSnapshot {
        val list = lists.getSharedListById(listId)?.takeUnless { it.isArchived }
            ?: throw SharedListPreviewChangedException()
        return loadLocal(list)
    }

    private suspend fun loadLocal(entity: SharedListEntity): SharedListLocalSnapshot {
        val list = entity.toDomain()
        require(!list.isArchived)
        if (list.sharingPaused) throw SharedListAccessEndedException()
        val active = tasks.getTasksBySharedListId(list.id).map { it.toDomain() }
        return SharedListLocalSnapshot(
            list.id, list.displayName, list.sharingId, list.trackedRows,
            SharedListPackage.shareableRows(list, active),
            inviteCode = list.inviteCode,
        )
    }

    private fun packageFor(
        packageId: String,
        displayName: String,
        tracked: List<SharedListTrackedRow>,
    ): SharedListPackage {
        val revisions = tracked.map { it.revision }
        return SharedListPackage(packageId, displayName, revisions.mapNotNull { it.row }, revisions)
    }

    private suspend fun saveTracking(listId: Long, packageId: String, tracked: List<SharedListTrackedRow>) {
        lists.updateSharing(listId, packageId, SharedListRevisionJson.encodeTracked(tracked).toString())
    }

    private suspend fun insertRow(
        listId: Long,
        listName: String,
        row: SharedListPackage.Row,
        order: Int,
        receivedAt: Long,
    ): Long {
        val categories = database.categoryDao()
        val categoryId = categories.getAllCategoriesSync().firstOrNull()?.id
            ?: categories.insertCategory(CategoryEntity(name = listName, color = 0xFF607D8B))
        return tasks.insertTask(
            Task(
                title = row.title,
                isCompleted = row.isCompleted,
                hasNotification = false,
                categoryId = categoryId,
                sharedListId = listId,
                sharedAssignment = row.assignment,
                shoppingItem = row.shoppingItem,
                sharedCompletion = row.completion,
                sharedRowReceivedAt = receivedAt,
                manualOrder = order,
                gtdStatus = GtdStatus.NEXT,
            ).toEntity(),
        )
    }
}
