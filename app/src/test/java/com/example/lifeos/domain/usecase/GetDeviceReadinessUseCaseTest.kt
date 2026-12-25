package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.FakeUserPreferencesRepository
import com.example.lifeos.domain.device.DeviceAccess
import com.example.lifeos.domain.device.DeviceAccessSnapshot
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.DeviceReadinessRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class GetDeviceReadinessUseCaseTest {
    @Test
    fun reportsMissingNotificationAccessForSchedulableTasks() = runBlocking {
        val tasks = FakeTaskRepository().apply {
            // Use case sistem saatini okur; uzak tarih testi zamandan bağımsız tutar.
            tasks += Task(id = 1, title = "İlaç", categoryId = 1, date = LocalDate.of(2999, 1, 1))
        }
        val device = object : DeviceReadinessRepository {
            override val checkPending = flowOf(false)
            override fun setCheckPending(pending: Boolean) = Unit
            override suspend fun accessSnapshot(preferences: UserPreferences) = DeviceAccessSnapshot(
                notificationsAllowed = false,
                exactAlarmsAllowed = true,
                foregroundLocationAllowed = true,
                backgroundLocationAllowed = true,
                bluetoothAllowed = true,
                calendarAllowed = true,
                healthAllowed = true,
                syncFolderUsable = true,
                versionedFolderUsable = true,
                hasWebDavPassword = true,
            )
        }

        val report = GetDeviceReadinessUseCase(tasks, FakeUserPreferencesRepository(UserPreferences()), device)()

        val missing = report.missingAccess.single()
        assertEquals(DeviceAccess.NOTIFICATIONS, missing.access)
        assertEquals(1, missing.recordCount)
    }
}
