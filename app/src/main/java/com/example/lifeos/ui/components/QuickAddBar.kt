package com.example.lifeos.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.TextButton
import com.example.lifeos.ui.QuickAddDraft
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.AssistantSuggestion
import com.example.lifeos.domain.QuickAddParseSummary
import com.example.lifeos.domain.model.RoutineSlot
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

enum class QuickAddPreset {
    TODAY,
    TOMORROW,
    IN_ONE_HOUR
}

@Composable
fun QuickAddBar(
    onQuickAdd: (title: String, date: LocalDate, notificationTime: LocalTime?) -> Unit,
    selectedDate: LocalDate,
    modifier: Modifier = Modifier,
    suggestions: List<AssistantSuggestion> = emptyList(),
    showExamples: Boolean = true,
    onApplyRoutine: (RoutineSlot) -> Unit = {},
    onApplyTemplate: (String) -> Unit = {},
    onExpand: (QuickAddDraft) -> Unit = {},
) {
    var title by rememberSaveable { mutableStateOf("") }
    var preset by rememberSaveable { mutableStateOf(QuickAddPreset.TODAY) }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val voicePrompt = stringResource(R.string.quick_add_hint_nl)
    val voiceUnavailable = stringResource(R.string.quick_add_voice_unavailable)

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.trim()
            .orEmpty()
        if (spoken.isNotEmpty()) {
            title = if (title.isBlank()) spoken else "$title $spoken"
        }
    }

    fun draft(): QuickAddDraft {
        val now = java.time.LocalDateTime.now()
        val hourLater = now.plusHours(1)
        return when (preset) {
            QuickAddPreset.TODAY -> QuickAddDraft(title, selectedDate, null)
            QuickAddPreset.TOMORROW -> QuickAddDraft(title, now.toLocalDate().plusDays(1), null)
            QuickAddPreset.IN_ONE_HOUR ->
                QuickAddDraft(title, hourLater.toLocalDate(), hourLater.toLocalTime())
        }
    }

    fun submit() {
        val entry = draft()
        if (entry.text.isBlank()) return
        onQuickAdd(entry.text.trim(), entry.date, entry.notificationTime)
        title = ""
        focusManager.clearFocus()
    }

    fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.forLanguageTag("tr-TR"))
            putExtra(RecognizerIntent.EXTRA_PROMPT, voicePrompt)
        }
        if (intent.resolveActivity(context.packageManager) == null) {
            Toast.makeText(context, voiceUnavailable, Toast.LENGTH_SHORT).show()
            return
        }
        speechLauncher.launch(intent)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = {
                    Text(
                        text = stringResource(R.string.quick_add_hint_nl),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                shape = MaterialTheme.shapes.large,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        .copy(alpha = 0.35f),
                ),
            )
            IconButton(onClick = ::startVoiceInput) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = stringResource(R.string.quick_add_voice_cd),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(
                onClick = { submit() },
                enabled = title.isNotBlank(),
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.add_task_cd),
                    tint = if (title.isNotBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }

        if (title.isNotBlank()) {
            TextButton(onClick = {
                onExpand(draft())
                title = ""
                focusManager.clearFocus()
            }) {
                Text(stringResource(R.string.quick_add_open_details))
            }
        }

        val parsePreview = remember(title) {
            QuickAddParseSummary.preview(title)
        }
        if (title.isNotBlank() && parsePreview.hasCues) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 2.dp),
            ) {
                items(parsePreview.chipLabels(), key = { it }) { label ->
                    SuggestionChip(
                        onClick = {},
                        label = { Text(label) },
                        enabled = false,
                    )
                }
            }
        } else if (title.isNotBlank() && parsePreview.usedDateFallback) {
            Text(
                text = stringResource(R.string.quick_add_understood_title_only),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp),
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 2.dp),
        ) {
            items(QuickAddPreset.entries) { option ->
                FilterChip(
                    selected = preset == option,
                    onClick = { preset = option },
                    label = {
                        Text(
                            text = when (option) {
                                QuickAddPreset.TODAY -> stringResource(R.string.quick_add_today)
                                QuickAddPreset.TOMORROW ->
                                    stringResource(R.string.quick_add_tomorrow)
                                QuickAddPreset.IN_ONE_HOUR ->
                                    stringResource(R.string.quick_add_in_one_hour)
                            },
                        )
                    },
                )
            }
        }

        if (showExamples && title.isBlank()) {
            val examples = listOf(
                R.string.quick_add_example_doctor,
                R.string.quick_add_example_habit,
                R.string.quick_add_example_context,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.quick_add_examples_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 2.dp),
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(start = 2.dp),
                ) {
                    items(examples, key = { it }) { exampleRes ->
                        val example = stringResource(exampleRes)
                        SuggestionChip(
                            onClick = { title = example },
                            label = { Text(example) },
                        )
                    }
                }
            }
        }

        if (suggestions.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 2.dp),
            ) {
                items(suggestions, key = { it.id }) { suggestion ->
                    val label = when (suggestion) {
                        is AssistantSuggestion.Routine -> when (suggestion.slot) {
                            RoutineSlot.MORNING -> stringResource(R.string.routine_morning)
                            RoutineSlot.EVENING -> stringResource(R.string.routine_evening)
                        }
                        is AssistantSuggestion.Template -> suggestion.label
                    }
                    SuggestionChip(
                        onClick = {
                            when (suggestion) {
                                is AssistantSuggestion.Routine ->
                                    onApplyRoutine(suggestion.slot)
                                is AssistantSuggestion.Template ->
                                    onApplyTemplate(suggestion.templateId)
                            }
                        },
                        label = { Text(label) },
                    )
                }
            }
        }
    }
}
