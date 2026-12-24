package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.calendar.DeviceCalendarEvent
import com.example.lifeos.domain.calendar.DeviceCalendarGateway
import com.example.lifeos.domain.calendar.DeviceCalendarInfo
import com.example.lifeos.domain.calendar.DeviceCalendarUids
import com.example.lifeos.domain.model.CalendarConflictPolicy
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.ThemeMode
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class SyncDeviceCalendarUseCaseTest {
    @Test
    fun disabled_doesNotTouchGateway() = runBlocking {
        val gateway = RecordingGateway()
        val useCase = SyncDeviceCalendarUseCase(
            gateway = gateway,
            taskRepository = FakeTaskRepository(),
            categoryRepository = FakeCategoryRepository(),
            userPreferencesRepository = FakePrefs(
                UserPreferences(calendarSyncEnabled = false),
            ),
        )
        val result = useCase(anchor = LocalDate.of(2026, 12, 10), zoneId = ZoneOffset.UTC)
        assertEquals(CalendarSyncResult.Disabled, result)
        assertTrue(gateway.calls.isEmpty())
    }

    @Test
    fun lastWrite_pushesLocalEvent() = runBlocking {
        val gateway = RecordingGateway(
            calendars = listOf(DeviceCalendarInfo(9L, "Primary", true)),
        )
        val task = Task(
            id = 7L,
            title = "Doktor",
            date = LocalDate.of(2026, 12, 12),
            categoryId = 1L,
            kind = LifeItemKind.EVENT,
            notificationTime = LocalTime.of(10, 0),
            scheduleZoneId = "America/New_York",
            estimatedMinutes = 30,
            createdAt = 1_000L,
        )
        val useCase = SyncDeviceCalendarUseCase(
            gateway = gateway,
            taskRepository = FakeTaskRepository(listOf(task)),
            categoryRepository = FakeCategoryRepository(),
            userPreferencesRepository = FakePrefs(
                UserPreferences(
                    calendarSyncEnabled = true,
                    calendarConflictPolicy = CalendarConflictPolicy.LAST_WRITE,
                    calendarId = 9L,
                    defaultCategoryId = 1L,
                ),
            ),
        )
        val result = useCase(anchor = LocalDate.of(2026, 12, 10), zoneId = ZoneOffset.UTC)
        val success = result as CalendarSyncResult.Success
        assertEquals(1, success.pushed)
        val pushed = gateway.upserted.single()
        assertEquals(DeviceCalendarUids.forTask(7L), pushed.uid)
        assertEquals("America/New_York", pushed.timeZoneId)
        assertEquals(Instant.parse("2026-12-12T15:00:00Z").toEpochMilli(), pushed.startEpochMillis)
    }

    @Test
    fun permissionRequired_whenGatewayDenies() = runBlocking {
        val gateway = RecordingGateway(permission = false)
        val useCase = SyncDeviceCalendarUseCase(
            gateway = gateway,
            taskRepository = FakeTaskRepository(),
            categoryRepository = FakeCategoryRepository(),
            userPreferencesRepository = FakePrefs(
                UserPreferences(calendarSyncEnabled = true),
            ),
        )
        assertEquals(
            CalendarSyncResult.PermissionRequired,
            useCase(anchor = LocalDate.of(2026, 12, 10), zoneId = ZoneOffset.UTC),
        )
    }

    @Test
    fun readsOnlySelectedSources_andWritesOnlyToSelectedWritableCalendar() = runBlocking {
        val remote = externalEvent()
        val gateway = RecordingGateway(
            calendars = listOf(
                DeviceCalendarInfo(1L, "Read-only", false),
                DeviceCalendarInfo(2L, "Selected", true),
                DeviceCalendarInfo(3L, "Target", true),
                DeviceCalendarInfo(4L, "Other", true),
            ),
            events = mapOf(1L to listOf(remote), 2L to listOf(remote)),
        )
        val tasks = FakeTaskRepository(listOf(localEvent()))
        val useCase = syncWith(gateway, tasks, readIds = setOf(1L, 2L, 99L), writeId = 3L)

        assertEquals(CalendarSyncResult.Success(1, 1, 0), sync(useCase))
        assertEquals(listOf(1L, 2L), gateway.queries)
        assertEquals(listOf(3L), gateway.lookups)
        assertEquals(listOf(3L), gateway.writes)
        assertEquals(listOf("Local", "Remote"), tasks.getAllTasks().map { it.title })
    }

    @Test
    fun unavailableTarget_doesNotFallBackToAnotherCalendar() = runBlocking {
        val gateway = RecordingGateway(
            calendars = listOf(
                DeviceCalendarInfo(1L, "Read-only", false),
                DeviceCalendarInfo(2L, "Other writable", true),
            ),
        )
        val tasks = FakeTaskRepository(listOf(localEvent()))

        assertEquals(CalendarSyncResult.NoCalendar, sync(syncWith(gateway, tasks, writeId = 99L)))
        assertEquals(CalendarSyncResult.Success(0, 0, 0), sync(syncWith(gateway, tasks, setOf(1L), 1L)))
        assertEquals(listOf(1L), gateway.queries)
        assertTrue(gateway.writes.isEmpty())
        assertTrue(gateway.lookups.isEmpty())
    }

    @Test
    fun missingWritePermission_stillImportsFromSelectedSources() = runBlocking {
        val gateway = RecordingGateway(
            calendars = listOf(DeviceCalendarInfo(1L, "Target", true)),
            events = mapOf(1L to listOf(externalEvent())),
            writePermission = false,
        )
        val tasks = FakeTaskRepository(listOf(localEvent()))

        assertEquals(CalendarSyncResult.Success(0, 1, 0), sync(syncWith(gateway, tasks, setOf(1L), 1L)))
        assertTrue(gateway.writes.isEmpty())
        assertTrue(gateway.lookups.isEmpty())
    }

    @Test
    fun permissionRevokedDuringQuery_keepsLocalTasksAndAllowsRetry() = runBlocking {
        val gateway = RecordingGateway(
            calendars = listOf(DeviceCalendarInfo(1L, "Read-only", false)),
            events = mapOf(1L to listOf(externalEvent())),
            revokeOnQuery = true,
        )
        val task = localEvent()
        val tasks = FakeTaskRepository(listOf(task))
        val useCase = syncWith(gateway, tasks, readIds = setOf(1L))

        assertEquals(CalendarSyncResult.PermissionRequired, sync(useCase))
        assertEquals(listOf(task), tasks.getAllTasks())
        gateway.revokeOnQuery = false
        assertEquals(CalendarSyncResult.Success(0, 1, 0), sync(useCase))
        assertTrue(gateway.writes.isEmpty())
    }

    private fun syncWith(
        gateway: RecordingGateway,
        tasks: FakeTaskRepository,
        readIds: Set<Long> = emptySet(),
        writeId: Long? = null,
    ) = SyncDeviceCalendarUseCase(
        gateway,
        tasks,
        FakeCategoryRepository(),
        FakePrefs(UserPreferences(calendarSyncEnabled = true, calendarReadIds = readIds, calendarId = writeId)),
    )

    private suspend fun sync(useCase: SyncDeviceCalendarUseCase) =
        useCase(anchor = LocalDate.of(2026, 12, 10), zoneId = ZoneOffset.UTC)

    private fun localEvent() = Task(
        id = 7L, title = "Local", date = LocalDate.of(2026, 12, 12), categoryId = 1L, kind = LifeItemKind.EVENT,
    )

    private fun externalEvent() = DeviceCalendarEvent(
        eventId = 30L,
        title = "Remote",
        startEpochMillis = Instant.parse("2026-12-12T15:00:00Z").toEpochMilli(),
        endEpochMillis = Instant.parse("2026-12-12T16:00:00Z").toEpochMilli(),
    )

    private class RecordingGateway(
        private val permission: Boolean = true,
        private val calendars: List<DeviceCalendarInfo> = emptyList(),
        private val events: Map<Long, List<DeviceCalendarEvent>> = emptyMap(),
        private val writePermission: Boolean = true,
        var revokeOnQuery: Boolean = false,
    ) : DeviceCalendarGateway {
        val calls = mutableListOf<String>()
        val upserted = mutableListOf<DeviceCalendarEvent>()

        val queries = mutableListOf<Long>()
        val lookups = mutableListOf<Long>()
        val writes = mutableListOf<Long>()

        override fun canRead(): Boolean {
            calls += "canRead"
            return permission
        }

        override fun canWrite(): Boolean = writePermission

        override suspend fun listCalendars(): List<DeviceCalendarInfo> {
            calls += "listCalendars"
            return calendars
        }

        override suspend fun findByUid(calendarId: Long, uid: String): DeviceCalendarEvent? {
            lookups += calendarId
            return null
        }

        override suspend fun upsertEvent(calendarId: Long, event: DeviceCalendarEvent): Long {
            calls += "upsert"
            writes += calendarId
            upserted += event
            return event.eventId ?: 100L
        }

        override suspend fun queryEvents(
            calendarId: Long,
            fromEpochMillis: Long,
            toEpochMillis: Long,
        ): List<DeviceCalendarEvent> {
            calls += "query"
            queries += calendarId
            if (revokeOnQuery) throw SecurityException()
            return events[calendarId].orEmpty()
        }
    }

    private class FakePrefs(
        initial: UserPreferences,
    ) : UserPreferencesRepository {
        private val state = MutableStateFlow(initial)
        override val preferencesFlow: Flow<UserPreferences> = state

        override suspend fun setWorkWindows(
            day: com.example.lifeos.domain.WorkDay,
            windows: List<com.example.lifeos.domain.WorkWindow>?,
        ) = Unit
        override suspend fun setThemeMode(mode: ThemeMode) = Unit
        override suspend fun setUseDynamicColor(enabled: Boolean) = Unit
        override suspend fun setDefaultNotificationTime(time: LocalTime) = Unit
        override suspend fun setDefaultRemindBeforeMinutes(minutes: Int) = Unit
        override suspend fun setDefaultCategoryId(categoryId: Long?) = Unit
        override suspend fun setSnoozeMinutes(minutes: Int) = Unit
        override suspend fun setAppLockEnabled(enabled: Boolean) = Unit
        override suspend fun setQuietHoursEnabled(enabled: Boolean) = Unit
        override suspend fun setQuietHoursStart(time: LocalTime, weekend: Boolean) = Unit
        override suspend fun setQuietHoursEnd(time: LocalTime, weekend: Boolean) = Unit
        override suspend fun setDailyDigestEnabled(enabled: Boolean) = Unit
        override suspend fun setDailyDigestTime(time: LocalTime) = Unit
        override suspend fun setDailyDigestCategorySelected(categoryId: Long, selected: Boolean) = Unit
        override suspend fun setLocationRemindersEnabled(enabled: Boolean) = Unit
        override suspend fun setAwayModeEnabled(enabled: Boolean) = Unit
        override suspend fun setAwayReturnDate(date: java.time.LocalDate?) = Unit
        override suspend fun setSyncOptInEnabled(enabled: Boolean) = Unit
        override suspend fun setSyncCarrier(
            carrier: com.example.lifeos.domain.model.SyncCarrier,
        ) = Unit
        override suspend fun setSyncFolderUri(uri: String?) = Unit
        override suspend fun setVersionedBackupFolderUri(uri: String?) = Unit
        override suspend fun setWebDavUrl(url: String?) = Unit
        override suspend fun setWebDavUsername(username: String?) = Unit
        override suspend fun setLastG1SyncAtEpochMillis(epochMillis: Long?) = Unit
        override suspend fun setLastSyncErrorAtEpochMillis(epochMillis: Long?) = Unit
        override suspend fun setAutoSyncInterval(
            interval: com.example.lifeos.domain.model.AutoSyncInterval,
        ) = Unit
        override suspend fun setHomeLocation(latitude: Double, longitude: Double) = Unit
        override suspend fun clearHomeLocation() = Unit
        override suspend fun setWorkLocation(latitude: Double, longitude: Double) = Unit
        override suspend fun clearWorkLocation() = Unit
        override suspend fun setCalendarSyncEnabled(enabled: Boolean) {
            state.value = state.value.copy(calendarSyncEnabled = enabled)
        }

        override suspend fun setCalendarConflictPolicy(policy: CalendarConflictPolicy) {
            state.value = state.value.copy(calendarConflictPolicy = policy)
        }

        override suspend fun setCalendarSources(readIds: Set<Long>, writeId: Long?) {
            state.value = state.value.copy(calendarId = writeId, calendarReadIds = readIds)
        }

        override suspend fun setCalendarLastSyncAt(epochMillis: Long?) {
            state.value = state.value.copy(calendarLastSyncAt = epochMillis)
        }

        override suspend fun setHealthConnectEnabled(enabled: Boolean) {
            state.value = state.value.copy(healthConnectEnabled = enabled)
        }
        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit
        override suspend fun setMoreFavorites(tools: List<com.example.lifeos.domain.model.MoreTool>) = Unit
        override suspend fun setTodaySectionOrder(sections: List<com.example.lifeos.domain.model.TodaySection>) = Unit
        override suspend fun setLastBackupAtEpochMillis(epochMillis: Long?) = Unit
        override suspend fun setBackupReminderMutedUntilEpochMillis(epochMillis: Long?) = Unit
        override suspend fun setEveningWindDownDismissedEpochDay(epochDay: Long?) = Unit
    }

    private class FakeCategoryRepository : CategoryRepository {
        override fun getAllCategories() = flowOf(listOf(Category(id = 1L, name = "Genel", color = 1L)))
        override suspend fun getAllCategoriesSync() =
            listOf(Category(id = 1L, name = "Genel", color = 1L))
        override suspend fun insertCategory(category: Category) = 1L
        override suspend fun updateCategory(category: Category) = Unit
        override suspend fun deleteCategory(category: Category) = Unit
        override suspend fun replaceAllCategories(categories: List<Category>) = Unit
    }

    private class FakeTaskRepository(
        tasks: List<Task> = emptyList(),
    ) : TaskRepository by UnusedTaskRepository {
        private val store = tasks.toMutableList()
        override suspend fun getAllTasks(): List<Task> = store.toList()
        override suspend fun getTaskById(id: Long): Task? = store.find { it.id == id }
        override suspend fun insertTask(task: Task): Task {
            val withId = if (task.id == 0L) task.copy(id = store.size + 1L) else task
            store += withId
            return withId
        }

        override suspend fun updateTask(task: Task) {
            val idx = store.indexOfFirst { it.id == task.id }
            if (idx >= 0) store[idx] = task
        }
    }

    /** Minimal stub; only methods used by the use case are overridden above. */
    private object UnusedTaskRepository : TaskRepository {
        override suspend fun <T> withTaskTransaction(block: suspend () -> T): T = block()
        private fun unused(): Nothing = error("unused")
        override fun getTasksByDate(date: LocalDate) = unused()
        override suspend fun getTasksByDateSync(date: LocalDate) = unused()
        override fun getUpcomingTasks(from: LocalDate, to: LocalDate) = unused()
        override fun getOverdueTasks(before: LocalDate) = unused()
        override suspend fun getTaskById(id: Long) = unused()
        override suspend fun getTasksBySeriesId(seriesId: Long) = unused()
        override suspend fun getSchedulableTasks(from: LocalDate) = unused()
        override suspend fun getAllTasks() = unused()
        override fun observeActiveTasks() = unused()
        override fun observeTrashedTasks() = unused()
        override suspend fun getTrashedTasks() = unused()
        override fun observeInboxNotes() = unused()
        override suspend fun getInboxNotes() = unused()
        override fun observeUndatedInbox() = unused()
        override suspend fun getUndatedInbox() = unused()
        override fun observeContextReminders() = unused()
        override suspend fun getSchedulableContextReminders() = unused()
        override suspend fun insertTask(task: Task) = unused()
        override suspend fun restoreTask(task: Task) = unused()
        override suspend fun restoreFromTrash(taskId: Long) = unused()
        override suspend fun updateTask(task: Task) = unused()
        override suspend fun deleteTask(task: Task) = unused()
        override suspend fun deleteTaskCompletely(task: Task) = unused()
        override suspend fun purgeTask(task: Task) = unused()
        override suspend fun purgeExpiredTrash(nowEpochMillis: Long) = unused()
        override suspend fun updateTaskCompletion(id: Long, isCompleted: Boolean) = unused()
        override suspend fun updateTaskArchived(id: Long, isArchived: Boolean) = unused()
        override suspend fun reorderTasks(orderedIds: List<Long>) = unused()
        override suspend fun nextManualOrder(date: LocalDate?) = unused()
        override suspend fun replaceAllTasks(tasks: List<Task>) = unused()
        override suspend fun getTaskDatesInRange(startDate: LocalDate, endDate: LocalDate) = unused()
        override suspend fun getEventDatesInRange(startDate: LocalDate, endDate: LocalDate) = unused()
        override suspend fun getRepeatingSeriesAnchors() = unused()
        override suspend fun hasOccurrence(seriesId: Long, date: LocalDate) = unused()
        override suspend fun assignSeriesId(taskId: Long, seriesId: Long) = unused()
        override suspend fun countTasksOn(date: LocalDate) = unused()
        override suspend fun countCompletedOn(date: LocalDate) = unused()
        override suspend fun countTasksBetween(from: LocalDate, to: LocalDate) = unused()
        override suspend fun countCompletedBetween(from: LocalDate, to: LocalDate) = unused()
        override suspend fun getCompletedDates(until: LocalDate) = unused()
        override suspend fun getTasksByPersonId(personId: Long) = unused()
        override suspend fun getTasksByAssetId(assetId: Long) = unused()
        override suspend fun getTasksBySharedListId(sharedListId: Long) = unused()
        override suspend fun getTasksByProjectId(projectId: Long) = unused()
        override suspend fun clearPersonLinks(personId: Long) = unused()
        override suspend fun reassignPersonLinks(fromPersonId: Long, toPersonId: Long) = unused()
        override suspend fun clearAssetLinks(assetId: Long) = unused()
        override suspend fun clearSharedListLinks(sharedListId: Long) = unused()
        override suspend fun clearProjectLinks(projectId: Long) = unused()
    }
}
