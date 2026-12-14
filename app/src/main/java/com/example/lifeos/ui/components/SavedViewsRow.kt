package com.example.lifeos.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.SavedViewRules
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.SavedView

@Composable
fun SavedViewsRow(
    views: List<SavedView>,
    activeViewId: String?,
    canSaveCurrent: Boolean,
    onSaveClick: () -> Unit,
    onApply: (SavedView) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (views.isEmpty() && !canSaveCurrent) return

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = PaddingValues(horizontal = 4.dp),
    ) {
        if (canSaveCurrent) {
            item(key = "save") {
                FilterChip(
                    selected = false,
                    onClick = onSaveClick,
                    label = { Text(stringResource(R.string.saved_view_save)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdd,
                            contentDescription = null,
                        )
                    },
                )
            }
        }
        items(views, key = SavedView::id) { view ->
            FilterChip(
                selected = activeViewId == view.id,
                onClick = { onApply(view) },
                label = { Text(view.name) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Bookmark,
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(
                            R.string.saved_view_delete_cd,
                            view.name,
                        ),
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onDelete(view.id) },
                    )
                },
            )
        }
    }
}

@Composable
fun SaveSavedViewDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    val normalized = remember(name) { SavedViewRules.normalizeName(name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.saved_view_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.saved_view_dialog_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(SavedViewRules.MAX_NAME_LENGTH)
                    },
                    singleLine = true,
                    label = { Text(stringResource(R.string.saved_view_name_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { normalized?.let(onConfirm) },
                enabled = normalized != null,
            ) {
                Text(stringResource(R.string.saved_view_save_confirm))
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
fun PlaceFilterRow(
    places: List<Place>,
    selectedPlaceKey: String?,
    onPlaceSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (places.isEmpty()) return
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
    ) {
        item(key = "all_places") {
            FilterChip(
                selected = selectedPlaceKey == null,
                onClick = { onPlaceSelected(null) },
                label = { Text(stringResource(R.string.place_filter_all)) },
            )
        }
        items(places, key = Place::key) { place ->
            val selected = SavedViewRules.normalizePlaceKey(selectedPlaceKey) ==
                SavedViewRules.normalizePlaceKey(place.key)
            FilterChip(
                selected = selected,
                onClick = {
                    onPlaceSelected(if (selected) null else place.key)
                },
                label = { Text(place.label) },
            )
        }
    }
}

@Composable
fun DurationFilterRow(
    selectedMaxMinutes: Int?,
    onSelected: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
    ) {
        item(key = "all_durations") {
            FilterChip(
                selected = selectedMaxMinutes == null,
                onClick = { onSelected(null) },
                label = { Text(stringResource(R.string.duration_filter_all)) },
            )
        }
        items(SavedViewRules.DURATION_PRESETS_MINUTES, key = { it }) { minutes ->
            FilterChip(
                selected = selectedMaxMinutes == minutes,
                onClick = {
                    onSelected(if (selectedMaxMinutes == minutes) null else minutes)
                },
                label = {
                    Text(stringResource(R.string.duration_filter_max, minutes))
                },
            )
        }
    }
}
