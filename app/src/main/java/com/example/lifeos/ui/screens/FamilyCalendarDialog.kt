package com.example.lifeos.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lifeos.R
import com.example.lifeos.domain.model.BusyMinutes
import com.example.lifeos.domain.model.FamilyCalendar
import com.example.lifeos.domain.model.FamilyCalendarDay
import com.example.lifeos.domain.model.FamilyCalendarResponse
import com.example.lifeos.domain.model.SharedList
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
internal fun FamilyCalendarDialog(list: SharedList, onDismiss: () -> Unit) {
    val sharingId = list.sharingId ?: return
    val viewModel: FamilyCalendarViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var dateText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val date = LocalDate.parse(dateText)
    val day = FamilyCalendarDay(date, ZoneId.systemDefault())
    var pickDate by rememberSaveable { mutableStateOf(false) }
    var roster by rememberSaveable { mutableStateOf("") }
    var member by rememberSaveable { mutableStateOf("") }
    var selected by remember(day) { mutableStateOf(emptySet<BusyMinutes>()) }
    var confirmExport by remember { mutableStateOf(false) }
    val matches = state.day == day && state.sharingId == sharingId
    val candidates = state.candidates.takeIf { matches }.orEmpty()
    val responses = state.responses.takeIf { matches }.orEmpty()
    val enabled = matches && !state.busy
    val validMember = member.trim().let { it.length in 1..80 && it.none(Char::isISOControl) }
    val dateLabel = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.open(list.id, day, it.toString()) }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        viewModel.save(uri?.toString())
    }
    LaunchedEffect(list.id, sharingId, day) {
        val current = viewModel.state.value
        if (current.day != day || current.sharingId != sharingId) viewModel.load(list.id, sharingId, day)
    }

    val close = {
        viewModel.close()
        onDismiss()
    }
    AlertDialog(
        onDismissRequest = { if (!state.busy) close() },
        title = { Text(stringResource(R.string.family_calendar_title)) },
        text = {
            Column(
                Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(list.displayName)
                TextButton(onClick = { pickDate = true }, enabled = enabled) {
                    Text(stringResource(R.string.family_calendar_date, dateLabel, day.zone.id))
                }
                state.message?.takeIf { matches }?.let { Text(stringResource(it)) }
                if (state.busy || !matches) Text(stringResource(R.string.family_calendar_loading))
                TextButton(onClick = {
                    selected = emptySet()
                    viewModel.load(list.id, sharingId, day)
                }, enabled = enabled) {
                    Text(stringResource(R.string.family_calendar_refresh))
                }
                Text(stringResource(R.string.family_calendar_share_heading), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.family_calendar_privacy))
                OutlinedTextField(
                    value = member,
                    onValueChange = { member = it },
                    label = { Text(stringResource(R.string.family_calendar_name)) },
                    singleLine = true,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                )
                for (interval in candidates) {
                    val checked = interval in selected
                    Row(
                        modifier = Modifier.fillMaxWidth().toggleable(
                            value = checked,
                            enabled = enabled,
                            role = Role.Checkbox,
                            onValueChange = { selected = if (it) selected + interval else selected - interval },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
                        Text(interval.label())
                    }
                }
                TextButton(
                    onClick = { confirmExport = true },
                    enabled = enabled && validMember && selected.size <= 1440 &&
                        state.message != R.string.family_calendar_load_failed,
                ) { Text(stringResource(R.string.family_calendar_share)) }
                Text(stringResource(R.string.family_calendar_common), style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = roster,
                    onValueChange = { roster = it },
                    label = { Text(stringResource(R.string.family_calendar_members)) },
                    supportingText = { Text(stringResource(R.string.family_calendar_members_hint)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    onClick = { open.launch(arrayOf("application/json", "application/octet-stream")) },
                    enabled = enabled,
                ) { Text(stringResource(R.string.family_calendar_open)) }
                FamilyCalendarResults(roster, responses, day.zone)
            }
        },
        confirmButton = {
            TextButton(onClick = close, enabled = !state.busy) { Text(stringResource(R.string.ok)) }
        },
    )
    if (pickDate) {
        PlanAvailabilityDatePicker(
            date = date,
            onDateChange = {
                dateText = it.toString()
                pickDate = false
            },
            onClose = { pickDate = false },
        )
    }
    if (confirmExport) {
        val hours = candidates.filter { it in selected }
        AlertDialog(
            onDismissRequest = { confirmExport = false },
            title = { Text(stringResource(R.string.family_calendar_share)) },
            text = {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.family_calendar_export_for, member.trim(), dateLabel))
                    if (hours.isEmpty()) Text(stringResource(R.string.family_calendar_empty_export))
                    hours.forEach { Text(it.label()) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.prepare(list.id, sharingId, day, member.trim(), hours)
                    confirmExport = false
                    save.launch("lifeos-mesguliyet-${day.date}.json")
                }) { Text(stringResource(R.string.family_calendar_save)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmExport = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun FamilyCalendarResults(roster: String, responses: List<FamilyCalendarResponse>, zone: ZoneId) {
    val expected = FamilyCalendar.members(roster)
    val replies = responses.associateBy { FamilyCalendar.memberKey(it.member) }
    val common = FamilyCalendar.commonFree(expected, responses)
    val timestamp = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withZone(zone)
    for (name in (expected + responses.map { it.member }).distinctBy(FamilyCalendar::memberKey)) {
        val reply = replies[FamilyCalendar.memberKey(name)]
        Text(
            if (reply == null) stringResource(R.string.family_calendar_missing, name)
            else stringResource(R.string.family_calendar_timestamp, name, timestamp.format(reply.updatedAt)),
        )
    }
    when {
        common == null -> Text(stringResource(R.string.family_calendar_waiting))
        common.isEmpty() -> Text(stringResource(R.string.family_calendar_no_free))
        else -> common.forEach { Text(it.label()) }
    }
}

private fun BusyMinutes.label(): String {
    fun time(minutes: Int) = String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60)
    return "${time(start)} – ${time(end)}"
}
