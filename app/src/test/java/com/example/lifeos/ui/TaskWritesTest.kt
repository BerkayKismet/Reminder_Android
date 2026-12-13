package com.example.lifeos.ui

import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.attachment.AttachmentBytes
import com.example.lifeos.domain.attachment.ContentAttachmentReader
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.AttachmentRepository
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.GoalRepository
import com.example.lifeos.domain.repository.HabitRepository
import com.example.lifeos.domain.repository.PlaceRepository
import com.example.lifeos.domain.repository.TaskTemplateRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.usecase.AddAttachmentUseCase
import com.example.lifeos.domain.usecase.AddTaskUseCase
import com.example.lifeos.domain.usecase.ApplyRoutineTemplateUseCase
import com.example.lifeos.domain.usecase.DeleteTaskUseCase
import com.example.lifeos.domain.usecase.EnsureRepeatingTasksUseCase
import com.example.lifeos.domain.usecase.PromoteNoteToTaskUseCase
import com.example.lifeos.domain.usecase.RescheduleTaskDateUseCase
import com.example.lifeos.domain.usecase.ToggleHabitCompletionUseCase
import com.example.lifeos.domain.usecase.ToggleSubTaskUseCase
import com.example.lifeos.domain.usecase.ToggleTaskCompletionUseCase
import com.example.lifeos.domain.usecase.UpdateTaskUseCase
import com.example.lifeos.notification.AlarmScheduleResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class TaskWritesTest {

    private val date = LocalDate.of(2026, 3, 10)

    @Test
    fun quickAdd_blankTitleReturnsEmptyOutcome() = runBlocking {
        val (tasks, writes, schedule) = harness()

        val outcome = writes.quickAdd(
            title = "   ",
            date = date,
            notificationTime = null,
            selectedDate = date,
        )

        assertEquals(TaskWriteOutcome(), outcome)
        assertTrue(tasks.tasks.isEmpty())
        assertTrue(schedule.cancelled.isEmpty())
    }

    @Test
    fun reschedule_movesDateIncrementsCountAndReschedulesAlarm() = runBlocking {
        val (tasks, writes, schedule) = harness()
        val task = tasks.insertTask(
            Task(
                title = "Kaydır",
                date = date.minusDays(1),
                categoryId = 1L,
                hasNotification = true,
            ),
        )

        val outcome = writes.reschedule(task.id, date.plusDays(1))

        assertTrue(outcome.message is TaskUserMessage.TaskRescheduled)
        assertEquals(date.plusDays(1), tasks.getTaskById(task.id)?.date)
        assertEquals(1, tasks.getTaskById(task.id)?.rescheduleCount)
        assertEquals(listOf(task.id), schedule.cancelled)
        assertTrue(schedule.scheduled.any { it.id == task.id })
    }

    @Test
    fun completeThenUndo_restoresOpenTask() = runBlocking {
        val (tasks, writes, schedule) = harness()
        check(schedule.cancelled.isEmpty())
        val task = tasks.insertTask(
            Task(
                title = "Yanlış tik",
                date = date,
                categoryId = 1L,
                hasNotification = true,
            ),
        )

        val completed = writes.updateCompletion(
            taskId = task.id,
            isCompleted = true,
            forceBlocked = false,
        )
        assertEquals(TaskUserMessage.TaskCompleted, completed.message)
        assertTrue(tasks.getTaskById(task.id)!!.isCompleted)

        val restored = writes.undo()
        assertEquals(TaskUserMessage.TaskRestored, restored.message)
        assertTrue(!tasks.getTaskById(task.id)!!.isCompleted)
    }

    @Test
    fun deleteThenUndo_restoresTaskAndReschedules() = runBlocking {
        val (tasks, writes, schedule) = harness()
        val task = tasks.insertTask(
            Task(
                title = "Call",
                date = date,
                categoryId = 1L,
                hasNotification = true,
                isCompleted = false,
            ),
        )

        val deleted = writes.delete(task)
        assertTrue(deleted.message is TaskUserMessage.TaskDeleted)
        assertTrue(deleted.reloadDates)
        assertNull(tasks.getTaskById(task.id))
        assertEquals(listOf(task.id), schedule.cancelled)

        val restored = writes.undo()
        assertEquals(TaskUserMessage.TaskRestored, restored.message)
        assertEquals(task.title, tasks.getTaskById(task.id)?.title)
        assertEquals(listOf(task.id), schedule.rescheduled.map { it.id })
    }

    @Test
    fun discardUndo_clearsPendingRestore() = runBlocking {
        val (tasks, writes, schedule) = harness()
        val task = tasks.insertTask(
            Task(title = "Temp", date = date, categoryId = 1L),
        )

        writes.delete(task)
        assertTrue(schedule.cancelled.contains(task.id))
        writes.discardUndo()

        val outcome = writes.undo()
        assertEquals(TaskWriteOutcome(), outcome)
        assertNull(tasks.getTaskById(task.id))
    }

    @Test
    fun toggleStarred_flipsFlagAndRefreshesWidget() = runBlocking {
        val (tasks, writes) = harness()
        val task = tasks.insertTask(
            Task(title = "Star me", date = date, categoryId = 1L, isStarred = false),
        )

        val outcome = writes.toggleStarred(task.id)

        assertTrue(outcome.refreshWidget)
        assertTrue(tasks.getTaskById(task.id)!!.isStarred)
    }

    @Test
    fun reorder_setsManualSortFlag() = runBlocking {
        val (tasks, writes) = harness()
        val first = tasks.insertTask(Task(title = "A", date = date, categoryId = 1L))
        val second = tasks.insertTask(Task(title = "B", date = date, categoryId = 1L))

        val outcome = writes.reorder(listOf(second.id, first.id))

        assertTrue(outcome.forceManualSort)
        assertTrue(outcome.refreshWidget)
        assertEquals(0, tasks.getTaskById(second.id)!!.manualOrder)
        assertEquals(1, tasks.getTaskById(first.id)!!.manualOrder)
    }

    @Test
    fun setSelectedArchived_cancelsAlarmsAndExitsSelection() = runBlocking {
        val (tasks, writes, schedule) = harness()
        val task = tasks.insertTask(
            Task(
                title = "Archive",
                date = date,
                categoryId = 1L,
                hasNotification = true,
            ),
        )

        val outcome = writes.setSelectedArchived(setOf(task.id), archived = true)

        assertEquals(TaskUserMessage.TasksArchived, outcome.message)
        assertTrue(outcome.exitSelection)
        assertTrue(tasks.getTaskById(task.id)!!.isArchived)
        assertEquals(listOf(task.id), schedule.cancelled)
    }

    @Test
    fun deleteSelected_supportsUndoAndExitSelection() = runBlocking {
        val (tasks, writes, schedule) = harness()
        val task = tasks.insertTask(
            Task(title = "Bulk", date = date, categoryId = 1L),
        )

        val outcome = writes.deleteSelected(setOf(task.id), knownTasks = listOf(task))

        assertTrue(outcome.exitSelection)
        assertTrue(outcome.message is TaskUserMessage.TaskDeleted)
        assertEquals(listOf(task.id), schedule.cancelled)

        writes.undo()
        assertEquals("Bulk", tasks.getTaskById(task.id)?.title)
    }

    @Test
    fun add_schedulesAndClosesEditor() = runBlocking {
        val env = harness()
        env.schedule.scheduleResult = AlarmScheduleResult.Scheduled

        val outcome = env.writes.add(
            form = AddTaskForm(
                title = "New",
                isRepeating = false,
                repeatInterval = 0,
                repeatType = RepeatType.NONE,
                notificationTime = LocalTime.of(9, 0),
                hasNotification = true,
                categoryId = 1L,
            ),
            date = date,
        )

        assertEquals(TaskUserMessage.TaskAdded, outcome.message)
        assertTrue(outcome.closeEditor)
        assertTrue(outcome.syncGeofences)
        assertTrue(env.schedule.scheduled.isNotEmpty())
    }

    private data class Harness(
        val tasks: FakeTaskRepository,
        val writes: TaskWrites,
        val schedule: FakeTaskScheduleCommands,
    )

    private fun harness(): Harness {
        val tasks = FakeTaskRepository()
        val habits = FakeHabitRepository(tasks)
        val schedule = FakeTaskScheduleCommands()
        val categories = FakeCategoryRepository(
            listOf(Category(id = 1L, name = "Genel", color = 1L)),
        )
        val preferences = FakeUserPreferencesRepository()
        val ensure = EnsureRepeatingTasksUseCase(tasks)
        val addTask = AddTaskUseCase(tasks, ensure)
        val emptyAttachments = EmptyAttachmentRepository()
        val writes = TaskWrites(
            taskRepository = tasks,
            categoryRepository = categories,
            personRepository = FakePersonRepository(),
            placeRepository = FakePlaceRepository(),
            addTaskUseCase = addTask,
            updateTaskUseCase = UpdateTaskUseCase(tasks, ensure),
            deleteTaskUseCase = DeleteTaskUseCase(tasks, FakeGoalRepository()),
            toggleTaskCompletionUseCase = ToggleTaskCompletionUseCase(tasks),
            toggleSubTaskUseCase = ToggleSubTaskUseCase(tasks),
            toggleHabitCompletionUseCase = ToggleHabitCompletionUseCase(tasks, habits),
            promoteNoteToTaskUseCase = PromoteNoteToTaskUseCase(tasks),
            applyRoutineTemplateUseCase = ApplyRoutineTemplateUseCase(
                addTaskUseCase = addTask,
                taskRepository = tasks,
                habitRepository = habits,
                categoryRepository = categories,
            ),
            rescheduleTaskDateUseCase = RescheduleTaskDateUseCase(tasks),
            addAttachmentUseCase = AddAttachmentUseCase(emptyAttachments),
            attachmentRepository = emptyAttachments,
            userPreferencesRepository = preferences,
            taskTemplateRepository = FakeTaskTemplateRepository(),
            contentAttachmentReader = object : ContentAttachmentReader {
                override suspend fun read(
                    uri: String,
                    mimeType: String?,
                    displayName: String?,
                ): AttachmentBytes? = null
            },
            schedule = schedule,
        )
        return Harness(tasks, writes, schedule)
    }

    private class FakeTaskScheduleCommands : TaskScheduleCommands {
        val cancelled = mutableListOf<Long>()
        val scheduled = mutableListOf<Task>()
        val rescheduled = mutableListOf<Task>()
        var scheduleResult: AlarmScheduleResult = AlarmScheduleResult.Scheduled

        override fun scheduleAll(tasks: Collection<Task>): List<AlarmScheduleResult> {
            scheduled += tasks
            return tasks.map { scheduleResult }
        }

        override fun schedule(task: Task): AlarmScheduleResult {
            scheduled += task
            return scheduleResult
        }

        override fun cancel(taskId: Long) {
            cancelled += taskId
        }

        override fun cancelAll(taskIds: Collection<Long>) {
            cancelled += taskIds
        }

        override fun cancelGeofence(taskId: Long) = Unit

        override fun cancelGeofences(taskIds: Collection<Long>) = Unit

        override fun syncAfterCompletion(task: Task?, isCompleted: Boolean) = Unit

        override fun reschedule(tasks: Collection<Task>) {
            rescheduled += tasks
        }

        override fun messageFor(
            results: List<AlarmScheduleResult>,
            success: TaskUserMessage,
        ): TaskUserMessage = taskScheduleUserMessage(results, success)
    }

    private class FakeHabitRepository(
        private val tasks: FakeTaskRepository,
    ) : HabitRepository {
        private val completions = mutableListOf<HabitCompletion>()

        override fun observeActiveHabits(): Flow<List<Task>> = emptyFlow()
        override suspend fun getActiveHabits(): List<Task> =
            tasks.tasks.filter { (it.kind == LifeItemKind.HABIT) && !it.isArchived }

        override fun observeCompletionsForDate(date: LocalDate): Flow<List<HabitCompletion>> =
            emptyFlow()

        override suspend fun getCompletionsForDate(date: LocalDate): List<HabitCompletion> =
            completions.filter { it.date == date }

        override suspend fun getCompletion(habitId: Long, date: LocalDate): HabitCompletion? =
            completions.find { (it.habitId == habitId) && (it.date == date) }

        override suspend fun upsertCompletion(completion: HabitCompletion) {
            completions.removeAll { (it.habitId == completion.habitId) && (it.date == completion.date) }
            completions += completion
        }

        override suspend fun deleteCompletion(habitId: Long, date: LocalDate) {
            completions.removeAll { (it.habitId == habitId) && (it.date == date) }
        }

        override suspend fun getAllCompletions(): List<HabitCompletion> = completions.toList()
        override fun observeAllCompletions(): Flow<List<HabitCompletion>> = emptyFlow()
        override suspend fun replaceAllCompletions(completions: List<HabitCompletion>) {
            this.completions.clear()
            this.completions += completions
        }
    }

    private class FakeCategoryRepository(
        private val categories: List<Category>,
    ) : CategoryRepository {
        override fun getAllCategories(): Flow<List<Category>> = flowOf(categories)
        override suspend fun getAllCategoriesSync(): List<Category> = categories
        override suspend fun insertCategory(category: Category): Long = category.id
        override suspend fun updateCategory(category: Category) = Unit
        override suspend fun deleteCategory(category: Category) = Unit
        override suspend fun replaceAllCategories(categories: List<Category>) = Unit
    }

    private class FakePlaceRepository : PlaceRepository {
        override fun observeActivePlaces(): Flow<List<Place>> = emptyFlow()
        override fun observeAllPlaces(): Flow<List<Place>> = emptyFlow()
        override suspend fun getAllPlaces(): List<Place> = emptyList()
        override suspend fun getPlaceById(id: Long): Place? = null
        override suspend fun getPlaceByKey(key: String): Place? = null
        override suspend fun insertPlace(place: Place): Long = 1L
        override suspend fun updatePlace(place: Place) = Unit
        override suspend fun archivePlace(id: Long, archived: Boolean) = Unit
        override suspend fun deletePlace(place: Place) = Unit
        override suspend fun replaceAllPlaces(places: List<Place>) = Unit
    }

    private class FakeUserPreferencesRepository : UserPreferencesRepository {
        override val preferencesFlow = MutableStateFlow(UserPreferences(defaultCategoryId = 1L))
        override suspend fun setThemeMode(mode: com.example.lifeos.domain.model.ThemeMode) = Unit
        override suspend fun setUseDynamicColor(enabled: Boolean) = Unit
        override suspend fun setDefaultNotificationTime(time: LocalTime) = Unit
        override suspend fun setDefaultRemindBeforeMinutes(minutes: Int) = Unit
        override suspend fun setDefaultCategoryId(categoryId: Long?) = Unit
        override suspend fun setSnoozeMinutes(minutes: Int) = Unit
        override suspend fun setAppLockEnabled(enabled: Boolean) = Unit
        override suspend fun setQuietHoursEnabled(enabled: Boolean) = Unit
        override suspend fun setQuietHoursStart(time: LocalTime) = Unit
        override suspend fun setQuietHoursEnd(time: LocalTime) = Unit
        override suspend fun setDailyDigestEnabled(enabled: Boolean) = Unit
        override suspend fun setDailyDigestTime(time: LocalTime) = Unit
        override suspend fun setLocationRemindersEnabled(enabled: Boolean) = Unit
        override suspend fun setAwayModeEnabled(enabled: Boolean) = Unit
        override suspend fun setSyncOptInEnabled(enabled: Boolean) = Unit
        override suspend fun setSyncCarrier(carrier: com.example.lifeos.domain.model.SyncCarrier) = Unit
        override suspend fun setSyncFolderUri(uri: String?) = Unit
        override suspend fun setWebDavUrl(url: String?) = Unit
        override suspend fun setWebDavUsername(username: String?) = Unit
        override suspend fun setLastG1SyncAtEpochMillis(epochMillis: Long?) = Unit
        override suspend fun setAutoSyncInterval(
            interval: com.example.lifeos.domain.model.AutoSyncInterval,
        ) = Unit
        override suspend fun setHomeLocation(latitude: Double, longitude: Double) = Unit
        override suspend fun clearHomeLocation() = Unit
        override suspend fun setWorkLocation(latitude: Double, longitude: Double) = Unit
        override suspend fun clearWorkLocation() = Unit
        override suspend fun setCalendarSyncEnabled(enabled: Boolean) = Unit
        override suspend fun setCalendarConflictPolicy(
            policy: com.example.lifeos.domain.model.CalendarConflictPolicy,
        ) = Unit
        override suspend fun setCalendarId(calendarId: Long?) = Unit
        override suspend fun setCalendarLastSyncAt(epochMillis: Long?) = Unit
        override suspend fun setHealthConnectEnabled(enabled: Boolean) = Unit
        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit
        override suspend fun setSimpleMode(enabled: Boolean) = Unit
        override suspend fun setTodayUrgentOnly(enabled: Boolean) = Unit
        override suspend fun setLastBackupAtEpochMillis(epochMillis: Long?) = Unit
        override suspend fun setBackupReminderMutedUntilEpochMillis(epochMillis: Long?) = Unit
        override suspend fun setEveningWindDownDismissedEpochDay(epochDay: Long?) = Unit
        override suspend fun setAdvancedLifeToolsEnabled(enabled: Boolean) = Unit
    }

    private class FakeTaskTemplateRepository : TaskTemplateRepository {
        override val templatesFlow = MutableStateFlow<List<TaskTemplate>>(emptyList())
        override suspend fun saveTemplate(template: TaskTemplate) = Unit
        override suspend fun deleteTemplate(templateId: String) = Unit
    }

    private class FakeGoalRepository : GoalRepository {
        override fun observeActiveGoals(): Flow<List<Goal>> = emptyFlow()
        override fun observeAllGoals(): Flow<List<Goal>> = emptyFlow()
        override suspend fun getAllGoals(): List<Goal> = emptyList()
        override suspend fun getGoalById(id: Long): Goal? = null
        override suspend fun getGoalsByCategoryId(categoryId: Long): List<Goal> = emptyList()
        override suspend fun insertGoal(goal: Goal): Long = 1L
        override suspend fun updateGoal(goal: Goal) = Unit
        override suspend fun archiveGoal(id: Long, archived: Boolean) = Unit
        override suspend fun deleteGoal(goal: Goal) = Unit
        override suspend fun replaceAllGoals(goals: List<Goal>) = Unit
        override suspend fun clearProjectLinks(projectId: Long) = Unit
        override suspend fun clearHabitLinks(habitId: Long) = Unit
    }

    private class EmptyAttachmentRepository : AttachmentRepository {
        override fun observeForTask(taskId: Long): Flow<List<Attachment>> = emptyFlow()
        override fun observeForPerson(personId: Long): Flow<List<Attachment>> = emptyFlow()
        override fun observeForAsset(assetId: Long): Flow<List<Attachment>> = emptyFlow()
        override fun observeForProject(projectId: Long): Flow<List<Attachment>> = emptyFlow()
        override suspend fun getAllAttachments(): List<Attachment> = emptyList()
        override suspend fun getAttachmentById(id: Long): Attachment? = null
        override suspend fun insertAttachment(attachment: Attachment): Long = 1L
        override suspend fun deleteAttachment(attachment: Attachment) = Unit
        override suspend fun replaceAllAttachments(attachments: List<Attachment>) = Unit
        override suspend fun clearTaskLinks(taskId: Long) = Unit
        override suspend fun clearPersonLinks(personId: Long) = Unit
        override suspend fun clearAssetLinks(assetId: Long) = Unit
        override suspend fun clearProjectLinks(projectId: Long) = Unit
        override suspend fun storeBytes(
            displayName: String,
            mimeType: String,
            bytes: ByteArray,
            taskId: Long?,
            personId: Long?,
            assetId: Long?,
            projectId: Long?,
        ): Attachment = error("unused")
        override suspend fun readBytes(relativePath: String): ByteArray? = null
        override suspend fun writeBytesAtRelativePath(relativePath: String, bytes: ByteArray) = Unit
        override suspend fun deleteFile(relativePath: String) = Unit
    }
}
