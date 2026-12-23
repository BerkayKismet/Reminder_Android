package com.example.lifeos.data.backup

import android.content.Context
import androidx.core.net.toUri
import com.example.lifeos.domain.repository.MarkdownDocumentWriter
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SafMarkdownDocumentWriter @Inject constructor(
    @ApplicationContext private val context: Context,
) : MarkdownDocumentWriter {
    override suspend fun write(uri: String, markdown: String) = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openOutputStream(uri.toUri(), "wt")
            ?: error("Markdown document could not be opened")
        stream.bufferedWriter(Charsets.UTF_8).use { it.write(markdown) }
    }
}
