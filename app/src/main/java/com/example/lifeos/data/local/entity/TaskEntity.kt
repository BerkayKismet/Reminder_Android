package com.example.lifeos.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SubTask
import java.time.LocalDate
import java.time.LocalTime

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = AssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["assetId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = SharedListEntity::class,
            parentColumns = ["id"],
            childColumns = ["sharedListId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["blockedByTaskId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["categoryId"]),
        // SQLite allows multiple NULLs in a UNIQUE index, so one-off tasks stay valid.
        Index(value = ["seriesId", "date"], unique = true),
        Index(value = ["personId"]),
        Index(value = ["assetId"]),
        Index(value = ["sharedListId"]),
        Index(value = ["projectId"]),
        Index(value = ["blockedByTaskId"]),
        Index(value = ["gtdStatus"]),
        Index(value = ["deletedAt"]),
    ],
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String = "",
    /** Null = tarihsiz gelen kutusu (T1). */
    val date: LocalDate? = null,
    val isCompleted: Boolean = false,
    val isRepeating: Boolean = false,
    val repeatInterval: Int = 0,
    val repeatType: RepeatType = RepeatType.NONE,
    val createdAt: Long = System.currentTimeMillis(),
    val notificationTime: LocalTime = LocalTime.of(9, 0),
    val hasNotification: Boolean = true,
    val remindBeforeOffsets: List<Int> = listOf(0),
    val categoryId: Long,
    val isStarred: Boolean = false,
    val isPrivate: Boolean = false,
    val isArchived: Boolean = false,
    val manualOrder: Int = 0,
    val seriesId: Long? = null,
    val kind: LifeItemKind = LifeItemKind.TASK,
    val estimatedMinutes: Int? = null,
    val loggedMinutes: Int = 0,
    val rescheduleCount: Int = 0,
    val habitTargetPerDay: Int = 1,
    @ColumnInfo(defaultValue = "'COUNT'") val habitUnit: String = "COUNT",
    @ColumnInfo(defaultValue = "''") val habitPauses: String = "",
    val habitTargetPerWeek: Int = 0,
    val isSkipped: Boolean = false,
    val isMedication: Boolean = false,
    val doseLabel: String? = null,
    val doseWindowMinutes: Int? = null,
    val contextTrigger: ContextTriggerType = ContextTriggerType.NONE,
    val contextTag: String? = null,
    /** T6 serbest çoklu etiketler (JSON dizi). */
    val tags: List<String> = emptyList(),
    val placeKey: String? = null,
    val placeLabel: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val geofenceRadiusMeters: Int = 150,
    val wifiSsid: String? = null,
    val bluetoothName: String? = null,
    val contextReminderPolicy: String? = null,
    val personId: Long? = null,
    val assetId: Long? = null,
    val sharedListId: Long? = null,
    val projectId: Long? = null,
    val gtdStatus: GtdStatus = GtdStatus.INBOX,
    val blockedByTaskId: Long? = null,
    val additionalPrerequisiteIds: String? = null,
    val subtasks: List<SubTask> = emptyList(),
    /** Soft-delete zamanı (epoch ms); null = aktif. */
    val deletedAt: Long? = null,
    val planTime: LocalTime? = null,
    val deadlineDate: LocalDate? = null,
    val allDayEventDays: Int? = null,
    val scheduleZoneId: String? = null,
    val icsEventKey: String? = null,
    val decisionNoteJson: String? = null,
    val decisionSourceId: Long? = null,
    val workPartSourceId: Long? = null,
    val personCommitment: String? = null,
    val assetDateKind: String? = null,
    val sharedAssignmentJson: String? = null,
    val sharedRowReceivedAt: Long? = null,
    val sharedCompletionJson: String? = null,
    val shoppingItemJson: String? = null,
    val mutedPlanningSuggestion: String? = null,
    val repeatOptions: String? = null,
    val notebookId: Long? = null,
    @ColumnInfo(defaultValue = "0") val isNotePinned: Boolean = false,
    @ColumnInfo(defaultValue = "'[]'") val textRevisionsJson: String = "[]",
)
