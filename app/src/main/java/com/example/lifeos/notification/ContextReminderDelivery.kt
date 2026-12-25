package com.example.lifeos.notification

import com.example.lifeos.domain.ContextReminderRules
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.UserPreferencesRepository
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class ContextReminderDelivery @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val alarmScheduler: TaskAlarmScheduler,
    private val reminderStore: TaskReminderStore,
) {
    private val lock = Mutex()

    suspend fun deliver(
        task: Task,
        eventMillis: Long,
        show: () -> Boolean,
    ) = lock.withLock {
        if (alarmScheduler.hasOneTimeReminder(task)) return@withLock

        val preferences = preferencesRepository.preferencesFlow.first()
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val lastDelivery = reminderStore.lastContextDelivery(task)
        if (!ContextReminderRules.allows(task, preferences, eventMillis, now, zone, lastDelivery)) {
            return@withLock
        }

        if (show()) reminderStore.recordContextDelivery(task, System.currentTimeMillis())
    }
}
