package com.example.lifeos.ui.attachment

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.platform.attachment.AttachmentPreview
import com.example.lifeos.platform.attachment.AttachmentPreviewReader
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun AttachmentPreviewDialog(
    attachment: Attachment,
    initialPage: Int = 0,
    onCropSaved: (Long) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val reader = remember(context) { AttachmentPreviewReader(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var pageIndex by rememberSaveable { mutableIntStateOf(initialPage) }
    var editText by rememberSaveable { mutableStateOf(false) }
    var cropImage by rememberSaveable { mutableStateOf(false) }
    var opening by remember { mutableStateOf(false) }
    var openError by remember { mutableStateOf<Int?>(null) }
    val preview = key(reader, pageIndex) {
        val loaded by produceState<AttachmentPreview?>(null) {
            value = reader.load(attachment, pageIndex)
        }
        loaded
    }
    if (editText) {
        DocumentTextDialog(attachment, pageIndex, onDismiss = { editText = false })
        return
    }
    val currentPage = preview as? AttachmentPreview.Page
    if (cropImage && currentPage?.isImage == true) {
        DocumentCropDialog(attachment, currentPage.bitmap, onCropSaved, onDismiss = { cropImage = false })
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(attachment.displayName, maxLines = 2) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (preview) {
                    null -> Text(stringResource(R.string.attachment_preview_loading))
                    AttachmentPreview.Missing -> Text(stringResource(R.string.attachment_preview_missing))
                    AttachmentPreview.Unreadable -> Text(stringResource(R.string.attachment_preview_unreadable))
                    AttachmentPreview.External -> Text(stringResource(R.string.attachment_preview_external))
                    is AttachmentPreview.Page -> {
                        AttachmentPage(preview, pageIndex) { pageIndex = it }
                        if (preview.isImage) {
                            TextButton(onClick = { cropImage = true }) {
                                Text(stringResource(R.string.document_crop))
                            }
                        }
                    }
                }
                if (currentPage != null || pageIndex in attachment.pageTexts) {
                    TextButton(onClick = { editText = true }) {
                        Text(stringResource(R.string.document_page_text))
                    }
                }
                if (preview == AttachmentPreview.Unreadable && pageIndex > 0) {
                    TextButton(onClick = { pageIndex = 0 }) {
                        Text(stringResource(R.string.document_first_page))
                    }
                }
                openError?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            if (preview == AttachmentPreview.External || preview == AttachmentPreview.Unreadable) {
                val chooserTitle = stringResource(R.string.attachment_preview_open_with)
                TextButton(
                    enabled = !opening,
                    onClick = {
                        opening = true
                        openError = null
                        scope.launch {
                            try {
                                val intent = reader.externalViewIntent(attachment)
                                if (intent == null) {
                                    openError = R.string.attachment_preview_missing
                                } else {
                                    context.startActivity(Intent.createChooser(intent, chooserTitle))
                                }
                            } catch (cancellation: CancellationException) {
                                throw cancellation
                            } catch (_: IOException) {
                                openError = R.string.attachment_preview_open_failed
                            } catch (_: RuntimeException) {
                                openError = R.string.attachment_preview_open_failed
                            } finally {
                                opening = false
                            }
                        }
                    },
                ) {
                    Text(chooserTitle)
                }
            }
        },
    )
}

@Composable
private fun AttachmentPage(preview: AttachmentPreview.Page, index: Int, onPageChange: (Int) -> Unit) {
    val pageLabel = if (preview.pageCount > 1) {
        stringResource(R.string.attachment_preview_page, index + 1, preview.pageCount)
    } else {
        stringResource(R.string.attachment_preview_image)
    }
    Image(
        bitmap = remember(preview.bitmap) { preview.bitmap.asImageBitmap() },
        contentDescription = pageLabel,
        modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
    )
    if (preview.pageCount > 1) {
        Text(pageLabel, Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(enabled = index > 0, onClick = { onPageChange(index - 1) }) {
                Text(stringResource(R.string.attachment_preview_previous))
            }
            TextButton(enabled = index + 1 < preview.pageCount, onClick = { onPageChange(index + 1) }) {
                Text(stringResource(R.string.attachment_preview_next))
            }
        }
    }
}
