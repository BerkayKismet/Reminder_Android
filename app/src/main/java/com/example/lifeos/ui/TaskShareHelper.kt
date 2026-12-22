package com.example.lifeos.ui

import android.content.Context
import android.content.Intent
import com.example.lifeos.R
import com.example.lifeos.domain.model.Task
import java.time.format.DateTimeFormatter
import java.util.Locale

object TaskShareHelper {

    private val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("tr"))
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun share(context: Context, task: Task) {
        shareText(context, task.title, buildShareText(task), context.getString(R.string.share_task))
    }

    fun shareText(context: Context, subject: String, body: String, chooserTitle: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(send, chooserTitle))
    }

    fun buildShareText(task: Task): String {
        return buildString {
            append(task.title)
            if (task.description.isNotBlank()) {
                append('\n')
                append(task.description)
            }
            append('\n')
            task.date?.let { append(it.format(dateFormatter)) }
                ?: append("—")
            if (task.hasNotification && task.date != null) {
                append(" · ")
                append(task.notificationTime.format(timeFormatter))
            }
            if (task.subtasks.isNotEmpty()) {
                append("\n\n")
                task.subtasks.forEach { subtask ->
                    append(if (subtask.isCompleted) "☑ " else "☐ ")
                    append(subtask.title)
                    append('\n')
                }
            }
        }.trim()
    }
}
