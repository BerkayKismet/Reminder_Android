package com.example.lifeos

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.components.LifeAreasSection
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LifeAreasFlowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun areaOpensAndClosesInPlace() {
        compose.setContent {
            MaterialTheme {
                LifeAreasSection(
                    categories = listOf(Category(id = 1, name = "Sağlık", color = 0L, icon = "S")),
                    tasks = listOf(Task(id = 1, title = "Randevu al", categoryId = 1)),
                    onManageAreas = {},
                    onTaskClick = {},
                )
            }
        }

        compose.onNodeWithText("Randevu al").assertDoesNotExist()
        compose.onNodeWithText("Sağlık").performClick()
        compose.onNodeWithText("Randevu al").assertIsDisplayed()
        compose.onNodeWithText("Sağlık").performClick()
        compose.onNodeWithText("Randevu al").assertDoesNotExist()
    }
}
