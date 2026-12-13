package com.example.lifeos.domain.model

/**
 * Paylaşılan liste oluştururken uygulanabilen alışveriş / checklist şablonları (Faz K).
 */
enum class SharedListTemplate {
    NONE,
    SHOPPING,
    CHECKLIST,
    ;

    companion object {
        fun fromStorage(raw: String?): SharedListTemplate {
            if (raw.isNullOrBlank()) return NONE
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: NONE
        }
    }
}
