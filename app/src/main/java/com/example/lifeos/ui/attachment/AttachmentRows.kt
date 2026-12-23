package com.example.lifeos.ui.attachment

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.lifeos.R
import com.example.lifeos.domain.attachment.findDocumentPages
import com.example.lifeos.domain.model.Attachment

@Composable
internal fun AttachmentRows(attachments: List<Attachment>, onDelete: ((Long) -> Unit)? = null) {
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedPage by rememberSaveable { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    if (attachments.any { it.pageTexts.isNotEmpty() }) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.document_search)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (query.isNotBlank()) {
            val matches = remember(attachments, query) { findDocumentPages(attachments, query) }
            if (matches.isEmpty()) Text(stringResource(R.string.document_search_empty))
            matches.forEach { match ->
                TextButton(onClick = {
                    selectedPage = match.page
                    selectedId = match.attachmentId
                }) {
                    Text(stringResource(R.string.document_search_result, match.displayName, match.page + 1))
                }
            }
        }
    }
    attachments.forEach { attachment ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = {
                    selectedPage = 0
                    selectedId = attachment.id
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(attachment.displayName, modifier = Modifier.fillMaxWidth())
            }
            if (onDelete != null) {
                IconButton(onClick = { onDelete(attachment.id) }) {
                    Icon(Icons.Default.Delete, stringResource(R.string.attachment_delete_cd))
                }
            }
        }
    }
    attachments.find { it.id == selectedId }?.let { attachment ->
        key(attachment.id, attachment.relativePath, attachment.mimeType) {
            AttachmentPreviewDialog(
                attachment = attachment,
                initialPage = selectedPage,
                onCropSaved = { id ->
                    selectedPage = 0
                    selectedId = id
                },
                onDismiss = { selectedId = null },
            )
        }
    }
}

@Composable
internal fun LinkedAttachmentRows(attachments: List<Attachment>) {
    if (attachments.isEmpty()) return
    Text(stringResource(R.string.attachments_title), style = MaterialTheme.typography.labelLarge)
    AttachmentRows(attachments)
}

@Composable
internal fun LinkedAttachmentsButton(attachments: List<Attachment>) {
    if (attachments.isEmpty()) return
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { open = true }) {
        Text(stringResource(R.string.attachments_title))
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(stringResource(R.string.attachments_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    AttachmentRows(attachments)
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.ok)) }
            },
        )
    }
}
