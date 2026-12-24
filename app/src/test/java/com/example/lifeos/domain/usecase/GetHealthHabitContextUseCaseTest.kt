package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.health.HealthConnectGateway
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.model.CalendarConflictPolicy
import com.example.lifeos.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class GetHealthHabitContextUseCaseTest {

    @Test
    fun disabledSkipsGatewayRead() = runBlocking {
        val gateway = CountingGateway()
        val prefs = FakePrefs(UserPreferences(healthConnectEnabled = false))
        val useCase = GetHealthHabitContextUseCase(prefs, gateway)

        val context = useCase(LocalDate.of(2026, 3, 10))

        assertFalse(context.enabled)
        assertNull(context.stepsToday)
        assertEquals(0, gateway.readCalls)
    }

    @Test
    fun enabledReadsSteps() = runBlocking {
        val gateway = CountingGateway(steps = 4321)
        val prefs = FakePrefs(UserPreferences(healthConnectEnabled = true))
        val useCase = GetHealthHabitContextUseCase(prefs, gateway)

        val context = useCase(LocalDate.of(2026, 3, 10))

        assertTrue(context.enabled)
        assertEquals(4321L, context.stepsToday)
        assertEquals(1, gateway.readCalls)
    }

    private class CountingGateway(
        private val steps: Long? = 100,
        private val available: Boolean = true,
        private val permitted: Boolean = true,
    ) : HealthConnectGateway {
        var readCalls = 0
            private set

        override fun isAvailable(): Boolean = available
        override suspend fun hasReadPermission(): Boolean = permitted
        override suspend fun readSteps(date: LocalDate): Long? {
            readCalls++
            return steps
        }
    }

    private class FakePrefs(
        initial: UserPreferences,
    ) : UserPreferencesRepository {
        private val state = MutableStateFlow(initial)
        override val preferencesFlow: Flow<UserPreferences> = state

        override suspend fun setWorkWindows(
            day: com.example.lifeos.domain.WorkDay,
            windows: List<com.example.lifeos.domain.WorkWindow>?,
        ) = Unit
        override suspend fun setThemeMode(mode: ThemeMode) = Unit
        override suspend fun setUseDynamicColor(enabled: Boolean) = Unit
        override suspend fun setDefaultNotificationTime(time: LocalTime) = Unit
        override suspend fun setDefaultRemindBeforeMinutes(minutes: Int) = Unit
        override suspend fun setDefaultCategoryId(categoryId: Long?) = Unit
        override suspend fun setSnoozeMinutes(minutes: Int) = Unit
        override suspend fun setAppLockEnabled(enabled: Boolean) = Unit
        override suspend fun setQuietHoursEnabled(enabled: Boolean) = Unit
        override suspend fun setQuietHoursStart(time: LocalTime, weekend: Boolean) = Unit
        override suspend fun setQuietHoursEnd(time: LocalTime, weekend: Boolean) = Unit
        override suspend fun setDailyDigestEnabled(enabled: Boolean) = Unit
        override suspend fun setDailyDigestTime(time: LocalTime) = Unit
        override suspend fun setDailyDigestCategorySelected(categoryId: Long, selected: Boolean) = Unit
        override suspend fun setLocationRemindersEnabled(enabled: Boolean) = Unit
        override suspend fun setAwayModeEnabled(enabled: Boolean) = Unit
        override suspend fun setAwayReturnDate(date: java.time.LocalDate?) = Unit
        override suspend fun setSyncOptInEnabled(enabled: Boolean) = Unit
        override suspend fun setSyncCarrier(
            carrier: com.example.lifeos.domain.model.SyncCarrier,
        ) = Unit
        override suspend fun setSyncFolderUri(uri: String?) = Unit
        override suspend fun setVersionedBackupFolderUri(uri: String?) = Unit
        override suspend fun setWebDavUrl(url: String?) = Unit
        override suspend fun setWebDavUsername(username: String?) = Unit
        override suspend fun setLastG1SyncAtEpochMillis(epochMillis: Long?) = Unit
        override suspend fun setLastSyncErrorAtEpochMillis(epochMillis: Long?) = Unit
        override suspend fun setAutoSyncInterval(
            interval: com.example.lifeos.domain.model.AutoSyncInterval,
        ) = Unit
        override suspend fun setHomeLocation(latitude: Double, longitude: Double) = Unit
        override suspend fun clearHomeLocation() = Unit
        override suspend fun setWorkLocation(latitude: Double, longitude: Double) = Unit
        override suspend fun clearWorkLocation() = Unit
        override suspend fun setCalendarSyncEnabled(enabled: Boolean) = Unit
        override suspend fun setCalendarConflictPolicy(policy: CalendarConflictPolicy) = Unit
        override suspend fun setCalendarSources(readIds: Set<Long>, writeId: Long?) = Unit
        override suspend fun setCalendarLastSyncAt(epochMillis: Long?) = Unit
        override suspend fun setHealthConnectEnabled(enabled: Boolean) {
            state.value = state.value.copy(healthConnectEnabled = enabled)
        }
        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit
        override suspend fun setMoreFavorites(tools: List<com.example.lifeos.domain.model.MoreTool>) = Unit
        override suspend fun setTodaySectionOrder(sections: List<com.example.lifeos.domain.model.TodaySection>) = Unit
        override suspend fun setLastBackupAtEpochMillis(epochMillis: Long?) = Unit
        override suspend fun setBackupReminderMutedUntilEpochMillis(epochMillis: Long?) = Unit
        override suspend fun setEveningWindDownDismissedEpochDay(epochDay: Long?) = Unit
    }
}
