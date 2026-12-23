package com.example.lifeos.domain

import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.NoteLink
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.model.Task
import java.time.Instant
import java.time.ZoneId

sealed interface TopicHistoryEntry {
    val date: Instant

    data class Record(
        val task: Task,
        override val date: Instant,
    ) : TopicHistoryEntry

    data class File(
        val attachment: Attachment,
        val source: Task?,
    ) : TopicHistoryEntry {
        override val date: Instant get() = Instant.ofEpochMilli(attachment.createdAt)
    }
}

fun buildTopicHistory(
    topicKind: NoteLinkKind,
    topicId: Long,
    topicRecords: List<Task>,
    notesById: Map<Long, Task>,
    noteLinks: List<NoteLink>,
    attachments: List<Attachment>,
    zone: ZoneId,
): List<TopicHistoryEntry> {
    val linkedNotes = noteLinks.asSequence()
        .filter { it.kind == topicKind && it.targetId == topicId }
        .mapNotNull { notesById[it.noteId] }
        .toList()
    val records = (topicRecords + linkedNotes).asSequence()
        .filter { !it.isInTrash && !it.isSkipped }
        .associateBy(Task::id)
    val entries = records.values.map { task ->
        val plannedDate = task.date?.takeUnless { task.kind == LifeItemKind.NOTE }
        TopicHistoryEntry.Record(
            task = task,
            date = plannedDate?.atStartOfDay(zone)?.toInstant() ?: Instant.ofEpochMilli(task.createdAt),
        )
    }
    val files = attachments.mapNotNull { attachment ->
        val source = attachment.taskId?.let(records::get)
        val belongsToTopic = when (topicKind) {
            NoteLinkKind.PERSON -> attachment.personId == topicId
            NoteLinkKind.PROJECT -> attachment.projectId == topicId
            NoteLinkKind.ASSET -> attachment.assetId == topicId
            else -> false
        }
        if (belongsToTopic || source != null) TopicHistoryEntry.File(attachment, source) else null
    }
    return (entries + files).sortedByDescending(TopicHistoryEntry::date)
}
