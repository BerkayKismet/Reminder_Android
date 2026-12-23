package com.example.lifeos

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.InboxTaskPlacement
import com.example.lifeos.ui.InboxWriteState
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.screens.InboxProcessingDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InboxProcessingFlowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aFailedSaveKeepsDraftAndReopeningReturnsToFirstUnprocessedTask() {
        val first = Task(id = 1, title = "First task", description = "Draft", categoryId = 1)
        val second = Task(id = 2, title = "Second task", categoryId = 1)
        val project = Project(id = 7, title = "Selected project", categoryId = 1)
        val queue = mutableStateOf(listOf(first, second))
        val open = mutableStateOf(true)
        val write = mutableStateOf(InboxWriteState())
        val saves = mutableListOf<TaskUserAction.ProcessInboxTask>()

        compose.setContent {
            MaterialTheme {
                TextButton(onClick = { open.value = true }) { Text("Open inbox") }
                if (open.value) {
                    InboxProcessingDialog(
                        queue = queue.value,
                        projects = listOf(project),
                        people = emptyList(),
                        writeState = write.value,
                        onAction = { action ->
                            if (action is TaskUserAction.ProcessInboxTask) {
                                saves += action
                                if (saves.size == 1) {
                                    write.value = InboxWriteState(failedTaskId = action.task.id)
                                } else {
                                    queue.value = queue.value.filterNot { it.id == action.task.id }
                                    write.value = InboxWriteState(savedTaskId = action.task.id)
                                }
                            }
                        },
                        onClose = { open.value = false },
                    )
                }
            }
        }

        compose.onNodeWithText(first.title).performTextReplacement("Edited title")
        compose.onNodeWithText(first.description).performTextReplacement("Edited notes")
        compose.onNodeWithText(label(R.string.inbox_process_plan)).performClick()
        compose.onNodeWithText(label(R.string.inbox_process_project)).performClick()
        compose.onNodeWithText(label(R.string.inbox_process_pick_project)).performClick()
        compose.onNodeWithText(project.title).performClick()
        compose.onNodeWithText(label(R.string.save)).performClick()

        compose.onNodeWithText(label(R.string.inbox_process_error)).assertExists()
        compose.onNodeWithText("Edited title").assertExists()
        compose.onNodeWithText("Edited notes").assertExists()
        compose.onNodeWithText(project.title).assertExists()
        compose.onNodeWithText(label(R.string.save)).performClick()

        compose.onNodeWithText(second.title).assertExists()
        compose.onNodeWithText(label(R.string.inbox_process_skip)).performClick()
        compose.onNodeWithText(label(R.string.inbox_process_empty)).assertExists()
        compose.onNodeWithText(label(R.string.inbox_process_close)).performClick()
        compose.onNodeWithText("Open inbox").performClick()
        compose.onNodeWithText(second.title).assertExists()

        compose.runOnIdle {
            val expected = TaskUserAction.ProcessInboxTask(
                first, "Edited title", "Edited notes", InboxTaskPlacement.Project(project.id),
            )
            assertEquals(listOf(expected, expected), saves)
        }
    }

    private fun label(id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
}
