package com.example.lifeos.notification

import com.example.lifeos.domain.ContextReminderRules
import com.example.lifeos.domain.QuietHoursCalculator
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
        title: String,
        body: String,
        show: () -> Boolean,
    ) = lock.withLock {
        if (alarmScheduler.hasOneTimeReminder(task)) return@withLock

        val preferences = preferencesRepository.preferencesFlow.first()
        val now = System.currentTimeMillis()
        val deliveryMillis = QuietHoursCalculator.deferIfNeeded(now, preferences)
        val zone = ZoneId.systemDefault()
        val lastDelivery = reminderStore.lastContextDelivery(task)
        if (!ContextReminderRules.allows(task, preferences, eventMillis, now, zone, lastDelivery)) {
            return@withLock
        }

        if (deliveryMillis > now) {
            if (!ContextReminderRules.allows(task, preferences, eventMillis, deliveryMillis, zone, lastDelivery)) {
                return@withLock
            }
            val result = alarmScheduler.scheduleAtMillis(
                taskId = task.id,
                taskItem = title,
                description = body,
                triggerMillis = deliveryMillis,
                reminderIndex = TaskAlarmScheduler.CONTEXT_DEFER_REMINDER_INDEX,
                contextEventMillis = eventMillis,
            )
            alarmScheduler.recordQuietHoursResult(task, deliveryMillis, result)
            if (result != AlarmScheduleResult.SkippedPastTime) return@withLock
        }
        if (show()) reminderStore.recordContextDelivery(task, System.currentTimeMillis())
    }
}
