package com.example.lifeos.ui

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.FakeUserPreferencesRepository
import com.example.lifeos.domain.LifeReviewItem
import com.example.lifeos.domain.WeeklyInsight
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.GoalRepository
import com.example.lifeos.domain.repository.HabitRepository
import com.example.lifeos.domain.repository.LifeReviewProgressRepository
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.usecase.GetTaskStatsUseCase
import com.example.lifeos.domain.usecase.GetWeeklyInsightUseCase
import com.example.lifeos.domain.usecase.GoalSessionResult
import com.example.lifeos.domain.usecase.WeeklyGoalPlanningUseCase
import java.lang.reflect.Proxy
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeReviewControllerTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val project = Project(id = 3, title = "Taşınma", categoryId = 1)
    private val tasks = FakeTaskRepository().apply {
        this.tasks += Task(id = 5, title = "Ara", categoryId = 1, rescheduleCount = 2)
    }
    private val progress = FakeProgress()
    private var loadFails = false
    private var editorFails = false
    private var session: () -> GoalSessionResult = { GoalSessionResult(emptyList(), saved = true) }
    private val opened = mutableListOf<LifeReviewItem>()
    private val insights = mutableListOf<WeeklyInsight>()
    private val messages = mutableListOf<TaskUserMessage>()
    private val outcomes = mutableListOf<TaskWriteOutcome>()

    private val projects = emptyListRepository<ProjectRepository> {
        check(!loadFails)
        listOf(project)
    }
    private val controller = LifeReviewController(
        taskRepository = tasks,
        projectRepository = projects,
        progressRepository = progress,
        userPreferencesRepository = FakeUserPreferencesRepository(UserPreferences()),
        getWeeklyInsight = GetWeeklyInsightUseCase(tasks, GetTaskStatsUseCase(tasks)),
        weeklyGoalPlanning = WeeklyGoalPlanningUseCase(
            goals = emptyListRepository<GoalRepository>(),
            habits = emptyListRepository<HabitRepository>(),
            projects = projects,
            tasks = tasks,
        ),
        scope = scope,
        openItemEditor = {
            check(!editorFails)
            opened += it
        },
        onInsightLoaded = insights::add,
        showUserMessage = messages::add,
        applyWriteOutcome = outcomes::add,
        scheduleSession = { _, _, _ -> session() },
    )

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun loadFailureShowsMessageAndCanBeRetried() {
        loadFails = true
        controller.openLifeReview()
        assertEquals(listOf<TaskUserMessage>(TaskUserMessage.LifeReviewLoadFailed), messages)
        assertNull(controller.state.value.review)
        assertFalse(controller.state.value.busy)

        loadFails = false
        controller.openLifeReview()
        assertNotNull(controller.state.value.review)
        assertFalse(controller.state.value.busy)
        assertEquals(1, insights.size)
    }

    @Test
    fun savedProgressResumesTheQueue() {
        progress.keys += "project:3"
        controller.openLifeReview()

        assertTrue(controller.state.value.isReviewing)
        assertEquals(setOf("project:3"), controller.state.value.reviewedKeys)
    }

    @Test
    fun advanceKeepsItemAfterFailureThenFinishesQueue() {
        controller.openLifeReview()
        progress.fails = true
        controller.advanceLifeReview("project:3")
        assertTrue(controller.state.value.saveFailed)
        assertFalse(controller.state.value.busy)
        assertTrue(controller.state.value.reviewedKeys.isEmpty())

        progress.fails = false
        controller.advanceLifeReview("task:5")
        assertTrue("Sırası gelmeyen kayıt ilerletilmez", progress.keys.isEmpty())
        controller.advanceLifeReview("project:3")
        controller.advanceLifeReview("task:5")
        assertFalse(controller.state.value.saveFailed)
        assertEquals(setOf("project:3", "task:5"), progress.keys)

        controller.advanceLifeReview(null)
        assertTrue(progress.keys.isEmpty())
        assertEquals(LifeReviewState(), controller.state.value)
    }

    @Test
    fun editFailureKeepsReviewOpenAndCanBeRetried() {
        controller.openLifeReview()
        editorFails = true
        controller.editLifeReviewItem()
        assertTrue(controller.state.value.saveFailed)
        assertFalse(controller.state.value.busy)
        assertNotNull(controller.state.value.review)

        editorFails = false
        controller.editLifeReviewItem()
        assertEquals(listOf<LifeReviewItem>(LifeReviewItem.ProjectWithoutNextStep(project)), opened)
        assertNull(controller.state.value.review)
        assertFalse(controller.state.value.busy)
    }

    @Test
    fun goalSessionStaysOpenUntilSaved() {
        val start = LocalDateTime.of(2026, 8, 3, 10, 0)
        controller.openGoalSession(4)

        session = { error("db") }
        controller.scheduleGoalSession(start)
        assertGoalSessionFailed()
        session = { GoalSessionResult(emptyList(), saved = false) }
        controller.scheduleGoalSession(start)
        assertGoalSessionFailed()
        assertTrue(outcomes.isEmpty())

        session = { GoalSessionResult(emptyList(), saved = true) }
        controller.scheduleGoalSession(start)
        assertNull(controller.state.value.sessionGoalId)
        assertFalse(controller.state.value.sessionSaveFailed)
        assertFalse(controller.state.value.busy)
        assertEquals(
            listOf(TaskWriteOutcome(reloadDates = true, refreshStats = true, refreshWidget = true)),
            outcomes,
        )
    }

    private fun assertGoalSessionFailed() {
        val state = controller.state.value
        assertEquals(4L, state.sessionGoalId)
        assertTrue(state.sessionSaveFailed)
        assertFalse(state.busy)
    }

    private class FakeProgress : LifeReviewProgressRepository {
        val keys = mutableSetOf<String>()
        var fails = false

        override suspend fun reviewedKeys(): Set<String> = keys.toSet()
        override suspend fun markReviewed(key: String) {
            check(!fails)
            keys += key
        }

        override suspend fun clear() {
            check(!fails)
            keys.clear()
        }
    }

    private companion object {
        /** Bu akış yalnız `getAll*` çağırır; diğer çağrılar testi düşürür. */
        inline fun <reified T : Any> emptyListRepository(
            crossinline items: () -> List<Any> = { emptyList() },
        ): T = Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            check(method.name.startsWith("getAll")) { method.name }
            items()
        } as T
    }
}
