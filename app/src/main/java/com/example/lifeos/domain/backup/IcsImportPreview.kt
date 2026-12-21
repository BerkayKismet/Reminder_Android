package com.example.lifeos.domain.backup

import com.example.lifeos.domain.IcsImporter.ParsedEvent
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalTime
import java.time.ZoneId

enum class IcsImportStatus { NEW, CHANGED, DUPLICATE }

data class IcsImportEntry(
    val event: ParsedEvent,
    val status: IcsImportStatus,
    val existing: Task? = null,
) {
    fun importedTask(categoryId: Long): Task {
        val timed = event.allDayEventDays == null
        val task = existing ?: Task(
            title = event.title,
            categoryId = categoryId,
            kind = LifeItemKind.EVENT,
            hasNotification = timed,
        )
        val reminderTime = if (existing != null && existing.planTime != existing.notificationTime) {
            existing.notificationTime
        } else {
            event.time
        }
        return task.copy(
            title = event.title,
            description = event.description,
            date = event.date,
            notificationTime = reminderTime,
            planTime = event.time.takeIf { timed },
            hasNotification = task.hasNotification && timed,
            allDayEventDays = event.allDayEventDays,
            estimatedMinutes = (event.durationMinutes ?: 60).takeIf { timed },
            scheduleZoneId = event.scheduleZoneId,
            icsEventKey = event.key,
        )
    }
}

data class IcsImportPreview(val entries: List<IcsImportEntry>)

sealed interface IcsImportResult {
    data class Applied(val tasks: List<Task>) : IcsImportResult
    data class ReviewAgain(val preview: IcsImportPreview) : IcsImportResult
}

fun previewIcsImport(
    events: List<ParsedEvent>,
    tasks: List<Task>,
    deviceZone: ZoneId = ZoneId.systemDefault(),
): IcsImportPreview {
    val localEvents = tasks.filter { it.kind == LifeItemKind.EVENT && !it.isSkipped }
    val byKey = localEvents.filter { it.icsEventKey != null }.associateBy { it.icsEventKey }
    val localContent = localEvents.mapNotNull { it.icsContent() }.toSet()
    val unlinkedContent = localEvents.filter { it.icsEventKey == null }.mapNotNull { it.icsContent() }.toSet()
    val identifiedContent = events.filter { it.key != null }.map { it.comparableContent() }.toSet()
    val seenKeys = mutableSetOf<String>()
    val seenContent = mutableSetOf<ParsedEvent>()
    return IcsImportPreview(events.map { event ->
        val content = event.comparableContent()
        val existing = byKey[event.key]
        val repeatedInFile = event.key?.let { !seenKeys.add(it) }
            ?: (content in identifiedContent || !seenContent.add(content))
        val matchesUnlinked = content in unlinkedContent ||
            content.asLegacyUtcImport(deviceZone)?.let { it in unlinkedContent } == true
        val duplicate = repeatedInFile || when {
            existing != null -> existing.isInTrash || existing.icsContent() == content
            event.key == null -> content in localContent || matchesUnlinked
            else -> matchesUnlinked
        }
        when {
            duplicate -> IcsImportEntry(event, IcsImportStatus.DUPLICATE)
            existing != null -> IcsImportEntry(event, IcsImportStatus.CHANGED, existing)
            else -> IcsImportEntry(event, IcsImportStatus.NEW)
        }
    })
}

private fun ParsedEvent.comparableContent(): ParsedEvent =
    copy(key = null, durationMinutes = (durationMinutes ?: 60).takeIf { allDayEventDays == null })

// Older versions stored UTC starts in the device zone and had no event key.
private fun ParsedEvent.asLegacyUtcImport(deviceZone: ZoneId): ParsedEvent? {
    if (scheduleZoneId != "UTC") return null
    val local = date.atTime(time).atZone(ZoneId.of("UTC")).withZoneSameInstant(deviceZone)
    return copy(date = local.toLocalDate(), time = local.toLocalTime(), scheduleZoneId = null)
}

private fun Task.icsContent(): ParsedEvent? {
    val start = date ?: return null
    val timed = allDayEventDays == null
    return ParsedEvent(
        title = title,
        description = description,
        date = start,
        time = if (timed) planTime ?: notificationTime else LocalTime.of(9, 0),
        allDayEventDays = allDayEventDays,
        durationMinutes = (estimatedMinutes ?: 60).takeIf { timed },
        scheduleZoneId = scheduleZoneId.takeIf { timed },
    )
}
