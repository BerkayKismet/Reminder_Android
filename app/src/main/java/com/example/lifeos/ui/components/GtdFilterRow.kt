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
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.Project

@Composable
fun GtdFilterRow(
    selected: GtdStatus?,
    onSelected: (GtdStatus?) -> Unit,
    modifier: Modifier = Modifier,
) {
    data class Option(val status: GtdStatus?, val labelRes: Int)

    val options = buildList {
        add(Option(null, R.string.gtd_filter_all))
        GtdStatus.entries.forEach { status ->
            add(
                Option(
                    status = status,
                    labelRes = when (status) {
                        GtdStatus.INBOX -> R.string.gtd_inbox
                        GtdStatus.NEXT -> R.string.gtd_next
                        GtdStatus.WAITING -> R.string.gtd_waiting
                        GtdStatus.SOMEDAY -> R.string.gtd_someday
                    },
                ),
            )
        }
    }
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(options, key = { it.status?.name ?: "all" }) { option ->
            FilterChip(
                selected = selected == option.status,
                onClick = { onSelected(option.status) },
                label = { Text(stringResource(option.labelRes)) },
            )
        }
    }
}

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
