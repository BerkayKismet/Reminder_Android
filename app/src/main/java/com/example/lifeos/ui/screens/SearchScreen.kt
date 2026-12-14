package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.GlobalSearchHit
import com.example.lifeos.domain.GlobalSearchHitType
import com.example.lifeos.domain.GlobalSearchMatcher

@Composable
fun SearchScreen(
    search: (String) -> List<GlobalSearchHit>,
    onBack: () -> Unit,
    onHit: (GlobalSearchHit) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showAllHits by rememberSaveable(query) { mutableStateOf(false) }
    val hits = search(query)
    val visibleHits = if (showAllHits) {
        hits
    } else {
        hits.take(GlobalSearchMatcher.INITIAL_VISIBLE_HITS)
    }
    val hasMoreHits = hits.size > GlobalSearchMatcher.INITIAL_VISIBLE_HITS && !showAllHits
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.search_cd)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.global_search_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            if (hits.isEmpty() && query.isNotBlank()) {
                Text(stringResource(R.string.global_search_empty), Modifier.padding(16.dp))
            }
            LazyColumn {
                items(visibleHits, key = { "${it.type}:${it.id}:${it.title}" }) { hit ->
                    TextButton(
                        onClick = { onHit(hit) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = hitLabel(hit),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                if (hasMoreHits) {
                    item(key = "show-more") {
                        TextButton(
                            onClick = { showAllHits = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                stringResource(
                                    R.string.global_search_show_more,
                                    hits.size - GlobalSearchMatcher.INITIAL_VISIBLE_HITS,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun hitLabel(hit: GlobalSearchHit): String {
    val typeLabel = when (hit.type) {
        GlobalSearchHitType.PLACE -> stringResource(R.string.global_search_type_place)
        GlobalSearchHitType.SHARED_LIST -> stringResource(R.string.global_search_type_list)
        GlobalSearchHitType.SUBTASK -> stringResource(R.string.global_search_type_subtask)
        GlobalSearchHitType.ATTACHMENT -> stringResource(R.string.global_search_type_attachment)
        GlobalSearchHitType.COMMAND -> null
        GlobalSearchHitType.TASK,
        GlobalSearchHitType.PERSON,
        GlobalSearchHitType.ASSET,
        GlobalSearchHitType.PROJECT,
        GlobalSearchHitType.GOAL,
        GlobalSearchHitType.CATEGORY,
        -> null
    }
    return buildString {
        if (typeLabel != null) {
            append(typeLabel)
            append(" · ")
        }
        append(hit.title)
        if (hit.subtitle != null && hit.type != GlobalSearchHitType.COMMAND) {
            append(" · ")
            append(hit.subtitle)
        }
    }
}
