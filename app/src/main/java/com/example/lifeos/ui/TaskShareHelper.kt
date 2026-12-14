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
        val body = buildShareText(task)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, task.title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(
            send,
            context.getString(R.string.share_task),
        )
        context.startActivity(chooser)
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
