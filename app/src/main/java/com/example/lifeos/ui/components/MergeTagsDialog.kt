package com.example.lifeos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.TaskTagRules

@Composable
fun MergeTagsDialog(
    availableTags: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (from: String, into: String) -> Unit,
) {
    var fromTag by remember { mutableStateOf<String?>(null) }
    var intoTag by remember { mutableStateOf<String?>(null) }
    val canMerge = fromTag != null &&
        intoTag != null &&
        TaskTagRules.identityKey(fromTag!!) != TaskTagRules.identityKey(intoTag!!)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tag_merge_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.tag_merge_from_label))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    availableTags.forEach { tag ->
                        FilterChip(
                            selected = fromTag?.let {
                                TaskTagRules.identityKey(it) == TaskTagRules.identityKey(tag)
                            } == true,
                            onClick = { fromTag = tag },
                            label = { Text(tag) },
                        )
                    }
                }
                Text(stringResource(R.string.tag_merge_into_label))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                ) {
                    availableTags.forEach { tag ->
                        FilterChip(
                            selected = intoTag?.let {
                                TaskTagRules.identityKey(it) == TaskTagRules.identityKey(tag)
                            } == true,
                            onClick = { intoTag = tag },
                            label = { Text(tag) },
                        )
                    }
                }
                Text(stringResource(R.string.tag_merge_hint))
            }
        },
        confirmButton = {
            TextButton(
                enabled = canMerge,
                onClick = {
                    val from = fromTag ?: return@TextButton
                    val into = intoTag ?: return@TextButton
                    onConfirm(from, into)
                },
            ) {
                Text(stringResource(R.string.tag_merge_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
