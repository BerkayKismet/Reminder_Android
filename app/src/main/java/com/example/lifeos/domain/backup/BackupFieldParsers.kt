package com.example.lifeos.domain.backup

/**
 * Legacy yedek alanlarını güncel domain alanlarına çevirir.
 * Eski yedeklerde `priority` / `isPinned` vardı; şimdi `isStarred` kullanılıyor.
 */
object BackupFieldParsers {

    fun resolveIsStarred(
        isStarred: Boolean? = null,
        priority: String? = null,
        isPinned: Boolean = false,
    ): Boolean {
        val starred = when {
            isStarred != null -> isStarred
            else -> when (priority?.uppercase()) {
                "HIGH", "MEDIUM", "LOW" -> true
                else -> false
            }
        }
        return starred || isPinned
    }
}
