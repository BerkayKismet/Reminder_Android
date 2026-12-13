package com.example.lifeos.notification

import android.content.Context
import com.example.lifeos.R
import com.example.lifeos.domain.ContextReminderReason
import com.example.lifeos.domain.ContextReminderWhy
import com.example.lifeos.domain.ContextReminderWhyRules
import com.example.lifeos.domain.model.Task

/** Bağlam bildirimi “neden” satırı — string resource. */
object ContextReminderBodies {
    fun whyLine(
        context: Context,
        task: Task,
        wifiSsid: String? = null,
        bluetoothName: String? = null,
    ): String {
        val why = ContextReminderWhyRules.forTask(
            task = task,
            wifiSsid = wifiSsid,
            bluetoothName = bluetoothName,
        )
        return format(context, why)
    }

    fun format(context: Context, why: ContextReminderWhy): String {
        return when (why.reason) {
            ContextReminderReason.ARRIVE_HOME ->
                context.getString(R.string.context_why_arrive_home)
            ContextReminderReason.ARRIVE_PLACE -> {
                val label = why.detail
                if (label.isNullOrBlank()) {
                    context.getString(R.string.context_reminder_body_generic)
                } else {
                    context.getString(R.string.context_why_arrive, label)
                }
            }
            ContextReminderReason.EXIT_PLACE -> {
                val label = why.detail
                if (label.isNullOrBlank()) {
                    context.getString(R.string.context_reminder_body_generic)
                } else {
                    context.getString(R.string.context_why_exit, label)
                }
            }
            ContextReminderReason.WIFI -> {
                val ssid = why.detail
                if (ssid.isNullOrBlank()) {
                    context.getString(R.string.context_reminder_body_generic)
                } else {
                    context.getString(R.string.context_why_wifi, ssid)
                }
            }
            ContextReminderReason.BLUETOOTH -> {
                val name = why.detail
                if (name.isNullOrBlank()) {
                    context.getString(R.string.context_reminder_body_generic)
                } else {
                    context.getString(R.string.context_why_bluetooth, name)
                }
            }
            ContextReminderReason.GENERIC ->
                context.getString(R.string.context_reminder_body_generic)
        }
    }
}
