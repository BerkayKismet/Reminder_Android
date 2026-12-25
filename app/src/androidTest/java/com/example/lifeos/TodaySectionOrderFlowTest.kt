package com.example.lifeos

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.platform.app.InstrumentationRegistry
import com.example.lifeos.domain.model.TodaySection
import com.example.lifeos.ui.components.TodaySectionOrderDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class TodaySectionOrderFlowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun failedSaveKeepsDraftForRetryAndDefaultOrderCanBeRestored() {
        val order = mutableStateOf(TodaySection.defaultOrder)
        var attempts = 0
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val open = mutableStateOf(true)
        val save = context.getString(R.string.save)
        val reset = context.getString(R.string.today_section_order_reset)

        compose.setContent {
            MaterialTheme {
                if (open.value) TodaySectionOrderDialog(
                    order = order.value,
                    onSave = { sections, onSaved ->
                        attempts++
                        if (attempts == 1) {
                            onSaved(false)
                        } else {
                            order.value = sections
                            onSaved(true)
                        }
                    },
                    onClose = { open.value = false },
                )
            }
        }

        compose.onNodeWithContentDescription(
            context.getString(
                R.string.today_section_move_down,
                context.getString(R.string.today_now_title),
            ),
        ).performClick()
        compose.onNodeWithText(save).performClick()
        compose.onNodeWithText(context.getString(R.string.today_section_order_save_failed)).assertExists()
        compose.runOnIdle { assertEquals(TodaySection.defaultOrder, order.value) }

        compose.onNodeWithText(save).performClick()
        compose.runOnIdle {
            assertEquals(listOf(TodaySection.OVERDUE, TodaySection.NOW), order.value.take(2))
            assertFalse(open.value)
            open.value = true
        }

        compose.onNode(hasScrollAction()).performScrollToNode(hasText(reset))
        compose.onNodeWithText(reset).performClick()
        compose.onNodeWithText(save).performClick()
        compose.runOnIdle { assertEquals(TodaySection.defaultOrder, order.value) }
    }
}
