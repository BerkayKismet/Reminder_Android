package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.SharedTaskAssignment

@Composable
internal fun SharedCompletionDialog(
    taskTitle: String,
    initialMember: String,
    knownMembers: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var member by rememberSaveable { mutableStateOf(initialMember) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.shared_completion_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(taskTitle)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    knownMembers.forEach { name ->
                        FilterChip(
                            selected = member.trim().equals(name, ignoreCase = true),
                            onClick = { member = name },
                            label = { Text(name) },
                        )
                    }
                }
                OutlinedTextField(
                    value = member,
                    onValueChange = { member = it.take(80) },
                    label = { Text(stringResource(R.string.shared_completion_member)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = SharedTaskAssignment.isValidMember(member.trim()),
                onClick = { onConfirm(member.trim()) },
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
