package com.example.lifeos.notification

import android.content.Context
import com.example.lifeos.R
import com.example.lifeos.domain.PrivateContentRules
import com.example.lifeos.domain.model.Task

internal object PrivateNotificationCopy {
    fun title(context: Context, task: Task): String =
        PrivateContentRules.externalTitle(
            task = task,
            privatePlaceholder = context.getString(R.string.private_notification_title),
        )

    fun description(task: Task): String =
        PrivateContentRules.externalDescription(task)

    fun contextBody(
        context: Context,
        task: Task,
        publicBody: String,
    ): String = if (task.isPrivate) {
        context.getString(R.string.private_notification_title)
    } else {
        publicBody
    }
}
