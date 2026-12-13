package com.example.lifeos.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.lifeos.R

@Composable
fun StarredFilterRow(
    showStarredOnly: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ToggleFilterRow(
        label = stringResource(R.string.starred_label),
        chipLabel = stringResource(R.string.starred_only),
        selected = showStarredOnly,
        selectedIcon = Icons.Filled.Star,
        unselectedIcon = Icons.Filled.StarBorder,
        onToggle = onToggle,
        modifier = modifier,
    )
}
