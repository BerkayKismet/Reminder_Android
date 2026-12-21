package com.example.lifeos.notification

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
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
 * Wi‑Fi SSID bağlantısında bağlam hatırlatmalarını tetikler.
 * Ana anahtar: [com.example.lifeos.domain.model.UserPreferences.locationRemindersEnabled].
 */
@Singleton
class WifiContextMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val taskRepository: TaskRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val alarmScheduler: TaskAlarmScheduler,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val connectivityManager =
        context.getSystemService(ConnectivityManager::class.java)

    private var prefsJob: Job? = null
    private var registered = false
    private var lastSeenSsid: String? = null

    /** taskId|ssid → son tetik epoch ms (bellek içi debounce). */
    private val lastFiredAt = ConcurrentHashMap<String, Long>()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            maybeHandleNetwork(network)
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities,
        ) {
            maybeHandleCapabilities(networkCapabilities)
        }

        override fun onLost(network: Network) {
            lastSeenSsid = null
        }
    }

    fun start() {
        if (prefsJob != null) return
        prefsJob = scope.launch {
            userPreferencesRepository.preferencesFlow
                .map { it.locationRemindersEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled) {
                        registerCallback()
                    } else {
                        unregisterCallback()
                    }
                }
        }
    }

    private fun registerCallback() {
        if (registered || (connectivityManager == null)) return
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        runCatching {
            connectivityManager.registerNetworkCallback(request, networkCallback)
            registered = true
        }
    }

    private fun unregisterCallback() {
        if (!registered || (connectivityManager == null)) return
        runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
        registered = false
        lastSeenSsid = null
    }

    private fun maybeHandleNetwork(network: Network) {
        val caps = connectivityManager?.getNetworkCapabilities(network) ?: return
        maybeHandleCapabilities(caps)
    }

    private fun maybeHandleCapabilities(capabilities: NetworkCapabilities) {
        if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return
        val ssid = normalizeSsid(extractSsid(capabilities)) ?: return
        if (ssid.equals(UNKNOWN_SSID, ignoreCase = true)) return
        if (ssid.equals(lastSeenSsid, ignoreCase = true)) return
        lastSeenSsid = ssid
        scope.launch { onSsidConnected(ssid) }
    }

    private suspend fun onSsidConnected(ssid: String) {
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
                    (task.contextTrigger == ContextTriggerType.WIFI) &&
                    !task.wifiSsid.isNullOrBlank() &&
                    task.wifiSsid.equals(ssid, ignoreCase = true)
            }

        for (task in matches) {
            if (alarmScheduler.hasOneTimeReminder(task)) continue
            val key = "${task.id}|${ssid.lowercase()}"
            val last = lastFiredAt[key]
            if ((last != null) && ((now - last) < DEBOUNCE_MS)) continue
            lastFiredAt[key] = now
            if (deferToQuietHoursEnd) {
                // Do not sleep through quiet hours; fire via AlarmManager at window end.
                val result = alarmScheduler.scheduleAtMillis(
                    taskId = task.id,
                    taskItem = PrivateNotificationCopy.title(context, task),
                    description = PrivateNotificationCopy.contextBody(
                        context = context,
                        task = task,
                        publicBody = ContextReminderBodies.whyLine(
                            context = context,
                            task = task,
                            wifiSsid = ssid,
                        ),
                    ),
                    triggerMillis = deferredMillis,
                    reminderIndex = TaskAlarmScheduler.CONTEXT_DEFER_REMINDER_INDEX,
                )
                alarmScheduler.recordQuietHoursResult(task, deferredMillis, result)
            } else {
                showWifiNotification(task, ssid)
            }
        }
    }

    private fun showWifiNotification(task: Task, ssid: String) {
        NotificationChannels.ensureTaskRemindersChannel(context)
        val taskId = task.id
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NotificationReceiver.EXTRA_TASK_ID, taskId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            TaskAlarmScheduler.wifiNotificationId(taskId),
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
                wifiSsid = ssid,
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
                TaskAlarmScheduler.wifiNotificationId(taskId),
                notification,
            )
        }
    }

    companion object {
        private const val DEBOUNCE_MS = 30L * 60L * 1000L
        private const val UNKNOWN_SSID = "<unknown ssid>"

        fun normalizeSsid(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            return raw.trim().trim('"').takeIf { it.isNotEmpty() }
        }

        fun extractSsid(capabilities: NetworkCapabilities): String? {
            val info = capabilities.transportInfo as? WifiInfo
            return info?.ssid
        }
    }
}
