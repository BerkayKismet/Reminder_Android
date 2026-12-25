package com.example.lifeos.notification

import android.annotation.SuppressLint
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
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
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
    private val contextDelivery: ContextReminderDelivery,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val connectivityManager =
        context.getSystemService(ConnectivityManager::class.java)

    private var prefsJob: Job? = null
    private var registered = false
    private val existingNetworks = mutableSetOf<Network>()
    private val connectedSsids = mutableMapOf<Network, String>()

    private val networkCallback = object : ConnectivityManager.NetworkCallback(
        ConnectivityManager.NetworkCallback.FLAG_INCLUDE_LOCATION_INFO,
    ) {

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities,
        ) {
            maybeHandleCapabilities(network, networkCapabilities)
        }

        override fun onLost(network: Network) {
            forgetNetwork(network)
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

    @Synchronized
    @Suppress("DEPRECATION")
    private fun registerCallback() {
        if (registered || (connectivityManager == null)) return
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        val _ = runCatching {
            // Connections already present at startup are not new connection events.
            existingNetworks.clear()
            existingNetworks.addAll(connectivityManager.allNetworks)
            connectivityManager.registerNetworkCallback(request, networkCallback)
            registered = true
        }
    }

    @Synchronized
    private fun unregisterCallback() {
        if (!registered || (connectivityManager == null)) return
        val _ = runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
        registered = false
        existingNetworks.clear()
        connectedSsids.clear()
    }

    @Synchronized
    private fun forgetNetwork(network: Network) {
        existingNetworks.remove(network)
        connectedSsids.remove(network)
    }

    @Synchronized
    private fun maybeHandleCapabilities(network: Network, capabilities: NetworkCapabilities) {
        if (!registered || network in existingNetworks ||
            !capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        ) return
        val ssid = normalizeSsid(extractSsid(capabilities)) ?: return
        if (ssid.equals(UNKNOWN_SSID, ignoreCase = true)) return
        val alreadyConnected = connectedSsids.values.any { it.equals(ssid, ignoreCase = true) }
        connectedSsids[network] = ssid
        if (alreadyConnected) return
        val eventMillis = System.currentTimeMillis()
        scope.launch { onSsidConnected(ssid, eventMillis) }
    }

    private suspend fun onSsidConnected(ssid: String, eventMillis: Long) {
        val matches = taskRepository.getSchedulableContextReminders()
            .filter { task ->
                task.hasContextTrigger &&
                    (task.contextTrigger == ContextTriggerType.WIFI) &&
                    !task.wifiSsid.isNullOrBlank() &&
                    task.wifiSsid.equals(ssid, ignoreCase = true)
            }

        for (task in matches) {
            val body = PrivateNotificationCopy.contextBody(
                context,
                task,
                ContextReminderBodies.whyLine(context, task, wifiSsid = ssid),
            )
            contextDelivery.deliver(task, eventMillis) {
                showWifiNotification(task, body)
            }
        }
    }

    // requestDisplay izni denetler ve SecurityException yakalar.
    @SuppressLint("MissingPermission")
    private fun showWifiNotification(task: Task, body: String): Boolean {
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

        return alarmScheduler.requestDisplay(task) {
            NotificationManagerCompat.from(context).notify(
                TaskAlarmScheduler.wifiNotificationId(taskId),
                notification,
            )
        }
    }

    companion object {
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
