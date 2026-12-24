package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.AssetDateKind
import com.example.lifeos.domain.model.AssetMaintenance
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.MaintenanceRecord
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.TaskRepository
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject

sealed interface MaintenanceChange {
    /** Aynı kimlikli kayıt varsa düzeltilir. */
    data class SaveRecord(val record: MaintenanceRecord) : MaintenanceChange

    data class DeleteRecord(val recordId: String) : MaintenanceChange

    data class SavePlan(
        val nextDate: LocalDate?,
        val everyDays: Int?,
        val dueKm: Int?,
        val everyKm: Int?,
        val odometerKm: Int?,
    ) : MaintenanceChange

    /** Varlık düzenleyicisinden kaydedilen kart; defter korunur. */
    data class EditAsset(val asset: Asset) : MaintenanceChange

    /** Eşik dolmadan işi elle açar. */
    data object OpenNow : MaintenanceChange
}

/**
 * [scheduled] alarmı yeniden kurulacak iş; [cancelledIds] alarmı kapatılacak eski işlerdir.
 */
data class MaintenanceResult(
    val asset: Asset,
    val scheduled: Task?,
    val cancelledIds: List<Long>,
)

/**
 * Bakım defterini değiştirir, sonraki tarihi yeniden hesaplar ve varlık başına tek açık bakım işi tutar.
 * Tarih ve kilometre eşiği aynı işi paylaşır.
 */
class UpdateAssetMaintenanceUseCase @Inject constructor(
    private val assetRepository: AssetRepository,
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    private val addTaskUseCase: AddTaskUseCase,
) {
    suspend operator fun invoke(
        assetId: Long,
        change: MaintenanceChange,
        today: LocalDate = LocalDate.now(),
    ): MaintenanceResult? = taskRepository.withTaskTransaction {
        val stored = assetRepository.getAssetById(assetId)?.takeUnless { it.isArchived }
            ?: return@withTaskTransaction null
        val changed = apply(stored, change) ?: return@withTaskTransaction null
        val synced = syncTask(stored, changed, change, today)
        assetRepository.updateAsset(synced.asset)
        synced
    }

    private fun apply(stored: Asset, change: MaintenanceChange): Asset? {
        val ledger = stored.maintenance
        // İlk kayıttan önce kartta duran tarih, kayıtlar silinirse geri döner.
        val baseDate = if (ledger.records.isEmpty()) stored.nextMaintenanceAt else ledger.baseDate
        return when (change) {
            is MaintenanceChange.SaveRecord -> {
                val record = change.record.copy(
                    work = change.record.work.trim(),
                    serviceNote = change.record.serviceNote.trim(),
                )
                if (record.work.isEmpty()) return null
                val records = ledger.records.filterNot { it.id == record.id } + record
                stored.recalculated(ledger.copy(records = records, baseDate = baseDate))
            }

            is MaintenanceChange.DeleteRecord -> {
                if (ledger.records.none { it.id == change.recordId }) return null
                val records = ledger.records.filterNot { it.id == change.recordId }
                stored.recalculated(ledger.copy(records = records, baseDate = baseDate))
            }

            is MaintenanceChange.SavePlan -> {
                val everyDays = change.everyDays?.takeIf { it > 0 }
                val everyKm = change.everyKm?.takeIf { it > 0 }
                val odometer = change.odometerKm?.takeIf { it >= 0 }
                // Pencere hesaplanan değerlerle açılır; değişmeyen değer elle girilmiş sayılmaz.
                val typedDueKm = change.dueKm?.takeIf { it > 0 }
                val dueKm = (if (typedDueKm == ledger.nextKm) ledger.dueKm else typedDueKm)
                    ?: everyKm?.let { step -> odometer?.plus(step) }
                val dateEdited = change.nextDate != stored.nextMaintenanceAt
                val planned = stored.copy(
                    nextMaintenanceAt = change.nextDate,
                    maintenanceEveryDays = everyDays,
                    maintenance = ledger.copy(
                        baseDate = if (dateEdited) change.nextDate else baseDate,
                        dueKm = dueKm,
                        everyKm = everyKm,
                        odometerKm = if (odometer == ledger.currentKm) ledger.odometerKm else odometer,
                    ),
                )
                val intervalEdited = everyDays != stored.maintenanceEveryDays
                if (!dateEdited && intervalEdited && ledger.records.isNotEmpty()) {
                    planned.recalculated(planned.maintenance)
                } else {
                    planned
                }
            }

            is MaintenanceChange.EditAsset -> {
                val edited = change.asset.copy(id = stored.id, maintenance = ledger)
                when {
                    edited.nextMaintenanceAt != stored.nextMaintenanceAt ->
                        edited.copy(maintenance = ledger.copy(baseDate = edited.nextMaintenanceAt))

                    edited.maintenanceEveryDays != stored.maintenanceEveryDays && ledger.records.isNotEmpty() ->
                        edited.recalculated(ledger)

                    else -> edited
                }
            }

            MaintenanceChange.OpenNow -> stored
        }
    }

    private fun Asset.recalculated(ledger: AssetMaintenance): Asset = copy(
        maintenance = ledger,
        nextMaintenanceAt = ledger.nextDate(maintenanceEveryDays),
    )

    private suspend fun syncTask(
        stored: Asset,
        asset: Asset,
        change: MaintenanceChange,
        today: LocalDate,
    ): MaintenanceResult {
        val ledger = asset.maintenance
        val open = taskRepository.getTasksByAssetId(asset.id)
            .filter { !it.isCompleted && !it.isArchived && !it.isInTrash && it.isMaintenanceOf(stored) }
            .sortedByDescending { it.assetDateKind == AssetDateKind.MAINTENANCE }
            .toMutableList()
        val cancelled = mutableListOf<Long>()

        // İş açıldıktan sonra yapılan yeni bakım o işi kapatır; geçmişe girilen eski kayıt kapatmaz.
        val performed = (change as? MaintenanceChange.SaveRecord)?.record
            ?.takeIf { record -> stored.maintenance.records.none { it.id == record.id } }
        val cycleMoved = asset.nextMaintenanceAt != stored.nextMaintenanceAt ||
            ledger.nextKm != stored.maintenance.nextKm
        if (performed != null && cycleMoved) {
            val done = open.filter { !performed.date.isBefore(it.createdDate()) }
            done.forEach {
                taskRepository.updateTask(it.copy(isCompleted = true, isRepeating = false))
                cancelled += it.id
            }
            open.removeAll(done)
        }

        val current = open.firstOrNull()
        val cycle = "${asset.nextMaintenanceAt}|${ledger.nextKm}"
        val manualCycle = "manual|$cycle"
        val forced = change == MaintenanceChange.OpenNow
        val dueDate = when {
            ledger.isKmReached ->
                listOfNotNull(asset.nextMaintenanceAt, current?.date?.takeIf { !it.isAfter(today) })
                    .minOrNull()?.takeIf { !it.isAfter(today) } ?: today

            else -> asset.nextMaintenanceAt ?: today.takeIf { forced }
        }

        open.drop(1).forEach {
            taskRepository.deleteTask(it)
            cancelled += it.id
        }

        var scheduled: Task? = null
        var openedCycle = ledger.openedCycle
        when {
            dueDate == null -> {
                // Elle açılan ve defterin oluşturmadığı işler eşik olmadan da kalır.
                val keep = openedCycle == manualCycle || current?.assetDateKind == null
                if (current != null && !keep) {
                    taskRepository.deleteTask(current)
                    cancelled += current.id
                }
                if (!keep) openedCycle = null
            }

            current != null -> {
                val updated = current.copy(
                    date = dueDate,
                    isRepeating = false,
                    repeatInterval = 0,
                    repeatType = RepeatType.NONE,
                    assetDateKind = AssetDateKind.MAINTENANCE,
                )
                if (updated != current) {
                    taskRepository.updateTask(updated)
                    cancelled += updated.id
                    scheduled = updated
                } else if (forced) {
                    scheduled = current
                }
                openedCycle = if (forced) manualCycle else openedCycle?.takeIf { it == manualCycle } ?: cycle
            }

            forced || openedCycle != cycle && openedCycle != manualCycle -> {
                scheduled = create(asset, dueDate) ?: error("Kategori yok")
                openedCycle = if (forced) manualCycle else cycle
            }
        }
        return MaintenanceResult(
            asset = asset.copy(maintenance = ledger.copy(openedCycle = openedCycle)),
            scheduled = scheduled,
            cancelledIds = cancelled,
        )
    }

    /** Defterden önce elle açılan bakım işleri başlığından tanınır. */
    private fun Task.isMaintenanceOf(asset: Asset): Boolean =
        assetDateKind == AssetDateKind.MAINTENANCE ||
            assetDateKind == null && title == titleFor(asset)

    private fun Task.createdDate(): LocalDate =
        Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault()).toLocalDate()

    private suspend fun create(asset: Asset, date: LocalDate): Task? {
        val categories = categoryRepository.getAllCategoriesSync()
        val category = categories.firstOrNull { it.id == asset.categoryId }
            ?: categories.firstOrNull { it.name.equals(HOME_AREA, ignoreCase = true) }
            ?: categories.firstOrNull()
            ?: return null
        return addTaskUseCase(
            AddTaskParams(
                title = titleFor(asset),
                description = asset.notes.orEmpty(),
                date = date,
                isRepeating = false,
                repeatInterval = 0,
                repeatType = RepeatType.NONE,
                notificationTime = LocalTime.of(9, 0),
                hasNotification = true,
                remindBeforeOffsets = listOf(0),
                categoryId = category.id,
                kind = LifeItemKind.TASK,
                assetId = asset.id,
                assetDateKind = AssetDateKind.MAINTENANCE,
            ),
        ).primary
    }

    private fun titleFor(asset: Asset): String = "${asset.displayName} bakımı"

    private companion object {
        const val HOME_AREA = "Ev"
    }
}
