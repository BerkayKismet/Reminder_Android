package com.example.lifeos.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class TaskAlarmSchedulerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val scheduler = TaskAlarmScheduler(context, TaskReminderStore(context))

    private fun task(id: Long, offsets: List<Int>) = Task(
        id = id,
        title = "Görev $id",
        date = LocalDate.of(2099, 1, 5),
        createdAt = 1L,
        remindBeforeOffsets = offsets,
        categoryId = 1L,
    )

    @Suppress("DEPRECATION") // Robolectric alarmın PendingIntent'ini yalnız bu alandan verir.
    private fun scheduledTaskIds() = shadowOf(alarmManager).scheduledAlarms.map {
        shadowOf(it.operation).savedIntent.getLongExtra(NotificationReceiver.EXTRA_TASK_ID, 0L)
    }.sorted()

    @Test
    fun requestCodes_areUniqueAcrossTasksAndSlots() {
        val codes = (1L..500L).flatMap { id ->
            (0..TaskAlarmScheduler.LOCATION_FALLBACK_REMINDER_INDEX).map {
                TaskAlarmScheduler.requestCodeFor(id, it)
            }
        }

        assertEquals(codes.size, codes.toSet().size)
        assertTrue(codes.all { it >= 0 })
    }

    @Test
    fun secondReminder_doesNotReplaceAnotherTasksAlarm() {
        // Eski kimlik hesabında 1. görevin ikinci hatırlatması 63. görevin alarmıyla aynıydı.
        scheduler.scheduleNotification(task(63L, listOf(0)))
        scheduler.scheduleNotification(task(1L, listOf(0, 5)))

        assertEquals(listOf(1L, 1L, 63L), scheduledTaskIds())

        scheduler.cancelNotification(1L)

        assertEquals(listOf(63L), scheduledTaskIds())
    }

    @Test
    fun cancelLegacyAlarms_keepsNewAlarms() {
        val legacyIntent = Intent(context, NotificationReceiver::class.java)
            .setAction(NotificationReceiver.ACTION_SHOW)
            .putExtra(NotificationReceiver.EXTRA_TASK_ID, 7L)
        val legacy = PendingIntent.getBroadcast(context, 7, legacyIntent, PendingIntent.FLAG_IMMUTABLE)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, 4_070_000_000_000L, legacy)
        scheduler.scheduleNotification(task(7L, listOf(0)))
        assertEquals(listOf(7L, 7L), scheduledTaskIds())

        scheduler.cancelLegacyAlarms(listOf(7L))

        assertEquals(listOf(7L), scheduledTaskIds())
    }
}
