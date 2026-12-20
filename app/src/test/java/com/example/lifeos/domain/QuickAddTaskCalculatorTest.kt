package com.example.lifeos.domain

import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class QuickAddTaskCalculatorTest {

    private val now = LocalDateTime.of(2026, 3, 10, 10, 0)
    private val selectedDate = LocalDate.of(2026, 3, 12)
    private val homeCategory = Category(id = 7, name = "Ev", color = 1)
    private val otherCategory = Category(id = 2, name = "İş", color = 2)
    private val preferences = UserPreferences(
        defaultCategoryId = 7,
        defaultNotificationTime = LocalTime.of(9, 0),
        defaultRemindBeforeMinutes = 15,
        homeLatitude = 41.0,
        homeLongitude = 29.0,
        workLatitude = 41.1,
        workLongitude = 29.1,
    )

    @Test
    fun blankTitleReturnsNull() {
        val params = QuickAddTaskCalculator.plan(
            rawTitle = "   ",
            selectedDate = selectedDate,
            explicitNotificationTime = null,
            preferences = preferences,
            categories = listOf(homeCategory),
            people = emptyList(),
            places = emptyList(),
            now = now,
        )
        assertNull(params)
    }

    @Test
    fun missingCategoryReturnsNull() {
        val params = plan("market", categories = emptyList())
        assertNull(params)
    }

    @Test
    fun fallsBackToFirstCategoryWhenDefaultIsMissing() {
        val params = plan(
            rawTitle = "market",
            preferences = preferences.copy(defaultCategoryId = 99),
            categories = listOf(otherCategory, homeCategory),
        )
        assertEquals(2L, params?.categoryId)
        assertNull(params?.date) // T1: ipucu yoksa tarih uydurma
        assertEquals(LocalTime.of(9, 0), params?.notificationTime)
        assertEquals(listOf(15), params?.remindBeforeOffsets)
        assertFalse(params?.hasNotification == true)
    }

    @Test
    fun parsedTimeUsesZeroOffsetAndTomorrow() {
        val params = plan("yarın 15:00 doktor")
        assertEquals("doktor", params?.title)
        assertEquals(LocalDate.of(2026, 3, 11), params?.date)
        assertEquals(LocalTime.of(15, 0), params?.notificationTime)
        assertEquals(LocalTime.of(15, 0), params?.planTime)
        assertEquals(listOf(0), params?.remindBeforeOffsets)
        assertEquals(LifeItemKind.TASK, params?.kind)
    }

    @Test
    fun datedTaskWithoutExplicitTimeHasNoPlanTime() {
        val params = plan("yarın market")
        assertEquals(LocalDate.of(2026, 3, 11), params?.date)
        assertEquals(LocalTime.of(9, 0), params?.notificationTime)
        assertNull(params?.planTime)
    }

    @Test
    fun noteHasNoNotification() {
        val params = plan("not: fikir")
        assertEquals("fikir", params?.title)
        assertEquals(LifeItemKind.NOTE, params?.kind)
        assertFalse(params?.hasNotification == true)
    }

    @Test
    fun homeArrivalUsesSavedPlaceLabelAndPreferenceCoordinates() {
        val params = plan(
            rawTitle = "eve gelince süt",
            places = listOf(
                Place(id = 1, key = SavedPlaceKeys.HOME, label = "Evim"),
            ),
        )
        assertEquals("süt", params?.title)
        assertEquals(LifeItemKind.REMINDER, params?.kind)
        assertEquals(ContextTriggerType.ARRIVE, params?.contextTrigger)
        assertEquals(SavedPlaceKeys.HOME, params?.placeKey)
        assertEquals("Evim", params?.placeLabel)
        assertEquals(41.0, params?.latitude)
        assertEquals(29.0, params?.longitude)
        assertFalse(params?.hasNotification == true)
    }

    @Test
    fun placeCoordinatesWinOverPreferences() {
        val params = plan(
            rawTitle = "eve gelince süt",
            places = listOf(
                Place(
                    id = 1,
                    key = SavedPlaceKeys.HOME,
                    label = "Evim",
                    latitude = 1.5,
                    longitude = 2.5,
                ),
            ),
        )
        assertEquals(1.5, params?.latitude)
        assertEquals(2.5, params?.longitude)
    }

    @Test
    fun relativeHoursShiftFromInjectedNow() {
        val params = plan("2 saat sonra su")
        assertEquals("su", params?.title)
        assertEquals(LocalDate.of(2026, 3, 10), params?.date)
        assertEquals(LocalTime.of(12, 0), params?.notificationTime)
        assertEquals(listOf(0), params?.remindBeforeOffsets)
    }

    @Test
    fun personMentionResolvesActivePerson() {
        val params = plan(
            rawTitle = "@anne ara",
            people = listOf(
                Person(id = 4, displayName = "Anne"),
                Person(id = 9, displayName = "Anneanne", isArchived = true),
            ),
        )
        assertEquals("ara", params?.title)
        assertEquals(4L, params?.personId)
    }

    @Test
    fun explicitNotificationTimeCountsAsExplicit() {
        val params = plan(
            rawTitle = "market",
            explicitNotificationTime = LocalTime.of(18, 30),
        )
        assertEquals(LocalTime.of(18, 30), params?.notificationTime)
        assertEquals(listOf(0), params?.remindBeforeOffsets)
        assertEquals(selectedDate, params?.date)
    }

    @Test
    fun recurringWeekdaysApplyDurationTimeAndWeeklyRepeat() {
        val params = plan("Her salı ve perşembe 18.30 yüzme 45 dk")
        assertEquals("yüzme", params?.title)
        assertEquals(LocalTime.of(18, 30), params?.notificationTime)
        assertEquals(45, params?.estimatedMinutes)
        assertEquals(LocalDate.of(2026, 3, 10), params?.date)
        assertTrue(params?.isRepeating == true)
        assertEquals(RepeatType.WEEKLY, params?.repeatType)
        assertEquals(2 or 8, params?.repeatOptions?.weekDaysMask)
        assertEquals(listOf(0), params?.remindBeforeOffsets)
    }

    @Test
    fun ignoredDurationLeavesMinutesUnset() {
        val params = plan(
            rawTitle = "yüzme 45 dk",
            ignoredKinds = setOf(QuickAddCueKind.DURATION),
        )
        assertNull(params?.estimatedMinutes)
        assertTrue(params?.title?.contains("45") == true)
    }

    private fun plan(
        rawTitle: String,
        explicitNotificationTime: LocalTime? = null,
        preferences: UserPreferences = this.preferences,
        categories: List<Category> = listOf(homeCategory),
        people: List<Person> = emptyList(),
        places: List<Place> = emptyList(),
        ignoredKinds: Set<QuickAddCueKind> = emptySet(),
    ) = QuickAddTaskCalculator.plan(
        rawTitle = rawTitle,
        selectedDate = selectedDate,
        explicitNotificationTime = explicitNotificationTime,
        preferences = preferences,
        categories = categories,
        people = people,
        places = places,
        now = now,
        ignoredKinds = ignoredKinds,
    )
}
