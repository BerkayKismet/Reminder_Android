package com.example.lifeos.domain.model

import java.time.LocalDate
import java.time.LocalTime

/**
 * Domain model for a reminder task.
 * Exposed by repositories to UI / use cases (Google app architecture).
 */
data class Task(
    val id: Long = 0,
    val title: String,
    val description: String = "",
    /** Null = tarihsiz gelen kutusu (T1); geciken / blok / saatli alarm dışı. */
    val date: LocalDate? = null,
    val isCompleted: Boolean = false,
    val isRepeating: Boolean = false,
    val repeatInterval: Int = 0,
    val repeatType: RepeatType = RepeatType.NONE,
    val createdAt: Long = System.currentTimeMillis(),
    val notificationTime: LocalTime = LocalTime.of(9, 0),
    val hasNotification: Boolean = true,
    /**
     * Minutes before [notificationTime] for each reminder.
     * `0` means fire at notificationTime. Empty is treated as at-time only.
     */
    val remindBeforeOffsets: List<Int> = listOf(0),
    val categoryId: Long,
    val isStarred: Boolean = false,
    /** S10: dış yüzeylerde (bildirim/widget/recents) gizlenen özel kayıt. */
    val isPrivate: Boolean = false,
    val isArchived: Boolean = false,
    /** Kullanıcı sürükle-bırak sırası; küçük değer üstte. */
    val manualOrder: Int = 0,
    /**
     * Shared id for all occurrences of a repeating series.
     * Anchor row uses `seriesId == id`. One-off tasks keep this null.
     */
    val seriesId: Long? = null,
    val kind: LifeItemKind = LifeItemKind.TASK,
    /** Tahmini süre (dakika); odak / time-boxing fazı için. */
    val estimatedMinutes: Int? = null,
    /** Odak oturumlarından işlenen toplam süre (dakika); X2. */
    val loggedMinutes: Int = 0,
    /** Bildirim erteleme / tarih kaydırma sayısı (içgörü; yargılamayan dil). */
    val rescheduleCount: Int = 0,
    /** Alışkanlık günlük hedef sayısı. */
    val habitTargetPerDay: Int = 1,
    val habitUnit: String = "COUNT",
    val habitPauses: List<HabitPause> = emptyList(),
    /**
     * Alışkanlık haftalık gün hedefi (1–7).
     * `0` = yalnızca günlük hedef; suçluluk için kullanılmaz.
     */
    val habitTargetPerWeek: Int = 0,
    /** Tekrarlayan seride bu tarihi atla (tombstone; Ensure yeniden yaratmaz). */
    val isSkipped: Boolean = false,
    /** Alışkanlık dikeyi: ilaç hatırlatması (tıbbi cihaz iddiası yok). */
    val isMedication: Boolean = false,
    /** Örn. "1 tablet", "5 ml". */
    val doseLabel: String? = null,
    /** Doz penceresi (dakika); null = varsayılan 60. */
    val doseWindowMinutes: Int? = null,
    /** Bağlamlı hatırlatma tetik türü (konum / Wi‑Fi). */
    val contextTrigger: ContextTriggerType = ContextTriggerType.NONE,
    /** Enerji / bağlam etiketi ([ContextTags]). */
    val contextTag: String? = null,
    /** T6 serbest çoklu etiketler (AND süzme / birleştirme). */
    val tags: List<String> = emptyList(),
    /** Kayıtlı yer anahtarı: home / work / custom_*. */
    val placeKey: String? = null,
    val placeLabel: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val geofenceRadiusMeters: Int = 150,
    /** Wi‑Fi SSID eşleşmesi (tırnaklar olmadan). */
    val wifiSsid: String? = null,
    /** Bluetooth cihaz adı eşleşmesi (araç / kulaklık). */
    val bluetoothName: String? = null,
    val contextReminderPolicy: ContextReminderPolicy = ContextReminderPolicy(),
    /** Opsiyonel kişi bağı (Faz D). */
    val personId: Long? = null,
    /** Opsiyonel varlık bağı (Faz D). */
    val assetId: Long? = null,
    /** Opsiyonel paylaşılan liste bağı (G2). */
    val sharedListId: Long? = null,
    /** Opsiyonel proje bağı (Faz H). */
    val projectId: Long? = null,
    /** GTD durumu; scheduled ayrı enum değil ([com.example.lifeos.domain.isGtdScheduled]). */
    val gtdStatus: GtdStatus = GtdStatus.INBOX,
    /** Bu görev tamamlanmadan önce bitmesi gereken görev (tek FK). */
    val blockedByTaskId: Long? = null,
    val additionalPrerequisiteIds: List<Long> = emptyList(),
    val subtasks: List<SubTask> = emptyList(),
    /** Soft-delete zamanı (epoch ms); null = aktif kayıt. */
    val deletedAt: Long? = null,
    /** Explicit start time for a Plan block, independent of reminders. */
    val planTime: LocalTime? = null,
    val deadlineDate: LocalDate? = null,
    /** Number of calendar days for an all-day event, including the start date. */
    val allDayEventDays: Int? = null,
    val repeatOptions: RepeatOptions = RepeatOptions(),
    /** Null follows the device zone. A region ID keeps the schedule in that region. */
    val scheduleZoneId: String? = null,
    val icsEventKey: String? = null,
    val decisionNote: DecisionNote? = null,
    val decisionSourceId: Long? = null,
    val workPartSourceId: Long? = null,
    val mutedPlanningSuggestion: String? = null,
    val notebookId: Long? = null,
    val isNotePinned: Boolean = false,
    val textRevisions: List<TextRevision> = emptyList(),
    val personCommitment: PersonCommitmentKind? = null,
    val sharedAssignment: SharedTaskAssignment? = null,
    val sharedRowReceivedAt: Long? = null,
    val shoppingItem: ShoppingItem? = null,
    /** Varlığın iade, garanti veya yenileme hatırlatması. */
    val assetDateKind: AssetDateKind? = null,
    /** Ortak listedeki işi kimin ne zaman tamamladığı. */
    val sharedCompletion: SharedCompletion? = null,
) {
    fun missesDeadline(today: LocalDate): Boolean {
        val deadline = deadlineDate ?: return false
        return !isCompleted && (today.isAfter(deadline) || date?.isAfter(deadline) == true)
    }

    val isInTrash: Boolean
        get() = deletedAt != null

    val hasContextTrigger: Boolean
        get() = contextTrigger != ContextTriggerType.NONE
    val hasLocationContextTrigger: Boolean
        get() = (contextTrigger == ContextTriggerType.ARRIVE) ||
            (contextTrigger == ContextTriggerType.EXIT)
    val completedSubtaskCount: Int
        get() = subtasks.count { it.isCompleted }

    val subtaskProgressLabel: String?
        get() = if (subtasks.isEmpty()) null else "$completedSubtaskCount/${subtasks.size}"
}
