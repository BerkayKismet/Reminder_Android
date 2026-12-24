package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.FamilyBoardItem
import com.example.lifeos.domain.model.SharedTaskAssignment
import java.time.LocalDate

@Composable
internal fun FamilyAssignmentDialog(
    item: FamilyBoardItem,
    today: LocalDate,
    knownMembers: List<String>,
    busy: Boolean,
    message: Int?,
    onDismiss: () -> Unit,
    onSave: (SharedTaskAssignment?) -> Unit,
) {
    val original = item.task.sharedAssignment
    val week = SharedTaskAssignment.weekOf(today)
    var weekly by rememberSaveable(original) { mutableStateOf(original?.startWeek != null) }
    var names by rememberSaveable(original) { mutableStateOf(original?.members.orEmpty().joinToString("\n")) }
    var handoffMode by rememberSaveable(original) { mutableStateOf(false) }
    var handoffMember by rememberSaveable(original) { mutableStateOf(original?.assigneeOn(today)) }
    val members = names.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
    val candidate = remember(original, members, weekly, week, handoffMode, handoffMember) {
        runCatching {
            when {
                handoffMode -> {
                    val rotation = checkNotNull(original)
                    val member = checkNotNull(handoffMember)
                    val regular = rotation.copy(handoff = null)
                    if (regular.assigneeOn(today) == member) regular
                    else rotation.copy(handoff = SharedTaskAssignment.WeeklyHandoff(week, member))
                }
                members.isEmpty() && !weekly -> null
                weekly -> if (original?.startWeek != null && original.members == members) original
                    else SharedTaskAssignment(members, week)
                else -> SharedTaskAssignment(members)
            }
        }
    }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(item.task.title) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (handoffMode && original != null) {
                    Text(stringResource(R.string.family_assignment_handoff_hint))
                    for (member in original.members) {
                        FilterChip(
                            selected = member == handoffMember,
                            onClick = { handoffMember = member },
                            enabled = !busy,
                            label = { Text(member) },
                        )
                    }
                    TextButton(onClick = { handoffMode = false }, enabled = !busy) {
                        Text(stringResource(R.string.family_assignment_edit))
                    }
                } else {
                    TextButton(onClick = {
                        weekly = !weekly
                        if (!weekly) names = members.firstOrNull().orEmpty()
                    }, enabled = !busy) {
                        Text(stringResource(if (weekly) R.string.family_assignment_fixed else R.string.family_assignment_weekly))
                    }
                    OutlinedTextField(
                        value = names,
                        onValueChange = { names = it.take(1_620) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(if (weekly) R.string.family_assignment_order else R.string.family_assignment_name)) },
                        supportingText = {
                            if (weekly) Text(stringResource(R.string.family_assignment_order_hint))
                        },
                        enabled = !busy,
                        singleLine = !weekly,
                        maxLines = if (weekly) 5 else 1,
                    )
                    if (knownMembers.isNotEmpty()) {
                        FamilyMemberMenu(stringResource(R.string.family_assignment_choose), knownMembers, !busy) { member ->
                            names = if (!weekly) member else (members + member)
                                .distinctBy { it.lowercase() }.joinToString("\n")
                        }
                    }
                    if (original?.startWeek != null && week >= original.startWeek) {
                        TextButton(onClick = { handoffMode = true }, enabled = !busy) {
                            Text(stringResource(R.string.family_assignment_handoff))
                        }
                    }
                    if (original != null) {
                        TextButton(onClick = { onSave(null) }, enabled = !busy) {
                            Text(stringResource(R.string.family_assignment_clear))
                        }
                    }
                }
                if (message != null) Text(stringResource(message), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(candidate.getOrThrow()) }, enabled = !busy && candidate.isSuccess) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
internal fun FamilyMemberMenu(label: String, options: List<String>, enabled: Boolean = true, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }, enabled = enabled) { Text(label) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { name ->
                DropdownMenuItem(text = { Text(name) }, onClick = {
                    expanded = false
                    onSelect(name)
                })
            }
        }
    }
}
