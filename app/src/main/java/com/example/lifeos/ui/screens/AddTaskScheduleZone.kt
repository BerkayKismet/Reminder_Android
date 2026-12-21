package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import java.time.ZoneId

@Composable
internal fun AddTaskScheduleZone(state: AddTaskEditorState) {
    var open by rememberSaveable { mutableStateOf(false) }
    val selection = state.scheduleZoneId?.replace('_', ' ')
        ?: stringResource(R.string.schedule_zone_device)
    TextButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.schedule_zone_value, selection))
    }

    if (!open) return
    var query by rememberSaveable { mutableStateOf("") }
    val zones = remember {
        ZoneId.getAvailableZoneIds()
            .filter { '/' in it && !it.startsWith("Etc/") }
            .sorted()
    }
    val matchingZones = remember(zones, query) {
        zones.filter { it.replace('_', ' ').contains(query.trim(), ignoreCase = true) }
    }
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(stringResource(R.string.schedule_zone_title)) },
        text = {
            Column {
                TextButton(onClick = {
                    state.scheduleZoneId = null
                    open = false
                }) {
                    Text(stringResource(R.string.schedule_zone_device))
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.schedule_zone_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.heightIn(max = 240.dp)) {
                    items(matchingZones, key = { it }) { id ->
                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                state.scheduleZoneId = id
                                open = false
                            },
                        ) {
                            Text(id.replace('_', ' '))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { open = false }) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
