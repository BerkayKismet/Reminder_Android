package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.lifeos.domain.model.Task
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.PlaceKind
import com.example.lifeos.ui.components.CatalogListScaffold
import com.example.lifeos.ui.components.EmptyState

@Composable
fun PlacesScreen(
    places: List<Place>,
    onBack: () -> Unit,
    onUpsertPlace: (Place) -> Unit,
    onArchivePlace: (Long) -> Unit,
    onCaptureCoordinates: (String) -> Unit,
    modifier: Modifier = Modifier,
    selectedPlaceKey: String? = null,
    activeTasks: List<Task> = emptyList(),
    onClearCoordinates: (String) -> Unit = {},
) {
    var editing by remember { mutableStateOf<Place?>(null) }
    var isAdding by remember { mutableStateOf(value = false) }

    val visiblePlaces = places.filter { selectedPlaceKey == null || it.key == selectedPlaceKey }
    var pendingPlaceKey by rememberSaveable { mutableStateOf<String?>(null) }
    var clearLocation by rememberSaveable { mutableStateOf(false) }
    val pendingPlace = visiblePlaces.firstOrNull { it.key == pendingPlaceKey }
    if (pendingPlace != null) {
        val affected = activeTasks.filter {
            it.placeKey == pendingPlace.key && it.hasLocationContextTrigger &&
                !it.isCompleted && !it.isArchived && !it.isSkipped
        }
        AlertDialog(
            onDismissRequest = { pendingPlaceKey = null },
            title = {
                Text(stringResource(
                    if (clearLocation) R.string.place_clear_location
                    else R.string.place_change_location,
                ))
            },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(pendingPlace.label)
                    Text(stringResource(R.string.place_affected_reminders, affected.size))
                    affected.forEach { Text(it.title) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (clearLocation) onClearCoordinates(pendingPlace.key)
                    else onCaptureCoordinates(pendingPlace.key)
                    pendingPlaceKey = null
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingPlaceKey = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    CatalogListScaffold(
        title = stringResource(R.string.places_title),
        onBack = onBack,
        isEmpty = visiblePlaces.isEmpty(),
        emptyContent = {
            EmptyState(
                title = stringResource(R.string.places_empty),
                subtitle = stringResource(R.string.places_empty_hint),
                icon = Icons.Outlined.Place,
            )
        },
        modifier = modifier,
        onAdd = if (selectedPlaceKey == null) ({ isAdding = true }) else null,
        addContentDescription = stringResource(R.string.add_place_cd),
    ) {
        items(visiblePlaces, key = Place::id) { place ->
            PlaceCard(
                place = place,
                onEdit = { editing = place },
                onArchive = { onArchivePlace(place.id) },
                onClearCoordinates = if (place.kind != PlaceKind.CUSTOM && place.hasCoordinates) {
                    {
                        clearLocation = true
                        pendingPlaceKey = place.key
                    }
                } else null,
            ) {
                clearLocation = false
                pendingPlaceKey = place.key
            }
        }
    }

    if (isAdding || (editing != null)) {
        PlaceEditorDialog(
            initial = editing,
            onDismiss = {
                isAdding = false
                editing = null
            },
        ) { place ->
            onUpsertPlace(place)
            isAdding = false
            editing = null
        }
    }
}

@Composable
private fun PlaceCard(
    place: Place,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onClearCoordinates: (() -> Unit)?,
    onCapture: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(place.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = placeKindLabel(place.kind),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (place.hasCoordinates) {
                            stringResource(R.string.place_coords_set)
                        } else {
                            stringResource(R.string.place_coords_missing)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row {
                    IconButton(onClick = onCapture) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = stringResource(R.string.place_capture_cd),
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.edit_place_cd),
                        )
                    }
                    if (onClearCoordinates != null) {
                        IconButton(onClick = onClearCoordinates) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.place_clear_location),
                            )
                        }
                    }
                    if (place.kind == PlaceKind.CUSTOM) {
                        IconButton(onClick = onArchive) {
                            Icon(
                                imageVector = Icons.Default.Archive,
                                contentDescription = stringResource(R.string.archive_place_cd),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceEditorDialog(
    initial: Place?,
    onDismiss: () -> Unit,
    onSave: (Place) -> Unit,
) {
    var label by remember(initial?.id) {
        mutableStateOf(initial?.label.orEmpty())
    }
    val isCustom = (initial == null) || (initial.kind == PlaceKind.CUSTOM)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (initial == null) R.string.add_place_title else R.string.edit_place_title,
                ),
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.place_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = isCustom,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.place_editor_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = label.trim()
                    if (trimmed.isEmpty()) return@Button
                    onSave(
                        Place(
                            id = initial?.id ?: 0L,
                            key = initial?.key ?: "custom_pending",
                            label = trimmed,
                            kind = initial?.kind ?: PlaceKind.CUSTOM,
                            latitude = initial?.latitude,
                            longitude = initial?.longitude,
                            radiusMeters = initial?.radiusMeters ?: 150,
                            createdAt = initial?.createdAt ?: System.currentTimeMillis(),
                            isArchived = initial?.isArchived ?: false,
                        ),
                    )
                },
                enabled = label.trim().isNotEmpty(),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun placeKindLabel(kind: PlaceKind): String = stringResource(
    when (kind) {
        PlaceKind.HOME -> R.string.context_place_home
        PlaceKind.WORK -> R.string.context_place_work
        PlaceKind.CUSTOM -> R.string.place_kind_custom
    },
)
