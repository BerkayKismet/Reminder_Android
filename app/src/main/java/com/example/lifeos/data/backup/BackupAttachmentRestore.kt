package com.example.lifeos.data.backup

import com.example.lifeos.data.repository.AttachmentFileStore
import com.example.lifeos.domain.model.Attachment
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal suspend fun restoreAttachmentFiles(
    payloads: List<AttachmentPayload>,
    writeBytes: suspend (String, ByteArray) -> Unit,
    deleteFile: suspend (String) -> Unit,
    replaceInDatabase: suspend (List<Attachment>) -> List<String>,
) {
    val stagedPaths = mutableListOf<String>()
    var committed = false
    try {
        val attachments = payloads.map { payload ->
            val attachment = payload.attachment
            val contentBytes = payload.contentBytes
            val path = AttachmentFileStore.newRelativePath(attachment.displayName)
            if (contentBytes != null) {
                stagedPaths += path
                writeBytes(path, contentBytes)
            }
            attachment.copy(relativePath = path)
        }

        currentCoroutineContext().ensureActive()
        // Keep track of the commit even if the caller is cancelled while Room finishes writing.
        withContext(NonCancellable) {
            val previousPaths = replaceInDatabase(attachments)
            committed = true
            previousPaths.distinct().forEach { deleteFile(it) }
        }
    } finally {
        if (!committed) {
            withContext(NonCancellable) {
                stagedPaths.forEach { deleteFile(it) }
            }
        }
    }
}
