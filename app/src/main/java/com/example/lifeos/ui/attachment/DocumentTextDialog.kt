package com.example.lifeos.ui.attachment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.lifeos.R
import com.example.lifeos.domain.model.Attachment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun DocumentTextDialog(
    attachment: Attachment,
    page: Int,
    onDismiss: () -> Unit,
    viewModel: DocumentToolsViewModel = hiltViewModel(),
) {
    val scope = rememberCoroutineScope()
    var draft by rememberSaveable { mutableStateOf(attachment.pageTexts[page].orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<Int?>(null) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.document_page_text_title, page + 1)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text(stringResource(R.string.document_page_text)) },
                    enabled = !busy,
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(enabled = !busy, onClick = {
                    busy = true
                    message = null
                    scope.launch {
                        try {
                            val recognized = viewModel.recognize(attachment, page)
                            if (recognized.isBlank()) {
                                message = R.string.document_read_empty
                            } else {
                                draft = recognized
                            }
                        } catch (cancellation: CancellationException) {
                            throw cancellation
                        } catch (_: Exception) {
                            message = R.string.document_read_error
                        } finally {
                            busy = false
                        }
                    }
                }) { Text(stringResource(R.string.document_recognize)) }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                message?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                busy = true
                message = null
                scope.launch {
                    try {
                        if (viewModel.saveText(attachment, page, draft)) {
                            onDismiss()
                        } else {
                            message = R.string.document_save_error
                        }
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (_: Exception) {
                        message = R.string.document_save_error
                    } finally {
                        busy = false
                    }
                }
            }) { Text(stringResource(R.string.document_save)) }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text(stringResource(R.string.document_cancel))
            }
        },
    )
}
