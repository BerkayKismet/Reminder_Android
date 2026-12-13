package com.example.lifeos.domain.model

/**
 * İlaç hatırlatması doz penceresi durumu (teşhis yok; yalnızca program dili).
 */
enum class MedicationDoseStatus {
    /** İlaç değil veya pencere tanımsız. */
    NONE,
    /** Hedef saatten önce. */
    UPCOMING,
    /** Doz penceresi içinde; henüz alınmadı. */
    DUE,
    /** Pencere geçti; bugün tamamlanmadı. */
    MISSED,
    /** Bugün hedefe ulaşıldı. */
    TAKEN,
}
