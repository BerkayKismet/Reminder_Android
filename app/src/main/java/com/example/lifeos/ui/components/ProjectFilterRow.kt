package com.example.lifeos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.Project

@Composable
fun ProjectFilterRow(
    projects: List<Project>,
    selectedProjectId: Long?,
    onSelected: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (projects.isEmpty()) return
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        item {
            FilterChip(
                selected = selectedProjectId == null,
                onClick = { onSelected(null) },
                label = { Text(stringResource(R.string.project_filter_all)) },
            )
        }
        items(projects, key = Project::id) { project ->
            FilterChip(
                selected = selectedProjectId == project.id,
                onClick = {
                    onSelected(if (selectedProjectId == project.id) null else project.id)
                },
                label = { Text(project.title) },
            )
        }
    }
}
