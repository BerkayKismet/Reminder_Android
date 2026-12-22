package com.example.lifeos.domain.model

enum class ProjectTaskColumn(val status: GtdStatus?) {
    INBOX(GtdStatus.INBOX),
    NEXT(GtdStatus.NEXT),
    WAITING(GtdStatus.WAITING),
    DONE(null),
    ;

    companion object {
        fun contains(task: Task): Boolean =
            !task.isArchived && !task.isSkipped && !task.isInTrash &&
                task.kind in setOf(LifeItemKind.TASK, LifeItemKind.EVENT, LifeItemKind.REMINDER)

        fun of(task: Task): ProjectTaskColumn = when {
            task.isCompleted -> DONE
            task.gtdStatus == GtdStatus.NEXT -> NEXT
            task.gtdStatus == GtdStatus.WAITING -> WAITING
            else -> INBOX
        }

        fun isWaitingForPerson(task: Task): Boolean =
            contains(task) && of(task) == WAITING && task.personId != null

        fun hasFollowUp(task: Task): Boolean =
            isWaitingForPerson(task) && task.date != null &&
                task.hasNotification && !task.hasContextTrigger
    }
}
