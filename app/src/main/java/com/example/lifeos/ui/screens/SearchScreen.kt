package com.example.lifeos.ui.screens

import com.example.lifeos.domain.WorkAvailability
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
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
import com.example.lifeos.domain.PlanInterval
import com.example.lifeos.domain.SearchQuestion
import com.example.lifeos.domain.SearchQuestionRules
import com.example.lifeos.domain.SearchMoveCommandRules
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.PlanBlockMove
import java.time.LocalDate

@Composable
fun SearchScreen(
    search: (String) -> List<GlobalSearchHit>,
    onBack: () -> Unit,
    onHit: (GlobalSearchHit) -> Unit,
    tasks: List<Task>,
    people: List<Person>,
    workAvailability: WorkAvailability = WorkAvailability(),
    onOpenWaitingTask: (Task) -> Unit,
    onOpenSlot: (PlanInterval, Int) -> Unit,
    projectTitles: Map<Long, String>,
    snackbarHostState: SnackbarHostState,
    onMove: (PlanBlockMove) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showAllHits by rememberSaveable(query) { mutableStateOf(false) }
    val today = LocalDate.now()
    val question = remember(query, today) { SearchQuestionRules.parse(query, today) }
    val move = remember(query, today) { SearchMoveCommandRules.parse(query, today) }
    val hits = if (question == null && move == null) search(query) else emptyList()
    val visibleHits = if (showAllHits) {
        hits
    } else {
        hits.take(GlobalSearchMatcher.INITIAL_VISIBLE_HITS)
    }
    val hasMoreHits = hits.size > GlobalSearchMatcher.INITIAL_VISIBLE_HITS && !showAllHits
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
            if (query.isBlank()) {
                val examples = listOf(
                    R.string.search_example_waiting,
                    R.string.search_example_availability,
                    R.string.search_example_move,
                )
                examples.forEach { example ->
                    val label = stringResource(example)
                    TextButton(onClick = { query = label }, modifier = Modifier.fillMaxWidth()) {
                        Text(label, Modifier.fillMaxWidth())
                    }
                }
            }
            if (move != null) {
                key(query, move) {
                    SearchMoveResults(move, tasks, projectTitles, onMove)
                }
                return@Column
            }
            if (question != null) {
                key(query, question) {
                    when (question) {
                        is SearchQuestion.Waiting ->
                            WaitingQuestionResults(question, tasks, people, onOpenWaitingTask)
                        is SearchQuestion.Availability ->
                            AvailabilityQuestionResults(question, tasks, onOpenSlot, workAvailability)
                    }
                }
                return@Column
            }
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
