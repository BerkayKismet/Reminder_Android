package com.example.lifeos

import android.text.format.DateFormat
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.PlanPane
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.ui.screens.PlanTabContent
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlanAvailabilityFlowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun anotherDayCanBeSearchedFromPlanWithoutDispatchingTaskChanges() {
        val date = LocalDate.of(2026, 12, 20)
        val event = Task(
            id = 1,
            title = "All day",
            date = date,
            categoryId = 1,
            kind = LifeItemKind.EVENT,
            allDayEventDays = 1,
        )
        val meeting = Task(
            id = 2,
            title = "Meeting",
            date = date,
            categoryId = 1,
            planTime = LocalTime.NOON,
            estimatedMinutes = 30,
        )
        val actions = mutableListOf<TaskUserAction>()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            MaterialTheme {
                PlanTabContent(
                    uiState = TaskUiState(
                        selectedDate = date,
                        planPane = PlanPane.AGENDA,
                        activeTasks = listOf(event, meeting),
                    ),
                    catalog = CatalogUiState(),
                    onAction = { actions.add(it) },
                    onOpenEditTask = {},
                    onOpenFocus = {},
                    useTwoPaneCalendar = false,
                )
            }
        }

        compose.onNodeWithContentDescription(context.getString(R.string.plan_tools_menu)).performClick()
        compose.onNodeWithText(context.getString(R.string.plan_availability_title)).performClick()
        val overlap = context.getString(
            R.string.plan_availability_conflict_row,
            event.title,
            meeting.title,
            "12:00 – 12:30",
        )
        compose.onNodeWithText(overlap).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.plan_availability_no_slots))
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.plan_availability_other_date))
            .performScrollTo().performClick()
        val locale = context.resources.configuration.locales[0]
        val datePattern = DateFormat.getBestDateTimePattern(locale, "yMMMMEEEEd")
        val nextDateLabel = date.plusDays(1).format(DateTimeFormatter.ofPattern(datePattern, locale))
        compose.onNodeWithText(nextDateLabel, substring = true).performClick()
        compose.onNodeWithText(context.getString(R.string.ok)).performClick()
        compose.onNodeWithText("00:00 – 24:00").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(overlap).assertDoesNotExist()
        compose.runOnIdle { assertTrue(actions.isEmpty()) }
    }
}
