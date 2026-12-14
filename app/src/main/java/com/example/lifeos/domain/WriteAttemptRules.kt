package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import java.time.LocalDate

/**
 * Kaydetme yeniden denemesinde aynı girişin tek kayda bağlanması (S3).
 */
object WriteAttemptRules {
    fun taskFingerprint(
        title: String,
        date: LocalDate?,
        kind: LifeItemKind,
        categoryId: Long,
    ): String =
        listOf(
            title.trim(),
            date?.toString().orEmpty(),
            kind.name,
            categoryId.toString(),
        ).joinToString(separator = "\u0001")

    fun matchesPending(
        pendingFingerprint: String?,
        pendingTaskId: Long?,
        currentFingerprint: String,
    ): Boolean =
        pendingTaskId != null &&
            pendingTaskId > 0L &&
            pendingFingerprint != null &&
            pendingFingerprint == currentFingerprint
}
