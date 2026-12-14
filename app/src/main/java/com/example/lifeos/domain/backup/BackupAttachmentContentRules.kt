package com.example.lifeos.domain.backup

import java.util.Base64

enum class BackupAttachmentContentStatus {
    PRESENT,
    MISSING,
    CORRUPT,
}

class BackupAttachmentContent(
    val bytes: ByteArray?,
    val status: BackupAttachmentContentStatus,
)

/** Yedek ek `contentBase64` alanını geri yüklemeden sınıflandırır (S5). */
object BackupAttachmentContentRules {
    fun classify(contentBase64: String?): BackupAttachmentContent {
        val raw = contentBase64?.trim().orEmpty()
        if (raw.isEmpty()) {
            return BackupAttachmentContent(
                bytes = null,
                status = BackupAttachmentContentStatus.MISSING,
            )
        }
        return runCatching { Base64.getDecoder().decode(raw) }.fold(
            onSuccess = { bytes ->
                BackupAttachmentContent(
                    bytes = bytes,
                    status = BackupAttachmentContentStatus.PRESENT,
                )
            },
            onFailure = {
                BackupAttachmentContent(
                    bytes = null,
                    status = BackupAttachmentContentStatus.CORRUPT,
                )
            },
        )
    }
}
