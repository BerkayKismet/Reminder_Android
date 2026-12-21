package com.example.lifeos.notification

import android.Manifest
import android.app.PendingIntent
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.lifeos.MainActivity
import com.example.lifeos.R
import com.example.lifeos.domain.QuietHoursCalculator
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Araç / Bluetooth cihaz bağlantısında bağlam hatırlatmalarını tetikler.
 * Ana anahtar: [com.example.lifeos.domain.model.UserPreferences.locationRemindersEnabled].
 */
@Singleton
class BluetoothContextMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val taskRepository: TaskRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val alarmScheduler: TaskAlarmScheduler,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var prefsJob: Job? = null
    private var registered = false
    private val lastFiredAt = ConcurrentHashMap<String, Long>()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action != BluetoothDevice.ACTION_ACL_CONNECTED) return
            val device = intent.getParcelableExtra(
                BluetoothDevice.EXTRA_DEVICE,
                BluetoothDevice::class.java,
            ) ?: return
            val name = safeDeviceName(device) ?: return
            scope.launch { onDeviceConnected(name) }
        }
    }

    fun start() {
        if (prefsJob != null) return
        prefsJob = scope.launch {
            userPreferencesRepository.preferencesFlow
                .map { it.locationRemindersEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled) registerReceiver() else unregisterReceiver()
                }
        }
    }

    private fun registerReceiver() {
        if (registered) return
        if (!hasBluetoothConnectPermission()) return
        val filter = IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED)
        runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            registered = true
        }
    }

    private fun unregisterReceiver() {
        if (!registered) return
        runCatching { context.unregisterReceiver(receiver) }
        registered = false
    }

    private suspend fun onDeviceConnected(deviceName: String) {
        val preferences = userPreferencesRepository.preferencesFlow.first()
        if (!preferences.locationRemindersEnabled) return
        if (preferences.awayModeEnabled) return

        val now = System.currentTimeMillis()
        val deferredMillis = QuietHoursCalculator.deferIfNeeded(
            nowEpochMilli = now,
            preferences = preferences,
        )
        val deferToQuietHoursEnd = deferredMillis > (now + 1_000L)

        val matches = taskRepository.getSchedulableContextReminders()
            .filter { task ->
                task.hasContextTrigger &&
                    (task.contextTrigger == ContextTriggerType.BLUETOOTH) &&
                    !task.bluetoothName.isNullOrBlank() &&
                    task.bluetoothName.equals(deviceName, ignoreCase = true)
            }

        for (task in matches) {
            if (alarmScheduler.hasOneTimeReminder(task)) continue
            val key = "${task.id}|${deviceName.lowercase()}"
            val last = lastFiredAt[key]
            if ((last != null) && ((now - last) < DEBOUNCE_MS)) continue
            lastFiredAt[key] = now
            if (deferToQuietHoursEnd) {
                val result = alarmScheduler.scheduleAtMillis(
                    taskId = task.id,
                    taskItem = PrivateNotificationCopy.title(context, task),
                    description = PrivateNotificationCopy.contextBody(
                        context = context,
                        task = task,
                        publicBody = ContextReminderBodies.whyLine(
                            context = context,
                            task = task,
                            bluetoothName = deviceName,
                        ),
                    ),
                    triggerMillis = deferredMillis,
                    reminderIndex = TaskAlarmScheduler.CONTEXT_DEFER_REMINDER_INDEX,
                )
                alarmScheduler.recordQuietHoursResult(task, deferredMillis, result)
            } else {
                showBluetoothNotification(task, deviceName)
            }
        }
    }

    private fun showBluetoothNotification(task: Task, deviceName: String) {
        NotificationChannels.ensureTaskRemindersChannel(context)
        val taskId = task.id
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NotificationReceiver.EXTRA_TASK_ID, taskId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            TaskAlarmScheduler.bluetoothNotificationId(taskId),
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = PrivateNotificationCopy.title(context, task)
        val body = PrivateNotificationCopy.contextBody(
            context = context,
            task = task,
            publicBody = ContextReminderBodies.whyLine(
                context = context,
                task = task,
                bluetoothName = deviceName,
            ),
        )
        val notification = NotificationCompat.Builder(context, NotificationChannels.TASK_REMINDERS_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .addAction(
                0,
                context.getString(R.string.reminder_choose_time),
                NotificationReceiver.customSnoozeIntent(context, taskId),
            )
            .build()

        alarmScheduler.requestDisplay(task) {
            NotificationManagerCompat.from(context).notify(
                TaskAlarmScheduler.bluetoothNotificationId(taskId),
                notification,
            )
        }
    }

    private fun hasBluetoothConnectPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_CONNECT,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun safeDeviceName(device: BluetoothDevice): String? {
        if (!hasBluetoothConnectPermission()) return null
        return try {
            normalizeName(device.name)
        } catch (_: SecurityException) {
            null
        }
    }

    companion object {
        private const val DEBOUNCE_MS = 30L * 60L * 1000L

        fun normalizeName(raw: String?): String? =
            raw?.trim()?.takeIf { it.isNotEmpty() }
    }
}
