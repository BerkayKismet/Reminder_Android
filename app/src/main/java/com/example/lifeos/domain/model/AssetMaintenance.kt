package com.example.lifeos.domain.model

import java.time.LocalDate

/** Yapılmış bir bakım. [costMinor] kuruş gibi en küçük para birimidir. */
data class MaintenanceRecord(
    val id: String,
    val date: LocalDate,
    val work: String,
    val km: Int? = null,
    val costMinor: Long? = null,
    val currencyCode: String = "TRY",
    val serviceNote: String = "",
)

/**
 * Varlığın bakım defteri. Tarih eşiği [Asset.nextMaintenanceAt] ve [Asset.maintenanceEveryDays]
 * alanlarında, kilometre eşiği burada tutulur.
 */
data class AssetMaintenance(
    val records: List<MaintenanceRecord> = emptyList(),
    /** Elle girilen sonraki bakım tarihi; kayıtlar silinince bu tarihe dönülür. */
    val baseDate: LocalDate? = null,
    /** Elle girilen sonraki bakım kilometresi. */
    val dueKm: Int? = null,
    val everyKm: Int? = null,
    val odometerKm: Int? = null,
    /** İşi açılmış eşik; tamamlanan veya silinen iş aynı eşik için yeniden açılmaz. */
    val openedCycle: String? = null,
) {
    val isActive: Boolean get() = records.isNotEmpty() || dueKm != null || everyKm != null

    /** Yeniden eskiye; aynı gündeki kayıtlarda yüksek kilometre öndedir. */
    val history: List<MaintenanceRecord>
        get() = records.sortedWith(
            compareByDescending<MaintenanceRecord> { it.date }.thenByDescending { it.km ?: 0 },
        )

    val currentKm: Int?
        get() = (records.mapNotNull { it.km } + listOfNotNull(odometerKm)).maxOrNull()

    val nextKm: Int?
        get() {
            val last = history.firstNotNullOfOrNull { it.km } ?: return dueKm
            return everyKm?.let { last + it } ?: dueKm?.takeIf { it > last }
        }

    val isKmReached: Boolean
        get() {
            val next = nextKm ?: return false
            return (currentKm ?: return false) >= next
        }

    fun nextDate(everyDays: Int?): LocalDate? {
        val last = history.firstOrNull()?.date ?: return baseDate
        return everyDays?.let { last.plusDays(it.toLong()) } ?: baseDate?.takeIf { it.isAfter(last) }
    }
}
