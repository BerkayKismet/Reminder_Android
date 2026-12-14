package com.example.lifeos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.TaskTagRules

@Composable
fun TagFilterRow(
    availableTags: List<String>,
    selectedTags: Set<String>,
    onTagToggled: (String) -> Unit,
    onClearFilter: () -> Unit,
    onMergeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (availableTags.isEmpty()) return

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
    ) {
        item {
            TextButton(onClick = onClearFilter) {
                Text(stringResource(R.string.tag_filter_all))
            }
        }
        items(availableTags, key = { TaskTagRules.identityKey(it) }) { tag ->
            val selected = selectedTags.any {
                TaskTagRules.identityKey(it) == TaskTagRules.identityKey(tag)
            }
            FilterChip(
                selected = selected,
                onClick = { onTagToggled(tag) },
                label = { Text(tag) },
            )
        }
        if (availableTags.size >= 2) {
            item {
                TextButton(onClick = onMergeClick) {
                    Text(stringResource(R.string.tag_merge_action))
                }
            }
        }
        if (selectedTags.isNotEmpty()) {
            item {
                TextButton(onClick = onClearFilter) {
                    Text(stringResource(R.string.tag_filter_clear))
                }
            }
        }
    }
}
