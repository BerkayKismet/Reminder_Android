package com.example.lifeos.ui.location

import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.notification.GeofenceReminderScheduler
import javax.inject.Inject
import kotlinx.coroutines.flow.first

class ContextReminderSync @Inject constructor(
    private val taskRepository: TaskRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val geofenceReminderScheduler: GeofenceReminderScheduler,
) {
    suspend fun sync() {
        val preferences = userPreferencesRepository.preferencesFlow.first()
        geofenceReminderScheduler.sync(
            reminders = taskRepository.getSchedulableContextReminders(),
            locationRemindersEnabled = preferences.locationRemindersEnabled,
        )
    }
}
