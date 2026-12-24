package com.example.lifeos.domain.device

import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.SyncCarrier
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceReadinessPlannerTest {
    private val zone = ZoneId.of("Europe/Istanbul")
    private val today = LocalDate.of(2026, 12, 24)
    private val now = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    private fun task(
        id: Long,
        date: LocalDate? = today.plusDays(1),
        trigger: ContextTriggerType = ContextTriggerType.NONE,
        isCompleted: Boolean = false,
    ) = Task(
        id = id,
        categoryId = 1,
        title = "İş $id",
        date = date,
        notificationTime = LocalTime.of(9, 0),
        kind = LifeItemKind.REMINDER,
        contextTrigger = trigger,
        isCompleted = isCompleted,
    )

    private val granted = DeviceAccessSnapshot(
        notificationsAllowed = true,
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

    private fun plan(
        tasks: List<Task>,
        preferences: UserPreferences = UserPreferences(locationRemindersEnabled = true),
        access: DeviceAccessSnapshot = granted,
    ) = DeviceReadinessPlanner.plan(tasks, preferences, access, now, zone)

    @Test
    fun `future alarms are listed once and past or completed ones are skipped`() {
        val later = task(1, today.plusDays(3))
        val sooner = task(2)

        val report = plan(listOf(later, sooner, sooner, task(3, today.minusDays(1)), task(4, isCompleted = true)))

        assertEquals(listOf(2L, 1L), report.alarms.map { it.task.id })
        assertTrue(report.isComplete)
    }

    @Test
    fun `missing notification access keeps alarms visible as blocked`() {
        val report = plan(
            listOf(task(1)),
            access = granted.copy(notificationsAllowed = false, exactAlarmsAllowed = false),
        )

        assertEquals(
            listOf(MissingAccess(DeviceAccess.NOTIFICATIONS, 1), MissingAccess(DeviceAccess.EXACT_ALARM, 1)),
            report.missingAccess,
        )
        assertEquals(1, report.alarms.size)
        assertFalse(report.alarmsAllowed)
    }

    @Test
    fun `context permissions are reported only for records that need them`() {
        val tasks = listOf(
            task(1, trigger = ContextTriggerType.ARRIVE),
            task(2, trigger = ContextTriggerType.BLUETOOTH),
        )

        val report = plan(
            tasks,
            preferences = UserPreferences(),
            access = granted.copy(backgroundLocationAllowed = false, bluetoothAllowed = false),
        )

        assertEquals(
            listOf(MissingAccess(DeviceAccess.LOCATION, 1), MissingAccess(DeviceAccess.BLUETOOTH, 1)),
            report.missingAccess,
        )
        assertEquals(2, report.contextRemindersOffCount)
        assertTrue(plan(emptyList(), access = granted.copy(bluetoothAllowed = false)).isComplete)
    }

    @Test
    fun `disabled integrations are not reported`() {
        val access = granted.copy(calendarAllowed = false, healthAllowed = false, syncFolderUsable = false)
        val disabled = UserPreferences(syncFolderUri = "content://sync")

        assertTrue(plan(emptyList(), disabled, access).isComplete)

        val enabled = disabled.copy(calendarSyncEnabled = true, healthConnectEnabled = true, syncOptInEnabled = true)
        val report = plan(emptyList(), enabled, access)
        assertEquals(listOf(DeviceAccess.CALENDAR, DeviceAccess.HEALTH), report.missingAccess.map { it.access })
        assertEquals(listOf(ReconnectTarget.SYNC_FOLDER), report.reconnect)
    }

    @Test
    fun `lost folder and webdav password are listed for reconnection`() {
        val report = plan(
            emptyList(),
            UserPreferences(
                versionedBackupFolderUri = "content://backup",
                syncOptInEnabled = true,
                syncCarrier = SyncCarrier.WEBDAV,
                webDavUrl = "https://example.invalid/",
            ),
            granted.copy(versionedFolderUsable = false, hasWebDavPassword = false),
        )

        assertEquals(
            listOf(ReconnectTarget.VERSIONED_FOLDER, ReconnectTarget.WEBDAV_PASSWORD),
            report.reconnect,
        )
    }
}
