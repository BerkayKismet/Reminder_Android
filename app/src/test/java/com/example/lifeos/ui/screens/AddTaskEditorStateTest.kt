package com.example.lifeos.ui.screens

import com.example.lifeos.domain.model.ContextReminderPolicy
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.PlaceKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.model.Task
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AddTaskEditorStateTest {

    @Test
    fun draftAndFormKeepPlanTimeWhenNotificationIsDisabled() {
        val state = AddTaskEditorState().apply {
            taskItem = "Toplantı"
            selectedCategoryId = 1L
            taskDate = LocalDate.of(2026, 12, 10)
            planTime = LocalTime.of(14, 0)
            notificationTime = LocalTime.of(13, 30)
            hasNotification = false
        }
        val restored = AddTaskEditorState()
        restored.applyDraft(state.toDraftSnapshot(editingTaskId = null))

        val form = requireNotNull(
            restored.buildFormOrNull(emptyList(), UserPreferences(), editingTask = null),
        )
        assertEquals(LocalTime.of(14, 0), form.planTime)
        assertEquals(LocalTime.of(13, 30), form.notificationTime)
        assertFalse(form.hasNotification)
    }

    @Test
    fun zoneSurvivesDraftAndCanBeClearedOrExcludedForAllDayEvent() {
        val state = AddTaskEditorState().apply {
            itemKind = LifeItemKind.EVENT
            taskItem = "Meeting"
            selectedCategoryId = 1
            taskDate = LocalDate.of(2026, 12, 10)
            scheduleZoneId = "America/New_York"
        }
        val restored = AddTaskEditorState().apply {
            applyDraft(state.toDraftSnapshot(editingTaskId = null))
        }
        fun savedZone() = requireNotNull(
            restored.buildFormOrNull(emptyList(), UserPreferences(), editingTask = null),
        ).scheduleZoneId

        assertEquals("America/New_York", savedZone())
        restored.allDayEventDays = 1
        assertNull(savedZone())
        restored.allDayEventDays = null
        restored.scheduleZoneId = null
        assertNull(savedZone())
    }

    private val homePlace = Place(
        id = 1,
        key = SavedPlaceKeys.HOME,
        label = "Ev",
        kind = PlaceKind.HOME,
        latitude = 41.0,
        longitude = 29.0,
    )

    @Test
    fun canSave_requiresTitleAndCategory() {
        val state = AddTaskEditorState()
        state.taskItem = ""
        state.selectedCategoryId = 1L

        assertFalse(state.canSave(places = emptyList(), preferences = UserPreferences()))

        state.taskItem = "Task"
        state.selectedCategoryId = null
        assertFalse(state.canSave(places = emptyList(), preferences = UserPreferences()))

        state.selectedCategoryId = 1L
        assertTrue(state.canSave(places = emptyList(), preferences = UserPreferences()))
    }

    @Test
    fun canSave_wifiReminderRequiresSsid() {
        val state = reminderState(ContextTriggerType.WIFI)
        state.wifiSsid = "  "

        assertFalse(state.canSave(places = emptyList(), preferences = UserPreferences()))

        state.wifiSsid = "HomeNet"
        assertTrue(state.canSave(places = emptyList(), preferences = UserPreferences()))
    }

    @Test
    fun canSave_bluetoothReminderRequiresName() {
        val state = reminderState(ContextTriggerType.BLUETOOTH)
        state.bluetoothName = ""

        assertFalse(state.canSave(places = emptyList(), preferences = UserPreferences()))

        state.bluetoothName = "Car"
        assertTrue(state.canSave(places = emptyList(), preferences = UserPreferences()))
    }

    @Test
    fun canSave_locationReminderNeedsCoordinatesOrPrefs() {
        val state = reminderState(ContextTriggerType.ARRIVE)
        state.placeKey = SavedPlaceKeys.HOME

        assertFalse(
            state.canSave(
                places = listOf(homePlace.copy(latitude = null, longitude = null)),
                preferences = UserPreferences(),
            ),
        )

        assertTrue(
            state.canSave(
                places = listOf(homePlace),
                preferences = UserPreferences(),
            ),
        )

        assertTrue(
            state.canSave(
                places = emptyList(),
                preferences = UserPreferences(homeLatitude = 40.0, homeLongitude = 28.0),
            ),
        )
    }

    @Test
    fun buildFormOrNull_returnsNullWithoutTitleOrCategory() {
        val state = AddTaskEditorState()
        state.taskItem = "Hello"
        state.selectedCategoryId = null

        assertNull(state.buildFormOrNull(emptyList(), UserPreferences(), editingTask = null))

        state.selectedCategoryId = 1L
        state.taskItem = "  "
        assertNull(state.buildFormOrNull(emptyList(), UserPreferences(), editingTask = null))
    }

    @Test
    fun locationFallbackCanBeSavedWithoutConfiguredCoordinatesAndSurvivesDraft() {
        val editor = reminderState(ContextTriggerType.ARRIVE)
        val preferences = UserPreferences()
        val fallback = LocalDateTime.of(2026, 12, 22, 18, 0)
        assertNull(editor.buildFormOrNull(emptyList(), preferences, editingTask = null))
        editor.contextReminderPolicy = ContextReminderPolicy(locationFallbackAt = fallback)
        val restored = AddTaskEditorState().apply {
            applyDraft(editor.toDraftSnapshot(editingTaskId = null))
        }
        val form = requireNotNull(restored.buildFormOrNull(emptyList(), preferences, editingTask = null))
        assertEquals(fallback, form.contextReminderPolicy.locationFallbackAt)
        assertFalse(form.hasNotification)
        restored.contextReminderPolicy = ContextReminderPolicy()
        assertNull(restored.buildFormOrNull(emptyList(), preferences, editingTask = null))
    }

    @Test
    fun contextPolicySurvivesDraftAndReachesTheSaveForm() {
        val policy = ContextReminderPolicy(
            days = DayOfWeek.entries.take(5).toSet(),
            start = LocalTime.of(18, 0),
            end = LocalTime.of(22, 0),
            cooldownMinutes = 45,
        )
        val editor = reminderState(ContextTriggerType.WIFI).apply {
            wifiSsid = "Home"
            contextReminderPolicy = policy
        }
        val restored = AddTaskEditorState().apply {
            applyDraft(editor.toDraftSnapshot(editingTaskId = null))
        }

        val form = requireNotNull(restored.buildFormOrNull(emptyList(), UserPreferences(), editingTask = null))
        assertEquals(ContextTriggerType.WIFI, form.contextTrigger)
        assertEquals(policy, form.contextReminderPolicy)
    }

    @Test
    fun buildFormOrNull_disablesNotificationForContextReminder() {
        val state = reminderState(ContextTriggerType.WIFI)
        state.wifiSsid = "Office"
        state.hasNotification = true
        state.isRepeating = true
        state.repeatType = RepeatType.DAILY

        val form = state.buildFormOrNull(emptyList(), UserPreferences(), editingTask = null)

        assertNotNull(form)
        assertFalse(form!!.hasNotification)
        assertFalse(form.isRepeating)
        assertEquals(RepeatType.NONE, form.repeatType)
        assertEquals("Office", form.wifiSsid)
        assertEquals(ContextTriggerType.WIFI, form.contextTrigger)
    }

    @Test
    fun buildFormOrNull_includesPendingSubtaskTitle() {
        val state = AddTaskEditorState()
        state.taskItem = "Shop"
        state.selectedCategoryId = 1L
        state.newSubtaskTitle = "  bread  "

        val form = state.buildFormOrNull(emptyList(), UserPreferences(), editingTask = null)

        assertEquals(listOf("bread"), form!!.subtasks.map { it.title })
    }

    @Test
    fun taskAndEventCanSelectAndClearSavedPlaceWithoutCoordinates() {
        val place = Place(key = "work", label = "Ofis")
        val state = AddTaskEditorState().apply {
            taskItem = "Evrak"
            selectedCategoryId = 1L
        }
        for (kind in listOf(LifeItemKind.TASK, LifeItemKind.EVENT)) {
            state.itemKind = kind
            state.taskDate = LocalDate.of(2026, 12, 22)
            state.placeKey = place.key

            val form = state.buildFormOrNull(listOf(place), UserPreferences(), editingTask = null)!!
            assertEquals(place.key, form.placeKey)
            assertEquals(place.label, form.placeLabel)
            assertEquals(ContextTriggerType.NONE, form.contextTrigger)
            assertNull(form.latitude)

            state.placeKey = null
            assertNull(state.buildFormOrNull(listOf(place), UserPreferences(), editingTask = null)!!.placeKey)
        }
    }

    @Test
    fun buildFormOrNull_resolvesHomePlaceFromPreferences() {
        val state = reminderState(ContextTriggerType.ARRIVE)
        state.placeKey = SavedPlaceKeys.HOME
        val preferences = UserPreferences(homeLatitude = 41.1, homeLongitude = 29.1)

        val form = state.buildFormOrNull(places = emptyList(), preferences = preferences, editingTask = null)

        assertEquals(SavedPlaceKeys.HOME, form!!.placeKey)
        assertEquals(41.1, form.latitude)
        assertEquals(29.1, form.longitude)
    }

    @Test
    fun changingTitlePreservesRepeatAndLinksFromExistingTask() {
        val date = LocalDate.of(2026, 12, 13)
        val task = Task(
            id = 10L,
            title = "Old title",
            date = date,
            categoryId = 1L,
            isRepeating = true,
            repeatType = RepeatType.CUSTOM,
            repeatInterval = 4,
            personId = 2L,
            projectId = 3L,
            blockedByTaskId = 4L,
            additionalPrerequisiteIds = listOf(6L, 8L),
        )
        val state = createAddTaskEditorState(
            editingTask = task,
            preferredKind = LifeItemKind.TASK,
            defaultNotificationTime = LocalTime.of(9, 0),
            defaultRemindBeforeMinutes = 0,
            defaultCategoryId = null,
            categories = emptyList(),
            initialDate = date,
        )
        state.taskItem = "New title"

        val form = checkNotNull(state.buildFormOrNull(emptyList(), UserPreferences(), task))

        assertEquals("New title", form.title)
        assertTrue(form.isRepeating)
        assertEquals(RepeatType.CUSTOM, form.repeatType)
        assertEquals(4, form.repeatInterval)
        assertEquals(2L, form.personId)
        assertEquals(3L, form.projectId)
        assertEquals(4L, form.blockedByTaskId)
        assertEquals(listOf(6L, 8L), form.additionalPrerequisiteIds)
    }

    private fun reminderState(trigger: ContextTriggerType): AddTaskEditorState {
        val state = AddTaskEditorState()
        state.itemKind = LifeItemKind.REMINDER
        state.taskItem = "Reminder"
        state.selectedCategoryId = 1L
        state.contextTrigger = trigger
        return state
    }
}
