package com.example.lifeos

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.components.TaskList
import com.example.lifeos.ui.screens.AddTaskScreen
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskAccessibilityFlowTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun taskSummaryAndGestureAlternativesAreAvailableFromTheList() {
        val task = Task(
            id = 1,
            title = "Sunum",
            date = LocalDate.of(2099, 1, 3),
            categoryId = 1,
            hasNotification = false,
            subtasks = listOf(SubTask(title = "Taslak", isCompleted = true), SubTask(title = "Son kontrol")),
        )
        var order = emptyList<Long>()
        var completion: Pair<Long, Boolean>? = null
        var postponedTask: Long? = null

        compose.setContent {
            MaterialTheme {
                TaskList(
                    tasks = listOf(task, Task(id = 2, title = "Alışveriş", categoryId = 1)),
                    onTaskCompleted = { id, checked -> completion = id to checked },
                    onTaskDeleted = {},
                    onTaskDeletedCompletely = {},
                    onTaskPostponeThisEvening = { postponedTask = it.id },
                    reorderEnabled = true,
                    onReorder = { order = it },
                    showHeader = false,
                    showProgress = false,
                    useCard = false,
                )
            }
        }

        compose.onNode(SemanticsMatcher.expectValue(
            SemanticsProperties.StateDescription,
            "Açık · 3 Oca 2099 · 2 alt görevden 1 tanesi tamamlandı",
        )).assertIsDisplayed()
        val actions = context.getString(R.string.task_actions)
        val menus = compose.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(actions)),
        )
        menus[0].performClick()
        compose.onNodeWithText(context.getString(R.string.notification_complete)).performClick()
        compose.runOnIdle { assertEquals(1L to true, completion) }

        menus[0].performClick()
        compose.onNodeWithText(context.getString(R.string.reschedule_this_evening)).performClick()
        compose.runOnIdle { assertEquals(1L, postponedTask) }

        menus[0].performClick()
        compose.onNodeWithText(context.getString(R.string.task_move_down)).performClick()
        compose.runOnIdle { assertEquals(listOf(2L, 1L), order) }
        menus[1].performClick()
        compose.onNodeWithText(context.getString(R.string.task_move_up)).performClick()
        compose.runOnIdle { assertEquals(listOf(1L, 2L), order) }
    }

    @Test
    fun editorActionsCanBeReachedAtDoubleFontScale() {
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 2f)) {
                MaterialTheme {
                    Box(Modifier.width(280.dp)) {
                        AddTaskScreen(onBack = {}, onSaveTask = {})
                    }
                }
            }
        }

        compose.onNodeWithText(context.getString(R.string.cancel)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.add)).performScrollTo().assertIsDisplayed()
    }
}
