package com.example.lifeos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.PlaceOuting
import com.example.lifeos.domain.eventFirstDate
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.TimeBlockPlanner
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun PlaceOutingDialog(
    places: List<Place>,
    selectedPlaceKey: String?,
    outing: PlaceOuting,
    onSelectPlace: (String) -> Unit,
    onSetPreparation: (Long, Boolean) -> Unit,
    onOpenRecord: (Task) -> Unit,
    onDismiss: () -> Unit,
) {
    val preparationIds = outing.preparations.mapTo(mutableSetOf()) { it.id }
    val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    val timeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.place_outing_title)) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    if (places.isEmpty()) {
                        Text(stringResource(R.string.place_outing_no_places))
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            places.forEach { place ->
                                FilterChip(
                                    selected = place.key == selectedPlaceKey,
                                    onClick = { onSelectPlace(place.key) },
                                    label = { Text(place.label) },
                                )
                            }
                        }
                    }
                }
                item { Text(stringResource(R.string.place_outing_preparations), style = MaterialTheme.typography.titleSmall) }
                if (outing.preparations.isEmpty()) {
                    item { Text(stringResource(R.string.place_outing_no_preparations)) }
                }
                items(outing.preparations, key = { "prep_${it.id}" }) { task ->
                    val placeLabel = places.firstOrNull { it.key == task.placeKey }?.label ?: task.placeLabel
                    if (placeLabel != null) Text(placeLabel, style = MaterialTheme.typography.labelMedium)
                    PlaceOutingWorkRow(task, true, onSetPreparation, onOpenRecord)
                }
                if (selectedPlaceKey != null) {
                    item { Text(stringResource(R.string.place_outing_open_work), style = MaterialTheme.typography.titleSmall) }
                    if (outing.openWork.isEmpty()) {
                        item { Text(stringResource(R.string.place_outing_no_work)) }
                    }
                    items(outing.openWork, key = { "work_${it.id}" }) { task ->
                        PlaceOutingWorkRow(task, task.id in preparationIds, onSetPreparation, onOpenRecord)
                    }
                    item { Text(stringResource(R.string.place_outing_events), style = MaterialTheme.typography.titleSmall) }
                    if (outing.events.isEmpty()) {
                        item { Text(stringResource(R.string.place_outing_no_events)) }
                    }
                    items(outing.events, key = { "event_${it.id}" }) { event ->
                        TextButton(onClick = { onOpenRecord(event) }) { Text(event.title) }
                        val date = event.eventFirstDate()?.format(dateFormatter).orEmpty()
                        val time = TimeBlockPlanner.timedBlockStart(event)?.format(timeFormatter)
                        Text(
                            text = if (time == null) date else stringResource(R.string.place_outing_event_time, date, time),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.place_outing_close)) }
        },
    )
}

@Composable
private fun PlaceOutingWorkRow(
    task: Task,
    prepared: Boolean,
    onSetPreparation: (Long, Boolean) -> Unit,
    onOpenRecord: (Task) -> Unit,
) {
    TextButton(onClick = { onOpenRecord(task) }) { Text(task.title) }
    FilterChip(
        selected = prepared,
        onClick = { onSetPreparation(task.id, !prepared) },
        label = {
            Text(stringResource(if (prepared) R.string.place_outing_prepared else R.string.place_outing_add))
        },
    )
}
