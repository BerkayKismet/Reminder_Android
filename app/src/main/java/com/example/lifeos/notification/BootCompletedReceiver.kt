package com.example.lifeos.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.lifeos.data.sync.G1AutoSyncScheduler
import com.example.lifeos.data.sync.SyncSecretsStore
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.widget.TodayTasksWidget
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import javax.inject.Inject

@AndroidEntryPoint
class BootCompletedReceiver : BroadcastReceiver() {

    @Inject
    lateinit var repository: TaskRepository

    @Inject
    lateinit var alarmScheduler: TaskAlarmScheduler

    @Inject
    lateinit var geofenceReminderScheduler: GeofenceReminderScheduler

    @Inject
    lateinit var dailyDigestScheduler: DailyDigestScheduler

    @Inject
    lateinit var autoSyncScheduler: G1AutoSyncScheduler

    @Inject
    lateinit var syncSecretsStore: SyncSecretsStore

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (!shouldReschedule(intent.action)) return

        goAsyncWithCoroutine {
            // A fixed-zone item can still be in the future after its stored date locally.
            val tasks = repository.getSchedulableTasks(LocalDate.now().minusDays(2))
            if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
                alarmScheduler.cancelLegacyAlarms(tasks.map { it.id })
            }
            alarmScheduler.rescheduleTasks(tasks)
            alarmScheduler.restoreOneTimeReminders(repository)
            val preferences = userPreferencesRepository.preferencesFlow.first()
            val contextReminders = repository.getSchedulableContextReminders()
            alarmScheduler.rescheduleLocationFallbacks(contextReminders)
            geofenceReminderScheduler.sync(
                reminders = contextReminders,
                locationRemindersEnabled = preferences.locationRemindersEnabled,
            )
            dailyDigestScheduler.sync(preferences)
            autoSyncScheduler.sync(preferences, syncSecretsStore.hasPassphrase())
            TodayTasksWidget.refreshAll(context.applicationContext)
        }
    }

    private fun shouldReschedule(action: String?): Boolean {
        return (action == Intent.ACTION_BOOT_COMPLETED) ||
            (action == Intent.ACTION_TIME_CHANGED) ||
            (action == Intent.ACTION_TIMEZONE_CHANGED) ||
            (action == Intent.ACTION_MY_PACKAGE_REPLACED)
    }
}
