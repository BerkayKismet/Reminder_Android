package com.example.lifeos.ui

import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.FakeUserPreferencesRepository
import com.example.lifeos.domain.MultilineAddMode
import com.example.lifeos.domain.ShareCaptureInput
import com.example.lifeos.domain.ShareStreamRef
import com.example.lifeos.domain.model.HabitPause
import com.example.lifeos.domain.usecase.HabitAmountEdit
import com.example.lifeos.domain.attachment.AttachmentBytes
import com.example.lifeos.domain.attachment.ContentAttachmentReader
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.ProjectTaskColumn
import com.example.lifeos.domain.model.RepeatOptions
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.AttachmentRepository
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.GoalRepository
import com.example.lifeos.domain.repository.HabitRepository
import com.example.lifeos.domain.repository.PlaceRepository
import com.example.lifeos.domain.repository.TaskTemplateRepository
import com.example.lifeos.domain.usecase.AddAttachmentUseCase
import com.example.lifeos.domain.usecase.AddTaskUseCase
import com.example.lifeos.domain.usecase.ApplyRoutineTemplateUseCase
import com.example.lifeos.domain.usecase.DeleteTaskUseCase
import com.example.lifeos.domain.usecase.CopyTaskUseCase
import com.example.lifeos.domain.usecase.EnsureRepeatingTasksUseCase
import com.example.lifeos.domain.usecase.SeriesEditScope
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import kotlin.coroutines.cancellation.CancellationException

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
    fun multilineAdd_separateTasksCreatesOnePerLine() = runBlocking {
        val (tasks, writes, _) = harness()

        val outcome = writes.multilineAdd(
            lines = listOf("süt", "", "ekmek", "  yumurta  "),
            mode = MultilineAddMode.SEPARATE_TASKS,
            date = date,
            notificationTime = null,
            selectedDate = date,
        )

        val message = outcome.message as TaskUserMessage.MultilineAddCreated
        assertEquals(3, message.createdCount)
        assertTrue(!message.asChecklist)
        assertEquals(
            listOf("süt", "ekmek", "yumurta"),
            tasks.tasks.map { it.title },
        )
        assertTrue(tasks.tasks.all { it.date == null })
        assertTrue(tasks.tasks.all { it.subtasks.isEmpty() })
    }

    @Test
    fun multilineAdd_checklistUsesFirstLineAsTitle() = runBlocking {
        val (tasks, writes, _) = harness()

        val outcome = writes.multilineAdd(
            lines = listOf("Alışveriş", "süt", "ekmek"),
            mode = MultilineAddMode.CHECKLIST,
            date = date,
            notificationTime = null,
            selectedDate = date,
        )

        val message = outcome.message as TaskUserMessage.MultilineAddCreated
        assertEquals(1, message.createdCount)
        assertTrue(message.asChecklist)
        assertEquals(1, tasks.tasks.size)
        val task = tasks.tasks.single()
        assertEquals("Alışveriş", task.title)
        assertEquals(listOf("süt", "ekmek"), task.subtasks.map { it.title })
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
    fun movePlanBlockAndUndo_restoreDateTimeAndAlarm() = runBlocking {
        val (tasks, writes, schedule) = harness()
        val originalTime = LocalTime.of(14, 0)
        val newTime = LocalTime.of(16, 30)
        val task = tasks.insertTask(
            Task(
                title = "Block",
                date = date,
                planTime = originalTime,
                notificationTime = originalTime,
                hasNotification = true,
                categoryId = 1L,
                deadlineDate = date.plusDays(5),
            ),
        )
        val other = tasks.insertTask(task.copy(id = 0))
        val message = writes.movePlanBlock(task.id, date.plusDays(2), newTime, expectedTask = task)
            .message as TaskUserMessage.PlanBlockMoved

        val moved = tasks.getTaskById(task.id)
        assertEquals(date.plusDays(2), moved?.date)
        assertEquals(newTime, moved?.planTime)
        assertEquals(task.deadlineDate, moved?.deadlineDate)
        assertEquals(other, tasks.getTaskById(other.id))
        assertEquals(newTime, schedule.scheduled.single().notificationTime)
        assertEquals(date.plusDays(2), schedule.scheduled.single().date)

        assertEquals(TaskUserMessage.PlanBlockMoveReverted, writes.undoPlanBlockMove(message.move).message)
        assertEquals(task, tasks.getTaskById(task.id))
        assertEquals(listOf(task.id, task.id), schedule.cancelled)
        assertEquals(originalTime, schedule.scheduled.last().notificationTime)
        assertEquals(date, schedule.scheduled.last().date)
    }

    @Test
    fun movePlanBlock_rejectsStalePreviewAndCanRetryWithUpdatedTask() = runBlocking {
        val (tasks, writes, schedule) = harness()
        val task = tasks.insertTask(
            Task(title = "Sunum", date = date, planTime = LocalTime.NOON, categoryId = 1L),
        )
        val updated = task.copy(notificationTime = LocalTime.of(8, 0))
        tasks.updateTask(updated)
        val target = date.plusDays(1)
        val time = LocalTime.of(14, 0)

        val stale = writes.movePlanBlock(task.id, target, time, expectedTask = task)

        assertEquals(TaskUserMessage.TaskUpdateFailed, stale.message)
        assertEquals(updated, tasks.getTaskById(task.id))
        assertTrue(schedule.cancelled.isEmpty())

        val retried = writes.movePlanBlock(task.id, target, time, expectedTask = updated)

        assertTrue(retried.message is TaskUserMessage.PlanBlockMoved)
        assertEquals(target, tasks.getTaskById(task.id)?.date)
        assertEquals(updated.notificationTime, schedule.scheduled.single().notificationTime)
    }

    @Test
    fun movePlanBlock_keepsCustomAlarmAndRejectsStaleUndo() = runBlocking {
        val (tasks, writes, schedule) = harness()
        val alarm = LocalTime.of(9, 0)
        val task = tasks.insertTask(
            Task(
                title = "Block",
                date = date,
                planTime = LocalTime.NOON,
                notificationTime = alarm,
                hasNotification = true,
                categoryId = 1L,
            ),
        )

        val first = writes.movePlanBlock(task.id, date, LocalTime.of(13, 0))
            .message as TaskUserMessage.PlanBlockMoved
        val second = writes.movePlanBlock(task.id, date, LocalTime.of(15, 0))
            .message as TaskUserMessage.PlanBlockMoved

        assertEquals(alarm, schedule.scheduled.last().notificationTime)
        assertEquals(TaskUserMessage.TaskUpdateFailed, writes.undoPlanBlockMove(first.move).message)
        assertEquals(second.move.after, tasks.getTaskById(task.id))
        assertEquals(2, schedule.scheduled.size)
    }

    @Test
    fun copyToDate_keepsSourceAndSelectsTargetDate() = runBlocking {
        val (tasks, writes, schedule) = harness()
        val source = tasks.insertTask(
            Task(
                title = "Kopyala",
                date = date,
                isCompleted = true,
                categoryId = 1L,
                hasNotification = true,
                rescheduleCount = 2,
                seriesId = 5L,
                subtasks = listOf(
                    SubTask(
                        id = "s1",
                        title = "Adım",
                        isCompleted = true,
                    ),
                ),
            ),
        )
        val target = date.plusDays(7)

        val outcome = writes.copyToDate(source.id, target)

        assertEquals(TaskUserMessage.TaskCopied, outcome.message)
        assertEquals(target, outcome.selectDate)
        assertNotNull(outcome.createdTaskId)
        val copied = tasks.getTaskById(outcome.createdTaskId!!)
        assertNotNull(copied)
        assertEquals(target, copied!!.date)
        assertFalse(copied.isCompleted)
        assertNull(copied.seriesId)
        assertEquals(0, copied.rescheduleCount)
        assertEquals(listOf("Adım"), copied.subtasks.map { it.title })
        assertTrue(copied.subtasks.none { it.isCompleted })
        assertTrue(tasks.getTaskById(source.id)!!.isCompleted)
        assertTrue(schedule.scheduled.any { it.id == copied.id })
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
    fun completionRepeatSchedulesSuccessorAndUndoCancelsIt() = runBlocking {
        val (tasks, writes, schedule) = harness()
        val task = tasks.insertTask(
            Task(
                title = "Maintenance",
                date = date,
                categoryId = 1,
                isRepeating = true,
                repeatType = RepeatType.AFTER_COMPLETION,
                repeatInterval = 30,
            ),
        )

        val completed = writes.updateCompletion(task.id, isCompleted = true, forceBlocked = false)
        assertEquals(TaskUserMessage.TaskCompleted, completed.message)
        assertTrue(completed.reloadDates)
        val successor = schedule.scheduled.single()
        assertEquals(successor.id, tasks.getTaskById(task.id)?.repeatOptions?.completionSuccessorId)

        val restored = writes.undo()
        assertEquals(TaskUserMessage.TaskRestored, restored.message)
        assertTrue(restored.reloadDates)
        assertTrue(successor.id in schedule.cancelled)
        assertNull(tasks.getTaskById(successor.id))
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
        assertTrue(tasks.getTaskById(task.id)!!.isInTrash)
        assertEquals(listOf(task.id), schedule.cancelled)

        val restored = writes.undo()
        assertEquals(TaskUserMessage.TaskRestored, restored.message)
        val afterUndo = tasks.getTaskById(task.id)!!
        assertEquals(task.title, afterUndo.title)
        assertTrue(!afterUndo.isInTrash)
        assertEquals(listOf(task.id), schedule.rescheduled.map { it.id })
    }

    @Test
    fun discardUndo_leavesTaskInTrash() = runBlocking {
        val (tasks, writes, schedule) = harness()
        val task = tasks.insertTask(
            Task(title = "Temp", date = date, categoryId = 1L),
        )

        writes.delete(task)
        assertTrue(schedule.cancelled.contains(task.id))
        writes.discardUndo()

        val outcome = writes.undo()
        assertEquals(TaskWriteOutcome(), outcome)
        assertTrue(tasks.getTaskById(task.id)!!.isInTrash)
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
    fun rescheduleMany_movesDateAndExitsSelection() = runBlocking {
        val (tasks, _, schedule, _, _, bulkWrites) = harness()
        val first = tasks.insertTask(
            Task(title = "A", date = date, categoryId = 1L, hasNotification = true),
        )
        val second = tasks.insertTask(
            Task(title = "B", date = date, categoryId = 1L, hasNotification = true),
        )
        val target = date.plusDays(3)

        val outcome = bulkWrites.rescheduleMany(setOf(first.id, second.id), target)

        assertTrue(outcome.message is TaskUserMessage.BulkEditMoved)
        assertTrue(outcome.exitSelection)
        assertEquals(null, outcome.retainSelectionIds)
        assertEquals(target, tasks.getTaskById(first.id)?.date)
        assertEquals(target, tasks.getTaskById(second.id)?.date)
        assertTrue(schedule.rescheduled.isNotEmpty() || schedule.scheduled.isNotEmpty())
    }

    @Test
    fun rescheduleMany_partialFailure_retainsFailedIds() = runBlocking {
        val (tasks, _, _, _, _, bulkWrites) = harness()
        val ok = tasks.insertTask(
            Task(title = "Ok", date = date, categoryId = 1L),
        )
        val habit = tasks.insertTask(
            Task(
                title = "Habit",
                date = date,
                categoryId = 1L,
                kind = LifeItemKind.HABIT,
            ),
        )
        val target = date.plusDays(1)

        val outcome = bulkWrites.rescheduleMany(setOf(ok.id, habit.id), target)

        assertTrue(outcome.message is TaskUserMessage.BulkEditPartial)
        assertEquals(setOf(habit.id), outcome.retainSelectionIds)
        assertTrue(!outcome.exitSelection)
        assertEquals(target, tasks.getTaskById(ok.id)?.date)
        assertEquals(date, tasks.getTaskById(habit.id)?.date)
    }

    @Test
    fun moveSelectedToCategory_updatesAndExits() = runBlocking {
        val (tasks, _, _, _, _, bulkWrites) = harness()
        val task = tasks.insertTask(
            Task(title = "Alan", date = date, categoryId = 1L),
        )

        val outcome = bulkWrites.moveSelectedToCategory(setOf(task.id), categoryId = 2L)

        assertTrue(outcome.message is TaskUserMessage.BulkEditMoved)
        assertTrue(outcome.exitSelection)
        assertEquals(2L, tasks.getTaskById(task.id)?.categoryId)
    }

    @Test
    fun moveSelectedToProject_setsAndClears() = runBlocking {
        val (tasks, _, _, _, _, bulkWrites) = harness()
        val task = tasks.insertTask(
            Task(title = "Proje", date = date, categoryId = 1L, projectId = null),
        )

        val linked = bulkWrites.moveSelectedToProject(setOf(task.id), projectId = 7L)
        assertTrue(linked.message is TaskUserMessage.BulkEditMoved)
        assertEquals(7L, tasks.getTaskById(task.id)?.projectId)

        val cleared = bulkWrites.moveSelectedToProject(setOf(task.id), projectId = null)
        assertTrue(cleared.message is TaskUserMessage.BulkEditMoved)
        assertEquals(null, tasks.getTaskById(task.id)?.projectId)
    }

    @Test
    fun moveSelectedToCategory_writeFailure_retainsFailed() = runBlocking {
        val failIds = mutableSetOf<Long>()
        val failingRepo = object : FakeTaskRepository() {
            override suspend fun updateTask(task: Task) {
                if (task.id in failIds) error("db")
                super.updateTask(task)
            }
        }
        val a = failingRepo.insertTask(Task(title = "Ok", date = date, categoryId = 1L))
        val b = failingRepo.insertTask(Task(title = "Fail", date = date, categoryId = 1L))
        failIds += b.id
        val bulkWrites = harness(failingRepo).bulkWrites

        val partial = bulkWrites.moveSelectedToCategory(
            ids = setOf(a.id, b.id),
            categoryId = 2L,
        )

        assertTrue(partial.message is TaskUserMessage.BulkEditPartial)
        assertEquals(setOf(b.id), partial.retainSelectionIds)
        assertEquals(2L, failingRepo.getTaskById(a.id)?.categoryId)
        assertEquals(1L, failingRepo.getTaskById(b.id)?.categoryId)
    }

    @Test
    fun setSelectedArchived_cancelsAlarmsAndExitsSelection() = runBlocking {
        val (tasks, _, schedule, _, _, bulkWrites) = harness()
        val task = tasks.insertTask(
            Task(
                title = "Archive",
                date = date,
                categoryId = 1L,
                hasNotification = true,
            ),
        )

        val outcome = bulkWrites.setSelectedArchived(setOf(task.id), archived = true)

        assertEquals(TaskUserMessage.TasksArchived, outcome.message)
        assertTrue(outcome.exitSelection)
        assertTrue(tasks.getTaskById(task.id)!!.isArchived)
        assertEquals(listOf(task.id), schedule.cancelled)
    }

    @Test
    fun deleteSelected_supportsUndoAndExitSelection() = runBlocking {
        val (tasks, writes, schedule, _, _, bulkWrites) = harness()
        val task = tasks.insertTask(
            Task(title = "Bulk", date = date, categoryId = 1L),
        )

        val outcome = bulkWrites.deleteSelected(setOf(task.id), knownTasks = listOf(task))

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

    @Test
    fun add_afterPartialFailure_retryUpdatesSameTask() = runBlocking {
        val env = harness()
        val form = AddTaskForm(
            title = "Tek kayıt",
            isRepeating = false,
            repeatInterval = 0,
            repeatType = RepeatType.NONE,
            notificationTime = LocalTime.of(9, 0),
            hasNotification = true,
            categoryId = 1L,
        )
        env.schedule.throwOnSchedule = true

        val failed = env.writes.add(form = form, date = date)
        assertEquals(TaskUserMessage.TaskAddFailed, failed.message)
        assertTrue(!failed.closeEditor)
        assertEquals(1, env.tasks.tasks.size)

        env.schedule.throwOnSchedule = false
        val retried = env.writes.add(form = form, date = date)

        assertEquals(TaskUserMessage.TaskAdded, retried.message)
        assertTrue(retried.closeEditor)
        assertEquals(1, env.tasks.tasks.size)
        assertEquals("Tek kayıt", env.tasks.tasks.single().title)
    }

    @Test
    fun update_whenWriteFails_restoresCancelledAlarm() = runBlocking {
        val failingTasks = object : FakeTaskRepository() {
            override suspend fun updateTask(task: Task) {
                error("disk full")
            }
        }
        val existing = failingTasks.insertTask(
            Task(
                title = "Eski",
                date = date,
                categoryId = 1L,
                hasNotification = true,
                notificationTime = LocalTime.of(8, 0),
            ),
        )
        val ensure = EnsureRepeatingTasksUseCase(failingTasks)
        val schedule = FakeTaskScheduleCommands()
        val categories = FakeCategoryRepository(
            listOf(Category(id = 1L, name = "Genel", color = 1L)),
        )
        val habits = FakeHabitRepository(failingTasks)
        val emptyAttachments = EmptyAttachmentRepository()
        val writes = TaskWrites(
            taskRepository = failingTasks,
            categoryRepository = categories,
            personRepository = FakePersonRepository(),
            placeRepository = FakePlaceRepository(),
            addTaskUseCase = AddTaskUseCase(failingTasks, ensure),
            updateTaskUseCase = UpdateTaskUseCase(failingTasks, ensure),
            deleteTaskUseCase = DeleteTaskUseCase(failingTasks, FakeGoalRepository()),
            toggleTaskCompletionUseCase = ToggleTaskCompletionUseCase(failingTasks),
            toggleSubTaskUseCase = ToggleSubTaskUseCase(failingTasks),
            promoteNoteToTaskUseCase = PromoteNoteToTaskUseCase(failingTasks),
            applyRoutineTemplateUseCase = ApplyRoutineTemplateUseCase(
                addTaskUseCase = AddTaskUseCase(failingTasks, ensure),
                taskRepository = failingTasks,
                habitRepository = habits,
                categoryRepository = categories,
            ),
            copyTaskUseCase = CopyTaskUseCase(failingTasks),
            rescheduleTaskDateUseCase = RescheduleTaskDateUseCase(failingTasks),
            addAttachmentUseCase = AddAttachmentUseCase(emptyAttachments),
            userPreferencesRepository = FakeUserPreferencesRepository(
                UserPreferences(defaultCategoryId = 1L),
            ),
            taskTemplateRepository = FakeTaskTemplateRepository(),
            schedule = schedule,
            undoStore = TaskUndoStore(),
        )

        val outcome = writes.update(
            form = AddTaskForm(
                title = "Yeni",
                isRepeating = false,
                repeatInterval = 0,
                repeatType = RepeatType.NONE,
                notificationTime = LocalTime.of(10, 0),
                hasNotification = true,
                categoryId = 1L,
                date = date,
            ),
            existing = existing,
        )

        assertEquals(TaskUserMessage.TaskUpdateFailed, outcome.message)
        assertTrue(!outcome.closeEditor)
        assertEquals(listOf(existing.id), schedule.cancelled)
        assertTrue(schedule.scheduled.any { it.id == existing.id })
    }

    @Test
    fun scopedWriteCancelsOnlyChangedAlarmsAndSchedulesEachDateOnce() = runBlocking {
        val (tasks, writes, schedule) = harness()
        val date = LocalDate.of(2027, 1, 1)
        val anchor = tasks.insertTask(Task(
            title = "Series", date = date, categoryId = 1,
            isRepeating = true, repeatType = RepeatType.DAILY, repeatInterval = 1,
            repeatOptions = RepeatOptions(totalOccurrences = 3),
        ))
        tasks.assignSeriesId(anchor.id, anchor.id)
        val ensure = EnsureRepeatingTasksUseCase(tasks)
        val selected = ensure(date.plusDays(1)).single()
        val following = ensure(date.plusDays(2)).single()

        val outcome = writes.update(
            AddTaskForm(
                title = "Updated", date = selected.date, categoryId = 1,
                isRepeating = true, repeatInterval = 1, repeatType = RepeatType.DAILY,
                repeatOptions = selected.repeatOptions,
                notificationTime = LocalTime.of(10, 0), hasNotification = true,
                seriesScope = SeriesEditScope.THIS_AND_FOLLOWING,
            ),
            selected,
        )

        assertTrue(outcome.closeEditor)
        assertEquals(setOf(selected.id, following.id), schedule.cancelled.toSet())
        assertEquals(listOf(selected.date, following.date), schedule.scheduled.map { it.date })
        assertTrue(schedule.scheduled.all { it.notificationTime == LocalTime.of(10, 0) })
    }

    @Test
    fun updateRejectsIndirectPrerequisiteCycleAndAllowsCorrectedSave() = runBlocking {
        val (tasks, writes, _) = harness()
        val task = tasks.insertTask(Task(title = "Teklif", date = date, categoryId = 1))
        val middle = tasks.insertTask(Task(title = "Onay", categoryId = 1, blockedByTaskId = task.id))
        val cyclic = tasks.insertTask(Task(title = "Gönderim", categoryId = 1, blockedByTaskId = middle.id))
        val valid = tasks.insertTask(Task(title = "Dosya", categoryId = 1))
        val secondValid = tasks.insertTask(Task(title = "Taslak", categoryId = 1))
        val form = AddTaskForm(
            title = task.title,
            date = task.date,
            categoryId = task.categoryId,
            blockedByTaskId = valid.id,
            additionalPrerequisiteIds = listOf(cyclic.id, secondValid.id),
            isRepeating = false,
            repeatInterval = 0,
            repeatType = RepeatType.NONE,
            notificationTime = task.notificationTime,
            hasNotification = false,
        )

        val rejected = writes.update(form, task)

        assertFalse(rejected.closeEditor)
        assertEquals(TaskUserMessage.PrerequisiteCycle(task.title, cyclic.title), rejected.message)
        assertEquals(task, tasks.getTaskById(task.id))

        val corrected = writes.update(form.copy(additionalPrerequisiteIds = listOf(secondValid.id)), task)

        assertTrue(corrected.closeEditor)
        val saved = checkNotNull(tasks.getTaskById(task.id))
        assertEquals(valid.id, saved.blockedByTaskId)
        assertEquals(listOf(secondValid.id), saved.additionalPrerequisiteIds)
    }

    @Test
    fun projectMoveUpdatesTheSameRecordAndLeavesItsAlarmAlone() = runBlocking {
        val (tasks, writes, schedule) = harness()
        val incoming = tasks.insertTask(Task(title = "Teklif", date = date, categoryId = 1, projectId = 7))
        assertEquals(ProjectTaskColumn.INBOX, ProjectTaskColumn.of(incoming))

        writes.moveProjectTask(7, incoming.id, ProjectTaskColumn.WAITING, resolveResponse = false)

        val saved = tasks.getAllTasks().single()
        assertEquals(incoming.copy(gtdStatus = GtdStatus.WAITING), saved)
        assertEquals(ProjectTaskColumn.WAITING, ProjectTaskColumn.of(saved))
        assertTrue(schedule.cancelled.isEmpty())
    }

    @Test
    fun projectResponseCancelsFollowUpAndPreservesThePersonAndDate() = runBlocking {
        val (tasks, writes, schedule) = harness()
        val time = LocalTime.of(15, 30)
        val added = writes.add(
            form = AddTaskForm(
                title = "Teklif",
                isRepeating = false,
                repeatInterval = 0,
                repeatType = RepeatType.NONE,
                notificationTime = time,
                hasNotification = true,
                categoryId = 1,
                projectId = 7,
                personId = 3,
                gtdStatus = GtdStatus.WAITING,
            ),
            date = date,
        )
        val waiting = tasks.getAllTasks().single()
        assertTrue(added.closeEditor)
        assertEquals(date, waiting.date)
        assertEquals(time, waiting.notificationTime)
        assertEquals(3L, waiting.personId)
        assertEquals(7L, waiting.projectId)
        assertTrue(ProjectTaskColumn.hasFollowUp(waiting))
        assertEquals(listOf(waiting), schedule.scheduled)

        writes.moveProjectTask(7, waiting.id, ProjectTaskColumn.NEXT, resolveResponse = true)

        val saved = tasks.getAllTasks().single()
        assertEquals(waiting.copy(gtdStatus = GtdStatus.NEXT, hasNotification = false), saved)
        assertEquals(ProjectTaskColumn.NEXT, ProjectTaskColumn.of(saved))
        assertEquals(listOf(waiting.id), schedule.cancelled)
        assertEquals(listOf(waiting), schedule.scheduled)
    }

    @Test
    fun projectCompletionHonorsBlockersAndCanMoveAReopenedTask() = runBlocking {
        val (tasks, writes, _) = harness()
        val blocker = tasks.insertTask(Task(title = "Onay", categoryId = 1))
        val task = tasks.insertTask(
            Task(title = "Teklif", categoryId = 1, projectId = 7, blockedByTaskId = blocker.id),
        )

        val blocked = writes.moveProjectTask(7, task.id, ProjectTaskColumn.DONE, resolveResponse = false)
        assertEquals(task to listOf(blocker), blocked.blockedCompletion)
        assertEquals(task, tasks.getTaskById(task.id))

        writes.updateCompletion(blocker.id, isCompleted = true, forceBlocked = false)
        writes.moveProjectTask(7, task.id, ProjectTaskColumn.DONE, resolveResponse = false)
        assertEquals(ProjectTaskColumn.DONE, ProjectTaskColumn.of(requireNotNull(tasks.getTaskById(task.id))))

        writes.moveProjectTask(7, task.id, ProjectTaskColumn.NEXT, resolveResponse = false)
        assertEquals(task.copy(gtdStatus = GtdStatus.NEXT), tasks.getTaskById(task.id))
    }

    @Test
    fun projectMoveCanBeRetriedAfterAWriteFailureWithoutCancellingTheAlarmEarly() = runBlocking {
        var failUpdate = true
        val repository = object : FakeTaskRepository() {
            override suspend fun updateTask(task: Task) {
                if (failUpdate) error("write failed")
                super.updateTask(task)
            }
        }
        val (tasks, writes, schedule) = harness(repository)
        val waiting = tasks.insertTask(
            Task(
                title = "Teklif",
                date = date,
                categoryId = 1,
                projectId = 7,
                personId = 3,
                gtdStatus = GtdStatus.WAITING,
            ),
        )

        val failed = writes.moveProjectTask(7, waiting.id, ProjectTaskColumn.NEXT, resolveResponse = true)
        assertEquals(TaskUserMessage.TaskUpdateFailed, failed.message)
        assertEquals(waiting, tasks.getTaskById(waiting.id))
        assertTrue(schedule.cancelled.isEmpty())

        failUpdate = false
        writes.moveProjectTask(7, waiting.id, ProjectTaskColumn.NEXT, resolveResponse = true)
        assertEquals(waiting.copy(gtdStatus = GtdStatus.NEXT, hasNotification = false), tasks.getTaskById(waiting.id))
        assertEquals(listOf(waiting.id), schedule.cancelled)
    }

    @Test
    fun deleteSelected_multipleThenUndo_restoresEveryRecord() = runBlocking {
        val (tasks, writes, schedule, _, _, bulkWrites) = harness()
        val first = tasks.insertTask(Task(title = "A", date = date, categoryId = 1L, hasNotification = true))
        val second = tasks.insertTask(Task(title = "B", date = date, categoryId = 1L, hasNotification = true))

        val outcome = bulkWrites.deleteSelected(setOf(first.id, second.id), knownTasks = listOf(first))

        assertEquals(TaskUserMessage.TaskDeleted(2), outcome.message)
        assertTrue(tasks.getTaskById(first.id)!!.isInTrash)
        assertTrue(tasks.getTaskById(second.id)!!.isInTrash)

        assertEquals(TaskUserMessage.TaskRestored, writes.undo().message)
        assertFalse(tasks.getTaskById(first.id)!!.isInTrash)
        assertFalse(tasks.getTaskById(second.id)!!.isInTrash)
        assertEquals(listOf(first.id, second.id), schedule.rescheduled.map { it.id })
    }

    @Test
    fun completeSelected_skipsBlockedAndReportsIt() = runBlocking {
        val (tasks, _, _, _, _, bulkWrites) = harness()
        val blocker = tasks.insertTask(Task(title = "Onay", categoryId = 1))
        val blocked = tasks.insertTask(Task(title = "Teklif", categoryId = 1, blockedByTaskId = blocker.id))
        val open = tasks.insertTask(Task(title = "Dosya", categoryId = 1))

        val outcome = bulkWrites.completeSelected(setOf(blocked.id, open.id))

        assertTrue(outcome.exitSelection)
        assertEquals(blocked to listOf(blocker), outcome.blockedCompletion)
        assertFalse(tasks.getTaskById(blocked.id)!!.isCompleted)
        assertTrue(tasks.getTaskById(open.id)!!.isCompleted)
    }

    @Test
    fun toggleHabit_cancelsTodaysAlarmAndRestoresItWhenUndone() = runBlocking {
        val (tasks, _, schedule, habitWrites) = harness()
        val habit = tasks.insertTask(
            Task(title = "Su", categoryId = 1, kind = LifeItemKind.HABIT, hasNotification = true),
        )

        habitWrites.toggleHabit(habit.id, LocalDate.now())
        assertEquals(listOf(habit.id), schedule.cancelled)
        assertTrue(schedule.scheduled.isEmpty())

        habitWrites.toggleHabit(habit.id, LocalDate.now())
        assertEquals(listOf(habit.id), schedule.scheduled.map { it.id })
    }

    @Test
    fun editHabitAmount_reachingTargetCancelsTodaysAlarm() = runBlocking {
        val (tasks, _, schedule, habitWrites) = harness()
        val habit = tasks.insertTask(
            Task(
                title = "Su",
                categoryId = 1,
                kind = LifeItemKind.HABIT,
                hasNotification = true,
                habitTargetPerDay = 2,
            ),
        )

        val outcome = habitWrites.editHabitAmount(habit.id, LocalDate.now(), HabitAmountEdit.Add(2))

        assertTrue(outcome.refreshStats)
        assertEquals(listOf(habit.id), schedule.cancelled)
    }

    @Test
    fun setHabitPause_alarmFailureKeepsPauseAndReportsIt() = runBlocking {
        val (tasks, _, schedule, habitWrites) = harness()
        val habit = tasks.insertTask(
            Task(title = "Su", categoryId = 1, kind = LifeItemKind.HABIT, hasNotification = true),
        )
        val pause = HabitPause(LocalDate.now().plusDays(1), LocalDate.now().plusDays(2))
        schedule.throwOnSchedule = true

        val outcome = habitWrites.setHabitPause(habit.id, pause)

        assertEquals(TaskUserMessage.TaskUpdatedAlarmSyncFailed, outcome.message)
        assertEquals(listOf(pause), tasks.getTaskById(habit.id)?.habitPauses)
    }

    @Test
    fun stageIncomingShare_dropsUnreadableAndKeepsText() = runBlocking {
        val (_, _, _, _, attachmentWrites) = harness()

        val result = attachmentWrites.stageIncomingShare(
            ShareCaptureInput(subject = "Fatura", streams = listOf(ShareStreamRef("content://x"))),
        )

        assertEquals("Fatura", result?.draft?.title)
        assertTrue(result!!.draft.stagedAttachments.isEmpty())
        assertTrue(result.droppedUnreadable)
    }

    @Test
    fun saveVoiceNote_rejectsRecordThatIsNotANote() = runBlocking {
        val (tasks, _, _, _, attachmentWrites) = harness()
        val task = tasks.insertTask(Task(title = "Görev", categoryId = 1))

        assertFalse(attachmentWrites.saveVoiceNote(task.id, "ses.m4a", byteArrayOf(1)))
    }

    @Test
    fun guardTaskWrite_reportsFailureAndRefreshes() = runBlocking {
        val outcome = guardTaskWrite { error("db") }

        assertEquals(TaskUserMessage.TaskUpdateFailed, outcome.message)
        assertTrue(outcome.reloadDates)
        assertTrue(outcome.refreshWidget)
        assertFalse(outcome.closeEditor)
    }

    @Test(expected = CancellationException::class)
    fun guardTaskWrite_rethrowsCancellation(): Unit = runBlocking {
        guardTaskWrite { throw CancellationException() }
    }

    @Test(expected = CancellationException::class)
    fun quickAdd_rethrowsCancellation(): Unit = runBlocking {
        val repository = object : FakeTaskRepository() {
            override suspend fun insertTask(task: Task): Task = throw CancellationException()
        }
        harness(repository).writes.quickAdd(
            title = "Ara",
            date = date,
            notificationTime = null,
            selectedDate = date,
        )
    }

    @Test
    fun undoDelete_failureKeepsRecordForRetry() = runBlocking {
        var failRestore = true
        val repository = object : FakeTaskRepository() {
            override suspend fun restoreTask(task: Task): Task {
                if (failRestore) error("disk full")
                return super.restoreTask(task)
            }
        }
        val (tasks, writes) = harness(repository)
        val task = tasks.insertTask(Task(title = "Call", date = date, categoryId = 1L))
        writes.delete(task)

        assertEquals(TaskUserMessage.UndoFailed, writes.undo().message)
        assertTrue(tasks.getTaskById(task.id)!!.isInTrash)

        failRestore = false
        assertEquals(TaskUserMessage.TaskRestored, writes.undo().message)
        assertFalse(tasks.getTaskById(task.id)!!.isInTrash)
    }

    @Test
    fun undoCompletion_failureKeepsRecordForRetry() = runBlocking {
        var failRead = false
        val repository = object : FakeTaskRepository() {
            override suspend fun getTaskById(id: Long): Task? {
                if (failRead) error("db")
                return super.getTaskById(id)
            }
        }
        val (tasks, writes) = harness(repository)
        val task = tasks.insertTask(Task(title = "Tik", date = date, categoryId = 1L))
        writes.updateCompletion(task.id, isCompleted = true, forceBlocked = false)

        failRead = true
        assertEquals(TaskUserMessage.UndoFailed, writes.undo().message)

        failRead = false
        assertEquals(TaskUserMessage.TaskRestored, writes.undo().message)
        assertFalse(tasks.getTaskById(task.id)!!.isCompleted)
    }

    private data class Harness(
        val tasks: FakeTaskRepository,
        val writes: TaskWrites,
        val schedule: FakeTaskScheduleCommands,
        val habitWrites: HabitWrites,
        val attachmentWrites: AttachmentWrites,
        val bulkWrites: BulkTaskWrites,
    )

    private fun harness(tasks: FakeTaskRepository = FakeTaskRepository()): Harness {
        val habits = FakeHabitRepository(tasks)
        val schedule = FakeTaskScheduleCommands()
        val categories = FakeCategoryRepository(
            listOf(
                Category(id = 1L, name = "Genel", color = 1L),
                Category(id = 2L, name = "İş", color = 2L),
            ),
        )
        val preferences = FakeUserPreferencesRepository(UserPreferences(defaultCategoryId = 1L))
        val ensure = EnsureRepeatingTasksUseCase(tasks)
        val addTask = AddTaskUseCase(tasks, ensure)
        val emptyAttachments = EmptyAttachmentRepository()
        val undoStore = TaskUndoStore()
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
            promoteNoteToTaskUseCase = PromoteNoteToTaskUseCase(tasks),
            applyRoutineTemplateUseCase = ApplyRoutineTemplateUseCase(
                addTaskUseCase = addTask,
                taskRepository = tasks,
                habitRepository = habits,
                categoryRepository = categories,
            ),
            copyTaskUseCase = CopyTaskUseCase(tasks),
            rescheduleTaskDateUseCase = RescheduleTaskDateUseCase(tasks),
            addAttachmentUseCase = AddAttachmentUseCase(emptyAttachments),
            userPreferencesRepository = preferences,
            taskTemplateRepository = FakeTaskTemplateRepository(),
            schedule = schedule,
            undoStore = undoStore,
        )
        val habitWrites = HabitWrites(tasks, ToggleHabitCompletionUseCase(tasks, habits), schedule)
        val attachmentWrites = AttachmentWrites(
            taskRepository = tasks,
            addAttachmentUseCase = AddAttachmentUseCase(emptyAttachments),
            attachmentRepository = emptyAttachments,
            contentAttachmentReader = object : ContentAttachmentReader {
                override suspend fun read(
                    uri: String,
                    mimeType: String?,
                    displayName: String?,
                ): AttachmentBytes? = null
            },
        )
        val bulkWrites = BulkTaskWrites(
            taskRepository = tasks,
            categoryRepository = categories,
            toggleTaskCompletionUseCase = ToggleTaskCompletionUseCase(tasks),
            rescheduleTaskDateUseCase = RescheduleTaskDateUseCase(tasks),
            deleteTaskUseCase = DeleteTaskUseCase(tasks, FakeGoalRepository()),
            schedule = schedule,
            undoStore = undoStore,
        )
        return Harness(tasks, writes, schedule, habitWrites, attachmentWrites, bulkWrites)
    }

    private class FakeTaskScheduleCommands : TaskScheduleCommands {
        val cancelled = mutableListOf<Long>()
        val scheduled = mutableListOf<Task>()
        val rescheduled = mutableListOf<Task>()
        var scheduleResult: AlarmScheduleResult = AlarmScheduleResult.Scheduled
        var throwOnSchedule: Boolean = false

        override fun scheduleAll(tasks: Collection<Task>): List<AlarmScheduleResult> {
            if (throwOnSchedule) error("schedule failed")
            scheduled += tasks
            return tasks.map { scheduleResult }
        }

        override fun schedule(task: Task): AlarmScheduleResult {
            if (throwOnSchedule) error("schedule failed")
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
        override suspend fun updatePlaceCoordinates(placeKey: String, latitude: Double?, longitude: Double?) {
            val place = getPlaceByKey(placeKey) ?: return
            updatePlace(place.copy(latitude = latitude, longitude = longitude))
        }

        override suspend fun updatePlace(place: Place) = Unit
        override suspend fun archivePlace(id: Long, archived: Boolean) = Unit
        override suspend fun deletePlace(place: Place) = Unit
        override suspend fun replaceAllPlaces(places: List<Place>) = Unit
    }

    private class FakeTaskTemplateRepository : TaskTemplateRepository {
        override val templatesFlow = MutableStateFlow<List<TaskTemplate>>(emptyList())
        override suspend fun saveTemplate(template: TaskTemplate) = Unit
        override suspend fun deleteTemplate(templateId: String) = Unit
        override suspend fun replaceAll(templates: List<TaskTemplate>) = Unit
    }

    private class FakeGoalRepository : GoalRepository {
        override fun observeActiveGoals(): Flow<List<Goal>> = emptyFlow()
        override fun observeAllGoals(): Flow<List<Goal>> = emptyFlow()
        override suspend fun getAllGoals(): List<Goal> = emptyList()
        override suspend fun getGoalById(id: Long): Goal? = null
        override suspend fun getGoalsByCategoryId(categoryId: Long): List<Goal> = emptyList()
        override suspend fun insertGoal(goal: Goal): Long = 1L
        override suspend fun updateGoal(goal: Goal, expected: Goal?) = Unit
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
        override fun observeAllAttachments(): Flow<List<Attachment>> = emptyFlow()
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
        override suspend fun listDiskFiles() = emptyList<com.example.lifeos.domain.storage.DiskFileRef>()
    }
}
