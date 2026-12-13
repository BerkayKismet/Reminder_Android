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

@Composable
fun SearchScreen(
    search: (String) -> List<GlobalSearchHit>,
    onBack: () -> Unit,
    onHit: (GlobalSearchHit) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val hits = search(query)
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
                items(hits, key = { "${it.type}:${it.id}" }) { hit ->
                    TextButton(
                        onClick = { onHit(hit) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (hit.subtitle != null && hit.type != GlobalSearchHitType.COMMAND) {
                                "${hit.title} · ${hit.subtitle}"
                            } else {
                                hit.title
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
