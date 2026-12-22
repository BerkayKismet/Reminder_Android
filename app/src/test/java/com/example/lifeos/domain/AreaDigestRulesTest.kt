package com.example.lifeos.domain

import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences
import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AreaDigestRulesTest {
    private val task = Task(id = 1, title = "Market", date = LocalDate.of(2026, 12, 22), categoryId = 10)
    private val preferences = UserPreferences(dailyDigestEnabled = true, dailyDigestCategoryIds = setOf(10, 11))

    @Test
    fun includesOnlyTimedAlertsFromSelectedAreasWhenDigestIsEnabled() {
        assertTrue(AreaDigestRules.includes(task, preferences))
        assertTrue(AreaDigestRules.includes(task.copy(categoryId = 11), preferences))
        assertFalse(AreaDigestRules.includes(task.copy(categoryId = 12), preferences))
        assertFalse(AreaDigestRules.includes(task, preferences.copy(dailyDigestEnabled = false)))
        assertFalse(AreaDigestRules.includes(task, UserPreferences()))
    }

    @Test
    fun excludesAlertsTheUserReceivesSeparately() {
        assertFalse(AreaDigestRules.includes(task.copy(isStarred = true), preferences))
        assertFalse(AreaDigestRules.includes(task.copy(isMedication = true), preferences))
        assertFalse(AreaDigestRules.includes(task.copy(contextTrigger = ContextTriggerType.ARRIVE), preferences))
    }

    @Test
    fun rechecksWhetherTheTaskStillHasAnActiveTimedAlert() {
        assertFalse(AreaDigestRules.includes(task.copy(isCompleted = true), preferences))
        assertFalse(AreaDigestRules.includes(task.copy(isArchived = true), preferences))
        assertFalse(AreaDigestRules.includes(task.copy(isSkipped = true), preferences))
        assertFalse(AreaDigestRules.includes(task.copy(deletedAt = 1L), preferences))
        assertFalse(AreaDigestRules.includes(task.copy(hasNotification = false), preferences))
        assertFalse(AreaDigestRules.includes(task.copy(date = null), preferences))
    }
}
