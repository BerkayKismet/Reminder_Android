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
import com.example.lifeos.domain.MultilineAddMode
import com.example.lifeos.domain.MultilineAddPreview
import com.example.lifeos.domain.MultilineAddRules
import com.example.lifeos.domain.QuickAddCueKind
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
    onQuickAdd: (
        title: String,
        date: LocalDate,
        notificationTime: LocalTime?,
        ignoredCueKinds: Set<String>,
    ) -> Unit,
    selectedDate: LocalDate,
    modifier: Modifier = Modifier,
    suggestions: List<AssistantSuggestion> = emptyList(),
    showExamples: Boolean = true,
    onApplyRoutine: (RoutineSlot) -> Unit = {},
    onApplyTemplate: (String) -> Unit = {},
    onExpand: (QuickAddDraft) -> Unit = {},
    onMultilineAdd: (
        lines: List<String>,
        mode: MultilineAddMode,
        date: LocalDate,
        notificationTime: LocalTime?,
    ) -> Unit = { _, _, _, _ -> },
) {
    var title by rememberSaveable { mutableStateOf("") }
    var preset by rememberSaveable { mutableStateOf(QuickAddPreset.TODAY) }
    var ignoredCueKinds by remember { mutableStateOf(emptySet<String>()) }
    var multilinePreview by remember { mutableStateOf<MultilineAddPreview?>(null) }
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
        val ignored = ignoredCueKinds
        return when (preset) {
            QuickAddPreset.TODAY -> QuickAddDraft(title, selectedDate, null, ignored)
            QuickAddPreset.TOMORROW ->
                QuickAddDraft(title, now.toLocalDate().plusDays(1), null, ignored)
            QuickAddPreset.IN_ONE_HOUR ->
                QuickAddDraft(
                    title,
                    hourLater.toLocalDate(),
                    hourLater.toLocalTime(),
                    ignored,
                )
        }
    }

    fun clearAfterSubmit() {
        title = ""
        ignoredCueKinds = emptySet()
        multilinePreview = null
        focusManager.clearFocus()
    }

    fun openMultilinePreview(raw: String = title) {
        val preview = MultilineAddRules.startPreview(raw) ?: return
        multilinePreview = preview
        focusManager.clearFocus()
    }

    fun submit() {
        val entry = draft()
        if (entry.text.isBlank()) return
        if (MultilineAddRules.hasMultipleEntries(entry.text)) {
            openMultilinePreview(entry.text)
            return
        }
        onQuickAdd(
            entry.text.trim(),
            entry.date,
            entry.notificationTime,
            ignoredCueKinds,
        )
        clearAfterSubmit()
    }

    fun confirmMultiline(preview: MultilineAddPreview) {
        if (!preview.canConfirm) return
        val entry = draft()
        onMultilineAdd(
            preview.usableTitles,
            preview.mode,
            entry.date,
            entry.notificationTime,
        )
        clearAfterSubmit()
    }

    fun cancelMultiline(preview: MultilineAddPreview) {
        title = MultilineAddRules.restoreSourceText(preview)
        multilinePreview = null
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

    val activePreview = multilinePreview
    if (activePreview != null) {
        MultilineAddPreviewPanel(
            preview = activePreview,
            onPreviewChange = { multilinePreview = it },
            onConfirm = {
                val current = multilinePreview ?: return@MultilineAddPreviewPanel
                confirmMultiline(current)
            },
            onCancel = {
                val current = multilinePreview ?: return@MultilineAddPreviewPanel
                cancelMultiline(current)
            },
            modifier = modifier,
        )
        return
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
                onValueChange = {
                    title = it
                    ignoredCueKinds = emptySet()
                },
                modifier = Modifier.weight(1f),
                singleLine = false,
                maxLines = 6,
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = {
                    onExpand(draft())
                    clearAfterSubmit()
                }) {
                    Text(stringResource(R.string.quick_add_open_details))
                }
                if (MultilineAddRules.hasMultipleEntries(title)) {
                    TextButton(onClick = { openMultilinePreview() }) {
                        Text(stringResource(R.string.multiline_add_detect_hint))
                    }
                }
            }
        }

        val ignoredKinds = remember(ignoredCueKinds) {
            ignoredCueKinds.mapNotNull { name ->
                runCatching { QuickAddCueKind.valueOf(name) }.getOrNull()
            }.toSet()
        }
        val parsePreview = remember(title, ignoredKinds) {
            QuickAddParseSummary.preview(
                raw = title.lineSequence().firstOrNull().orEmpty(),
                ignoredKinds = ignoredKinds,
            )
        }
        if (title.isNotBlank() &&
            !MultilineAddRules.hasMultipleEntries(title) &&
            parsePreview.hasCues
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(start = 2.dp),
                ) {
                    items(
                        parsePreview.cueChips(),
                        key = { chip -> "${chip.kind.name}:${chip.label}" },
                    ) { chip ->
                        SuggestionChip(
                            onClick = {
                                if (chip.dismissible) {
                                    ignoredCueKinds = ignoredCueKinds + chip.kind.name
                                }
                            },
                            label = { Text(chip.label) },
                            enabled = chip.dismissible,
                        )
                    }
                }
                if (parsePreview.cueChips().any { it.dismissible }) {
                    Text(
                        text = stringResource(R.string.quick_add_cue_dismiss_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp),
                    )
                }
            }
        } else if (title.isNotBlank() &&
            !MultilineAddRules.hasMultipleEntries(title) &&
            parsePreview.usedDateFallback
        ) {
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
                R.string.quick_add_example_swim,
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
