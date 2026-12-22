package com.example.lifeos

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TodayHub
import com.example.lifeos.ui.HomeTab
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.ui.navigation.HomeScreenNavigation
import com.example.lifeos.ui.screens.HomeScreen
import com.example.lifeos.ui.settings.SettingsUserAction
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TodayStarterFlowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun examplesCanBeRemovedAfterAddingPersonalTask() {
        val date = LocalDate.of(2026, 12, 13)
        val personalTask = Task(id = 1, title = "Kendi görevim", date = date, categoryId = 1)
        val state = mutableStateOf(TaskUiState(selectedDate = date))
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val showExamples = context.getString(R.string.today_starter_show_examples)
        val exampleTask = context.getString(R.string.today_starter_example_task)
        val addTask = context.getString(R.string.today_starter_add_task)
        val removeExamples = context.getString(R.string.today_starter_remove_examples)
        val addRequests = mutableListOf<LifeItemKind>()
        compose.setContent {
            MaterialTheme {
                HomeScreen(
                    uiState = state.value,
                    catalog = CatalogUiState(),
                    homeTab = HomeTab.TODAY,
                    onAction = {},
                    onSettingsAction = { action ->
                        if (action is SettingsUserAction.SetOnboardingCompleted) {
                            val current = state.value
                            state.value = current.copy(
                                preferences = current.preferences.copy(
                                    onboardingCompleted = action.completed,
                                ),
                            )
                        }
                    },
                    onCatalogAction = {},
                    onJournalAction = {},
                    showJournalEditor = false,
                    snackbarHostState = remember { SnackbarHostState() },
                    navigation = HomeScreenNavigation(
                        onOpenSearch = {},
                        onOpenSettings = {},
                        onOpenBackup = {},
                        onOpenCategories = {},
                        onOpenPeople = {},
                        onOpenAssets = {},
                        onOpenAddTask = {},
                        onOpenEditTask = {},
                        onOpenAddKind = { kind ->
                            addRequests += kind
                            state.value = state.value.copy(
                                activeTasks = listOf(personalTask),
                                todayHub = TodayHub(todayTasks = listOf(personalTask)),
                            )
                        },
                    ),
                )
            }
        }

        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(showExamples))
        compose.onNodeWithText(showExamples).performClick()
        compose.onNodeWithText(exampleTask).performClick().assertIsOn()
        compose.onNodeWithText(addTask).performClick()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(removeExamples))
        compose.onNodeWithText(removeExamples).performClick()
        compose.onNodeWithText(exampleTask).assertDoesNotExist()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(personalTask.title))
        compose.onNodeWithText(personalTask.title).assertExists()
        val weeklyInsight = context.getString(R.string.weekly_insight_title)
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(weeklyInsight))
        compose.onNodeWithText(weeklyInsight).assertExists()
        compose.runOnIdle { assertEquals(listOf(LifeItemKind.TASK), addRequests) }
    }
}
