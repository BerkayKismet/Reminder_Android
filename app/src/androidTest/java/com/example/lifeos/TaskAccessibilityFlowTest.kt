package com.example.lifeos

import android.app.UiAutomation
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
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
import org.junit.Assert.assertTrue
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
        var subtaskCompletion: Triple<Long, String, Boolean>? = null

        compose.setContent {
            MaterialTheme {
                TaskList(
                    tasks = listOf(task, Task(id = 2, title = "Alışveriş", categoryId = 1)),
                    onTaskCompleted = { id, checked -> completion = id to checked },
                    onTaskDeleted = {},
                    onTaskDeletedCompletely = {},
                    onTaskPostponeThisEvening = { postponedTask = it.id },
                    onSubTaskCompleted = { taskId, subtaskId, checked ->
                        subtaskCompletion = Triple(taskId, subtaskId, checked)
                    },
                    reorderEnabled = true,
                    onReorder = { order = it },
                    showHeader = false,
                    showProgress = false,
                    useCard = false,
                )
            }
        }

        val summary = "Açık · 3 Oca 2099 · 2 alt görevden 1 tanesi tamamlandı"
        compose.onNode(SemanticsMatcher.expectValue(
            SemanticsProperties.StateDescription,
            summary,
        )).assertIsDisplayed()
        assertTaskSummaryOnAccessibilityFocus(task.title, summary)
        compose.onNodeWithContentDescription("Sunum tamamlanma durumu").assertIsOff()
        compose.onNodeWithText("Taslak").assertIsOn()
        compose.onNodeWithText("Son kontrol").assertIsOff().performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle {
            assertEquals(Triple(task.id, task.subtasks[1].id, true), subtaskCompletion)
        }

        val presentationMenu = compose.onNodeWithContentDescription("Sunum için işlemler")
        compose.onNodeWithContentDescription("Alışveriş için işlemler").assertIsDisplayed()
        presentationMenu.performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText(context.getString(R.string.notification_complete)).performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(1L to true, completion) }

        presentationMenu.performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText(context.getString(R.string.reschedule_this_evening)).performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(1L, postponedTask) }

        presentationMenu.performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText(context.getString(R.string.task_move_down)).performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(listOf(2L, 1L), order) }
        presentationMenu.performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText(context.getString(R.string.task_move_up)).performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(listOf(1L, 2L), order) }
    }

    private fun assertTaskSummaryOnAccessibilityFocus(title: String, summary: String) {
        val automation = InstrumentationRegistry.getInstrumentation().getUiAutomation(
            UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES,
        )
        val nodes = checkNotNull(automation.rootInActiveWindow).descendants().toList()
        val node = checkNotNull(nodes.firstOrNull { it.stateDescription?.toString() == summary }) {
            nodes.joinToString("\n") { "${it.text} | ${it.contentDescription} | ${it.stateDescription}" }
        }
        assertTrue(node.descendants().any {
            it.text?.toString() == title || it.contentDescription?.toString() == title
        })
        if (node.isAccessibilityFocused) {
            node.performAction(AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS)
        }
        val focusEvent = automation.executeAndWaitForEvent(
            {
                assertTrue(node.performAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS))
            },
            { event ->
                event.eventType == AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED &&
                    event.source?.stateDescription?.toString() == summary
            },
            5_000,
        )
        assertEquals(summary, focusEvent.source?.stateDescription?.toString())
    }

    private fun AccessibilityNodeInfo.descendants(): Sequence<AccessibilityNodeInfo> = sequence {
        yield(this@descendants)
        for (index in 0 until childCount) {
            getChild(index)?.let { yieldAll(it.descendants()) }
        }
    }

    @Test
    fun editorShowsAddAndOpensMoreOptionsAtDoubleFontScale() {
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
        compose.onNodeWithText(context.getString(R.string.add)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.tags_label)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.editor_options_more)).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.tags_label)).performScrollTo().assertIsDisplayed()
    }
}
