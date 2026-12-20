package com.example.lifeos

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.PlanPane
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.ui.screens.PlanTabContent
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlanDailyCapacityFlowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun invalidBudgetCanBeCorrectedAndOverflowIsShownBesideUnknownCount() {
        val day = LocalDate.of(2026, 12, 20)
        val tasks = listOf(
            Task(id = 1, title = "Known", date = day, categoryId = 1, estimatedMinutes = 240),
            Task(id = 2, title = "Unknown", date = day, categoryId = 1),
        )
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            MaterialTheme {
                var capacity by remember { mutableIntStateOf(480) }
                PlanTabContent(
                    uiState = TaskUiState(
                        selectedDate = day,
                        planPane = PlanPane.AGENDA,
                        activeTasks = tasks,
                        planDailyCapacityMinutes = capacity,
                    ),
                    catalog = CatalogUiState(),
                    onAction = { action ->
                        check(action is TaskUserAction.SetPlanDailyCapacity)
                        capacity = action.minutes
                    },
                    onOpenEditTask = {},
                    onOpenFocus = {},
                    useTwoPaneCalendar = false,
                )
            }
        }

        compose.onNodeWithText(context.getString(R.string.plan_capacity_load, 240, 480)).performClick()
        val field = compose.onNode(hasSetTextAction())
        field.performTextReplacement("1441")
        compose.onNodeWithText(context.getString(R.string.plan_capacity_invalid)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.ok)).assertIsNotEnabled()
        field.performTextReplacement("180")
        compose.onNodeWithText(context.getString(R.string.ok)).performClick()

        compose.onNodeWithText(context.getString(R.string.plan_capacity_overflow, 60)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.plan_capacity_unknown, 1)).assertIsDisplayed()
    }
}
