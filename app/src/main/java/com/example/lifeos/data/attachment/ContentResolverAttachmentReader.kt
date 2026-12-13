package com.example.lifeos.data.attachment

import android.content.Context
import androidx.core.net.toUri
import com.example.lifeos.domain.attachment.AttachmentBytes
import com.example.lifeos.domain.attachment.ContentAttachmentReader
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class ContentResolverAttachmentReader @Inject constructor(
    @ApplicationContext private val context: Context,
) : ContentAttachmentReader {

    override suspend fun read(
        uri: String,
        mimeType: String?,
        displayName: String?,
    ): AttachmentBytes? = withContext(Dispatchers.IO) {
        val parsed = uri.toUri()
        val resolver = context.contentResolver
        val mime = mimeType
            ?: resolver.getType(parsed)
            ?: "application/octet-stream"
        val name = displayName?.trim()?.takeIf { it.isNotEmpty() }
            ?: parsed.lastPathSegment
            ?: "ek"
        val bytes = resolver.openInputStream(parsed)?.use { it.readBytes() }
            ?: return@withContext null
        if (bytes.isEmpty()) return@withContext null
        AttachmentBytes(
            displayName = name,
            mimeType = mime,
            bytes = bytes,
        )
    }
}
