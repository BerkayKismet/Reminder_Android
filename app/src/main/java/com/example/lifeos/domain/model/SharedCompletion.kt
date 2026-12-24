package com.example.lifeos.domain.model

/** Ortak listedeki bir işin tamamlanma zamanı ve yapanın adı. [by] boşsa yapan belirtilmemiştir. */
data class SharedCompletion(
    val at: Long,
    val by: String? = null,
) {
    init {
        require(at > 0)
        require(by == null || SharedTaskAssignment.isValidMember(by))
    }

    companion object {
        /** Geçersiz veya boş ad tamamlanmayı engellemez. */
        fun of(at: Long, by: String?): SharedCompletion =
            SharedCompletion(at, by?.trim()?.takeIf(SharedTaskAssignment::isValidMember))
    }
}
