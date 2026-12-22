package com.example.lifeos.ui.location

import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.notification.GeofenceReminderScheduler
import com.example.lifeos.notification.TaskAlarmScheduler
import javax.inject.Inject
import kotlinx.coroutines.flow.first

class ContextReminderSync @Inject constructor(
    private val taskRepository: TaskRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val geofenceReminderScheduler: GeofenceReminderScheduler,
    private val alarmScheduler: TaskAlarmScheduler,
) {
    suspend fun sync() {
        val preferences = userPreferencesRepository.preferencesFlow.first()
        val reminders = taskRepository.getSchedulableContextReminders()
        alarmScheduler.rescheduleLocationFallbacks(reminders)
        geofenceReminderScheduler.sync(
            reminders = reminders,
            locationRemindersEnabled = preferences.locationRemindersEnabled,
        )
    }
}
