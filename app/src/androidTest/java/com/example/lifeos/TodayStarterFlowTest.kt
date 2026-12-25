package com.example.lifeos

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TodayHub
import com.example.lifeos.ui.HomeTab
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.ui.navigation.HomeScreenNavigation
import com.example.lifeos.ui.screens.HomeScreen
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TodayStarterFlowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun todayShowsPersonalTaskAndKeepsWeeklyInsightCollapsed() {
        val date = LocalDate.of(2026, 12, 13)
        val personalTask = Task(id = 1, title = "Kendi görevim", date = date, categoryId = 1)
        val state = TaskUiState(
            selectedDate = date,
            activeTasks = listOf(personalTask),
            todayHub = TodayHub(todayTasks = listOf(personalTask)),
        )
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            MaterialTheme {
                HomeScreen(
                    uiState = state,
                    catalog = CatalogUiState(),
                    homeTab = HomeTab.TODAY,
                    onAction = {},
                    onSettingsAction = {},
                    onCatalogAction = {},
                    onJournalAction = {},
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
                        onOpenAddKind = {},
                    ),
                )
            }
        }

        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(personalTask.title))
        compose.onNodeWithText(personalTask.title).assertExists()
        val weeklyInsight = context.getString(R.string.weekly_insight_title)
        compose.onNodeWithText(weeklyInsight).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.today_load_title)).performScrollTo().performClick()
        compose.onNodeWithText(weeklyInsight).assertExists()
    }
}
