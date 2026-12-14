package com.example.lifeos

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.example.lifeos.domain.ShareCaptureInput
import com.example.lifeos.domain.ShareCaptureRules
import com.example.lifeos.domain.ShareStreamRef

/**
 * ACTION_SEND / ACTION_SEND_MULTIPLE → [ShareCaptureInput] (T3).
 * Domain Intent görmez; bu yardımcı Android extras okur.
 */
object IncomingShareIntent {
    fun isShareAction(intent: Intent?): Boolean {
        val action = intent?.action ?: return false
        return action == Intent.ACTION_SEND || action == Intent.ACTION_SEND_MULTIPLE
    }

    fun extract(intent: Intent?): ShareCaptureInput? {
        intent ?: return null
        if (!isShareAction(intent)) return null
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.takeIf { it.isNotBlank() }
        val streams = when (intent.action) {
            Intent.ACTION_SEND -> singleStream(intent)
            Intent.ACTION_SEND_MULTIPLE -> multipleStreams(intent)
            else -> emptyList()
        }
        val input = ShareCaptureInput(
            text = text,
            subject = subject,
            streams = streams,
        )
        return input.takeIf(ShareCaptureRules::isCapturable)
    }

    fun withResolvedDisplayNames(
        input: ShareCaptureInput,
        resolver: ContentResolver,
    ): ShareCaptureInput =
        input.copy(
            streams = input.streams.map { stream ->
                if (!stream.displayName.isNullOrBlank()) {
                    stream
                } else {
                    stream.copy(displayName = queryDisplayName(resolver, stream.uri))
                }
            },
        )

    private fun singleStream(intent: Intent): List<ShareStreamRef> {
        val uri = intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            ?: return emptyList()
        return listOf(
            ShareStreamRef(
                uri = uri.toString(),
                mimeType = intent.type,
                displayName = null,
            ),
        )
    }

    private fun multipleStreams(intent: Intent): List<ShareStreamRef> {
        val uris = streamUriList(intent) ?: return emptyList()
        return uris.map { uri ->
            ShareStreamRef(
                uri = uri.toString(),
                mimeType = intent.type,
                displayName = null,
            )
        }
    }

    private fun streamUriList(intent: Intent): List<Uri>? {
        val fromClip = intent.clipData?.let { clip ->
            buildList {
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i)?.uri?.let(::add)
                }
            }
        }?.takeIf { it.isNotEmpty() }
        if (fromClip != null) return fromClip
        return intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
    }

    private fun queryDisplayName(resolver: ContentResolver, uriString: String): String? {
        val uri = runCatching { uriString.toUri() }.getOrNull() ?: return null
        return runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use null
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index < 0) null else cursor.getString(index)
                }
        }.getOrNull()
    }
}
