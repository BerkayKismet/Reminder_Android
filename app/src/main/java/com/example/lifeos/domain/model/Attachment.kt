package com.example.lifeos.domain.model

/**
 * Ortam ekleri (Faz K). İçerik app files altına kopyalanır;
 * DB’de app-relative [relativePath] + [mimeType] tutulur.
 * En az bir üst FK ([taskId] / [personId] / [assetId] / [projectId]) dolu olmalı.
 */
data class Attachment(
    val id: Long = 0,
    val displayName: String,
    /** Örn. `attachments/a1b2c3.pdf` — filesDir göreli. */
    val relativePath: String,
    val mimeType: String,
    val sizeBytes: Long = 0,
    val taskId: Long? = null,
    val personId: Long? = null,
    val assetId: Long? = null,
    val projectId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val pageTexts: Map<Int, String> = emptyMap(),
)
