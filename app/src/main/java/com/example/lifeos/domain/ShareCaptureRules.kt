package com.example.lifeos.domain

/**
 * Android paylaşımından (ACTION_SEND) gelen metin / bağlantı / dosya için taslak planı (T3).
 * Intent okuma Android katmanında kalır; bu kurallar saf içerik planlar.
 */
data class ShareStreamRef(
    val uri: String,
    val mimeType: String? = null,
    val displayName: String? = null,
)

data class ShareCaptureInput(
    val text: String? = null,
    val subject: String? = null,
    val streams: List<ShareStreamRef> = emptyList(),
)

/**
 * Düzenlenebilir görev taslağı. [pendingAttachments] kayıttan sonra eklenir;
 * okunamayan dosyalar listeden düşürülüp metinle devam edilir.
 */
data class ShareCaptureDraft(
    val title: String,
    val description: String,
    val pendingAttachments: List<ShareStreamRef> = emptyList(),
)

/** Okunan ve kayda hazır paylaşım eki (geçici; Room’a yazılmaz). */
data class StagedShareAttachment(
    val displayName: String,
    val mimeType: String,
    val bytes: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is StagedShareAttachment) return false
        return displayName == other.displayName &&
            mimeType == other.mimeType &&
            bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = displayName.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + bytes.contentHashCode()
        return result
    }
}

object ShareCaptureRules {
    const val FALLBACK_FILE_TITLE = "Paylaşılan dosya"
    private const val MAX_TITLE_LENGTH = 200

    fun isCapturable(input: ShareCaptureInput): Boolean {
        val hasText = !input.text.isNullOrBlank()
        val hasSubject = !input.subject.isNullOrBlank()
        val hasStream = input.streams.any { it.uri.isNotBlank() }
        return hasText || hasSubject || hasStream
    }

    fun plan(input: ShareCaptureInput): ShareCaptureDraft? {
        if (!isCapturable(input)) return null
        val subject = input.subject?.trim().orEmpty()
        val text = input.text?.trim().orEmpty()
        val streams = input.streams.filter { it.uri.isNotBlank() }

        val titleAndBody = when {
            subject.isNotEmpty() && text.isNotEmpty() -> subject to text
            subject.isNotEmpty() -> subject to ""
            text.isNotEmpty() -> splitTitleAndBody(text)
            streams.isNotEmpty() -> {
                val fromFile = fileNameAsTitle(streams.first().displayName)
                (fromFile.ifEmpty { FALLBACK_FILE_TITLE }) to ""
            }
            else -> return null
        }

        return ShareCaptureDraft(
            title = titleAndBody.first.take(MAX_TITLE_LENGTH),
            description = titleAndBody.second,
            pendingAttachments = streams,
        )
    }

    /** Dosya okunamadığında ek listesini düşürüp metin/başlıkla devam. */
    fun continueWithoutUnreadables(
        draft: ShareCaptureDraft,
        readableUris: Set<String>,
    ): ShareCaptureDraft =
        draft.copy(
            pendingAttachments = draft.pendingAttachments.filter { it.uri in readableUris },
        )

    fun hasDroppedAttachments(
        original: ShareCaptureDraft,
        continued: ShareCaptureDraft,
    ): Boolean =
        original.pendingAttachments.size > continued.pendingAttachments.size

    private fun splitTitleAndBody(text: String): Pair<String, String> {
        val lines = text.lineSequence().map { it.trimEnd() }.toList()
        if (lines.size <= 1) return text to ""
        val first = lines.first().trim()
        val rest = lines.drop(1).joinToString("\n").trim()
        if (first.isEmpty()) return text to ""
        return first to rest
    }

    private fun fileNameAsTitle(displayName: String?): String {
        val name = displayName?.trim().orEmpty()
        if (name.isEmpty()) return ""
        val dot = name.lastIndexOf('.')
        return if (dot > 0) name.substring(0, dot).trim() else name
    }
}
