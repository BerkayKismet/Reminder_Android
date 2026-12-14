package com.example.lifeos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.MultilineAddMode
import com.example.lifeos.domain.MultilineAddPreview
import com.example.lifeos.domain.MultilineAddRules

@Composable
fun MultilineAddPreviewPanel(
    preview: MultilineAddPreview,
    onPreviewChange: (MultilineAddPreview) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.multiline_add_preview_title),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            text = stringResource(R.string.multiline_add_preview_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = preview.mode == MultilineAddMode.SEPARATE_TASKS,
                onClick = {
                    onPreviewChange(
                        MultilineAddRules.setMode(preview, MultilineAddMode.SEPARATE_TASKS),
                    )
                },
                label = { Text(stringResource(R.string.multiline_add_mode_separate)) },
            )
            FilterChip(
                selected = preview.mode == MultilineAddMode.CHECKLIST,
                onClick = {
                    onPreviewChange(
                        MultilineAddRules.setMode(preview, MultilineAddMode.CHECKLIST),
                    )
                },
                label = { Text(stringResource(R.string.multiline_add_mode_checklist)) },
            )
        }
        if (preview.mode == MultilineAddMode.CHECKLIST && preview.usableTitles.size >= 2) {
            Text(
                text = stringResource(R.string.multiline_add_checklist_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 280.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            preview.lines.forEachIndexed { index, line ->
                val label = when {
                    preview.mode == MultilineAddMode.CHECKLIST && index == 0 ->
                        stringResource(R.string.multiline_add_line_title)
                    preview.mode == MultilineAddMode.CHECKLIST ->
                        stringResource(R.string.multiline_add_line_item, index)
                    else ->
                        stringResource(R.string.multiline_add_line_task, index + 1)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    OutlinedTextField(
                        value = line.text,
                        onValueChange = { value ->
                            onPreviewChange(
                                MultilineAddRules.updateLine(preview, line.id, value),
                            )
                        },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text(label) },
                        isError = !line.isUsable,
                        supportingText = if (!line.isUsable) {
                            {
                                Text(stringResource(R.string.multiline_add_line_blank))
                            }
                        } else {
                            null
                        },
                    )
                    IconButton(
                        onClick = {
                            onPreviewChange(MultilineAddRules.removeLine(preview, line.id))
                        },
                        enabled = preview.lines.size > 1,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.multiline_add_remove_line),
                        )
                    }
                }
            }
        }
        val usableCount = preview.usableTitles.size
        Text(
            text = pluralStringResource(
                R.plurals.multiline_add_ready_count,
                usableCount,
                usableCount,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.multiline_add_cancel))
            }
            TextButton(
                onClick = onConfirm,
                enabled = preview.canConfirm,
            ) {
                Text(stringResource(R.string.multiline_add_confirm))
            }
        }
    }
}
