package com.example.lifeos.domain.model

import java.time.LocalDate
import java.time.LocalTime

/** Görev formu yerel taslağı (S2). Room kaydına yazılmaz. */
data class TaskEditorDraft(
    val editingTaskId: Long? = null,
    val title: String = "",
    val description: String = "",
    val date: LocalDate? = null,
    val kind: LifeItemKind = LifeItemKind.TASK,
    val categoryId: Long? = null,
    val notificationTime: LocalTime = LocalTime.of(9, 0),
    val hasNotification: Boolean = true,
    val remindBeforeOffsets: List<Int> = listOf(0),
    val isRepeating: Boolean = false,
    val repeatType: RepeatType = RepeatType.NONE,
    val repeatInterval: Int = 1,
    val estimatedMinutes: Int? = null,
    val habitTargetPerDay: Int = 1,
    val habitUnit: String = "COUNT",
    val habitTargetPerWeek: Int = 0,
    val isMedication: Boolean = false,
    val doseLabel: String? = null,
    val doseWindowMinutes: Int? = null,
    val contextTrigger: ContextTriggerType = ContextTriggerType.NONE,
    val contextTag: String? = null,
    val tags: List<String> = emptyList(),
    val placeKey: String? = null,
    val wifiSsid: String? = null,
    val bluetoothName: String? = null,
    val contextReminderPolicy: ContextReminderPolicy = ContextReminderPolicy(),
    val personId: Long? = null,
    val assetId: Long? = null,
    val sharedListId: Long? = null,
    val projectId: Long? = null,
    val gtdStatus: GtdStatus = GtdStatus.INBOX,
    val blockedByTaskId: Long? = null,
    val additionalPrerequisiteIds: List<Long> = emptyList(),
    val isStarred: Boolean = false,
    val isPrivate: Boolean = false,
    val subtasks: List<SubTask> = emptyList(),
    val updatedAtEpochMillis: Long = 0L,
    val planTime: LocalTime? = null,
    val deadlineDate: LocalDate? = null,
    val allDayEventDays: Int? = null,
    val scheduleZoneId: String? = null,
    val repeatOptions: RepeatOptions = RepeatOptions(),
)

/** Günlük editör yerel taslağı (S2). */
data class JournalEditorDraft(
    val entryId: Long = 0L,
    val entryDate: LocalDate = LocalDate.now(),
    val body: String = "",
    val updatedAtEpochMillis: Long = 0L,
)
