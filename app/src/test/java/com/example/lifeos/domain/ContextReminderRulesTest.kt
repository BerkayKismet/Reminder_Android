package com.example.lifeos.domain

import com.example.lifeos.domain.model.ContextReminderPolicy
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ContextReminderRulesTest {
    private val zone = ZoneId.of("Europe/Istanbul")
    private val friday = LocalDate.of(2026, 12, 25)
    private val task = Task(
        id = 1,
        title = "Eve gelince",
        categoryId = 1,
        contextTrigger = ContextTriggerType.ARRIVE,
        contextReminderPolicy = ContextReminderPolicy(
            days = DayOfWeek.entries.take(5).toSet(),
            start = LocalTime.of(18, 0),
            end = LocalTime.of(22, 0),
            cooldownMinutes = 45,
        ),
    )
    private val enabled = UserPreferences(locationRemindersEnabled = true)

    @Test
    fun weekdayEveningWindowIncludesStartAndExcludesEnd() {
        for (trigger in ContextTriggerType.entries.filterNot { it == ContextTriggerType.NONE }) {
            val reminder = task.copy(contextTrigger = trigger)
            assertFalse(allows(task = reminder, event = at(friday, 8)))
            assertTrue(allows(task = reminder, event = at(friday, 18)))
            assertFalse(allows(task = reminder, event = at(friday, 22)))
            assertFalse(allows(task = reminder, event = at(friday.plusDays(1), 19)))
        }
    }

    @Test
    fun overnightWindowBelongsToItsStartDay() {
        val overnight = task.copy(contextReminderPolicy = task.contextReminderPolicy.copy(end = LocalTime.of(2, 0)))
        assertTrue(allows(task = overnight, event = at(friday.plusDays(1), 1)))
        assertFalse(allows(task = overnight, event = at(friday.plusDays(1), 2)))
        assertFalse(allows(task = overnight, event = at(friday, 19), delivery = at(friday.plusDays(1), 7)))
    }

    @Test
    fun reconnectIsSuppressedUntilTheConfiguredCooldownEnds() {
        val wifi = task.copy(contextTrigger = ContextTriggerType.WIFI)
        val firstDelivery = at(friday, 18)
        assertFalse(allows(task = wifi, event = at(friday, 18, 44), lastDelivery = firstDelivery))
        assertTrue(allows(task = wifi, event = at(friday, 18, 45), lastDelivery = firstDelivery))
    }

    @Test
    fun missingPolicyKeepsLegacyDefaults() {
        val policy = ContextReminderPolicy()
        val now = at(friday.plusDays(1), 9)
        assertTrue(policy.allowsRepeat(ContextTriggerType.ARRIVE, now, now))
        assertFalse(policy.allowsRepeat(ContextTriggerType.WIFI, now, now))
        assertFalse(policy.allowsRepeat(ContextTriggerType.BLUETOOTH, now, now))
        assertTrue(allows(task = task.copy(contextReminderPolicy = policy), event = now))
    }

    @Test
    fun returnDateOnlyAllowsFreshContextEvents() {
        val returnDate = friday.plusDays(1)
        val vacation = enabled.copy(
            awayModeEnabled = true,
            awayStartedAt = at(friday, 12),
            awayReturnDate = returnDate,
        )
        val allDay = task.copy(contextReminderPolicy = ContextReminderPolicy())
        val midnight = at(returnDate, 0)

        assertFalse(allows(allDay, at(friday, 18), preferences = vacation))
        assertFalse(allows(allDay, at(friday, 11), midnight, vacation))
        assertFalse(allows(allDay, at(friday, 18), midnight, vacation))
        assertTrue(allows(allDay, midnight, preferences = vacation))
        assertFalse(allows(allDay, midnight, preferences = vacation.copy(awayReturnDate = null)))
        assertFalse(allows(allDay, at(friday, 11), midnight, vacation.copy(awayModeEnabled = false)))
    }

    @Test
    fun aBlockedDeliveryDoesNotPreventANewEligibleEvent() {
        val firstEvent = at(friday, 19)
        assertFalse(allows(event = firstEvent, preferences = enabled.copy(locationRemindersEnabled = false)))
        assertTrue(allows(event = at(friday, 19, 1)))
    }

    private fun allows(
        task: Task = this.task,
        event: Long,
        delivery: Long = event,
        preferences: UserPreferences = enabled,
        lastDelivery: Long? = null,
    ) = ContextReminderRules.allows(task, preferences, event, delivery, zone, lastDelivery)

    private fun at(date: LocalDate, hour: Int, minute: Int = 0) =
        date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
}
