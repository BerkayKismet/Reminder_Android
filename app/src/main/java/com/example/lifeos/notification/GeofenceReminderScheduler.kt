package com.example.lifeos.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.Task
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeofenceReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val client = LocationServices.getGeofencingClient(context)
    /** Process-local set of last synced geofence task ids (orphan cancel). */
    private val registeredIds = mutableSetOf<Long>()

    fun sync(reminders: List<Task>, locationRemindersEnabled: Boolean) {
        val nextIds = reminders.asSequence().map(Task::id).toSet()
        if (!locationRemindersEnabled || !hasLocationPermission(context)) {
            cancelAll((registeredIds + nextIds).toList())
            registeredIds.clear()
            return
        }
        (registeredIds - nextIds).forEach(::cancel)
        reminders.forEach(::schedule)
        registeredIds.clear()
        registeredIds.addAll(
            reminders.asSequence()
                .filter { it.hasLocationContextTrigger && !it.isCompleted && !it.isArchived }
                .filter {
                    (it.latitude != null) && (it.longitude != null)
                }
                .map(Task::id),
        )
    }

    @SuppressLint("MissingPermission")
    fun schedule(task: Task) {
        val lat = task.latitude ?: return
        val lng = task.longitude ?: return
        if (!task.hasLocationContextTrigger || task.isCompleted || task.isArchived) {
            cancel(task.id)
            return
        }
        // Runtime check lives in hasLocationPermission(); lint cannot follow the helper.
        if (!hasLocationPermission(context)) return

        val transition = when (task.contextTrigger) {
            ContextTriggerType.ARRIVE -> Geofence.GEOFENCE_TRANSITION_ENTER
            ContextTriggerType.EXIT -> Geofence.GEOFENCE_TRANSITION_EXIT
            else -> return
        }
        val geofence = Geofence.Builder()
            .setRequestId(geofenceRequestId(task.id))
            .setCircularRegion(lat, lng, task.geofenceRadiusMeters.toFloat().coerceIn(50f, 2000f))
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(transition)
            .setLoiteringDelay(0)
            .build()

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(0)
            .addGeofence(geofence)
            .build()

        val _ = runCatching {
            client.addGeofences(request, pendingIntent(task.id))
        }
    }

    fun cancel(taskId: Long) {
        val _ = runCatching {
            client.removeGeofences(listOf(geofenceRequestId(taskId)))
        }
        val _ = runCatching {
            client.removeGeofences(pendingIntent(taskId))
        }
    }

    fun cancelAll(taskIds: List<Long>) {
        taskIds.forEach { cancel(it) }
    }

    private fun pendingIntent(taskId: Long): PendingIntent {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java).apply {
            action = GeofenceBroadcastReceiver.ACTION_GEOFENCE_EVENT
            putExtra(GeofenceBroadcastReceiver.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
    }

    companion object {
        fun hasLocationPermission(context: Context): Boolean {
            val fine = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            val background = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            return fine && background
        }

        fun geofenceRequestId(taskId: Long): String = "reminder_geofence_$taskId"
    }
}
