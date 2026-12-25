package com.example.lifeos.ui.navigation

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.ui.PlanPane
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationStateFlowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun entryShowsLatestStateWhenBackStackIsUnchanged() {
        compose.setContent {
            var pane by remember { mutableStateOf(PlanPane.CALENDAR) }
            val navigationState = rememberNavigationState(TodayRoute, TopLevelRoutes)
            // Gerçek host gibi durumu değer olarak yakala.
            val currentPane = pane
            val provider = entryProvider<NavKey> {
                entry<TodayRoute> {
                    TextButton(onClick = { pane = PlanPane.WEEK }) { Text(currentPane.name) }
                }
                entry<CalendarRoute> {}
                entry<AreasRoute> {}
            }
            NavDisplay(entries = navigationState.toDecoratedEntries(provider), onBack = {})
        }

        compose.onNodeWithText("CALENDAR").performClick()

        compose.onNodeWithText("WEEK").assertIsDisplayed()
    }
}
