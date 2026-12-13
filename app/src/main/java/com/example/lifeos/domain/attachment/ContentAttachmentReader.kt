package com.example.lifeos.domain.attachment

/**
 * SAF URI içeriği. Domain Android Uri / ContentResolver görmez.
 */
interface ContentAttachmentReader {
    suspend fun read(
        uri: String,
        mimeType: String?,
        displayName: String?,
    ): AttachmentBytes?
}

class AttachmentBytes(
    val displayName: String,
    val mimeType: String,
    val bytes: ByteArray,
)
