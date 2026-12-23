package com.example.lifeos.domain

import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate

/**
 * T1 tarihsiz gelen kutusu: yalnız başlıkla kaydedilen iş tarih uydurmaz.
 * Gecikenler, zaman blokları ve saatli alarmlar tarihli kayıtlara aittir.
 */
object UndatedInboxRules {
    fun isUndated(date: LocalDate?): Boolean = date == null

    fun isUndated(task: Task): Boolean = isUndated(task.date)

    /** Gelen kutusunda listelenen açık, tarihsiz görev. */
    fun belongsInUndatedInbox(task: Task): Boolean =
        isUndated(task) &&
            !task.isCompleted &&
            !task.isArchived &&
            !task.isInTrash &&
            !task.isSkipped &&
            task.kind == LifeItemKind.TASK

    fun canProcess(task: Task): Boolean =
        belongsInUndatedInbox(task) && task.gtdStatus == GtdStatus.INBOX

    fun processingQueue(tasks: List<Task>): List<Task> =
        tasks.filter(::canProcess).sortedWith(compareBy(Task::createdAt, Task::id))

    fun canAppearInOverdue(task: Task): Boolean = !isUndated(task)

    fun canAppearInTimeBlocks(task: Task): Boolean = !isUndated(task)

    fun canScheduleTimedAlarm(task: Task): Boolean =
        !isUndated(task) &&
            task.hasNotification &&
            !task.isCompleted &&
            !task.isArchived &&
            !task.isInTrash

    /**
     * Tarihsiz kayıtta bildirim ve tekrar kapalıdır.
     * EVENT / HABIT / bağlamlı REMINDER tarih ister; yoksa [fallbackDate] kullanılır.
     */
    fun resolvePersistedDate(
        kind: LifeItemKind,
        requestedDate: LocalDate?,
        hasContextTrigger: Boolean,
        fallbackDate: LocalDate,
    ): LocalDate? {
        if (requestedDate != null) return requestedDate
        return when (kind) {
            LifeItemKind.TASK,
            LifeItemKind.NOTE,
            -> null
            LifeItemKind.EVENT,
            LifeItemKind.HABIT,
            -> fallbackDate
            LifeItemKind.REMINDER -> if (hasContextTrigger) null else fallbackDate
        }
    }

    fun shouldEnableNotification(
        kind: LifeItemKind,
        date: LocalDate?,
        requestedHasNotification: Boolean,
        isContextReminder: Boolean,
    ): Boolean {
        if (isUndated(date)) return false
        if (kind == LifeItemKind.NOTE || isContextReminder) return false
        return requestedHasNotification
    }

    fun canRepeat(date: LocalDate?, requestedRepeating: Boolean): Boolean =
        !isUndated(date) && requestedRepeating

    /**
     * Aynı kaydı seçilen güne taşır; tamamlanma / seri geçmişi değişmez.
     * İlk planlamada erteleme sayacı artmaz.
     */
    fun planOntoDate(task: Task, targetDate: LocalDate): Task {
        if (task.date == targetDate) return task
        val wasUndated = isUndated(task)
        return task.copy(
            date = targetDate,
            gtdStatus = if (wasUndated && task.gtdStatus == GtdStatus.INBOX) {
                GtdStatus.NEXT
            } else {
                task.gtdStatus
            },
            rescheduleCount = if (wasUndated) {
                task.rescheduleCount
            } else {
                task.rescheduleCount + 1
            },
        )
    }
}
