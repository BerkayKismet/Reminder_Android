package com.example.lifeos.domain

import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ContextReminderWhyRulesTest {

    @Test
    fun arriveHome() {
        val why = ContextReminderWhyRules.forTask(
            task(
                trigger = ContextTriggerType.ARRIVE,
                placeKey = SavedPlaceKeys.HOME,
                placeLabel = "Ev",
            ),
        )
        assertEquals(ContextReminderReason.ARRIVE_HOME, why.reason)
        assertNull(why.detail)
    }

    @Test
    fun wifiUsesSsid() {
        val why = ContextReminderWhyRules.forTask(
            task(trigger = ContextTriggerType.WIFI, wifi = "IsYeri"),
            wifiSsid = "IsYeri",
        )
        assertEquals(ContextReminderReason.WIFI, why.reason)
        assertEquals("IsYeri", why.detail)
    }

    private fun task(
        trigger: ContextTriggerType,
        placeKey: String? = null,
        placeLabel: String? = null,
        wifi: String? = null,
    ) = Task(
        id = 1L,
        title = "t",
        date = LocalDate.of(2026, 12, 13),
        categoryId = 1L,
        contextTrigger = trigger,
        placeKey = placeKey,
        placeLabel = placeLabel,
        wifiSsid = wifi,
    )
}
