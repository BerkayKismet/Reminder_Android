package com.example.lifeos.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.lifeos.R
import com.example.lifeos.domain.model.TodaySection

@Composable
internal fun TodaySectionOrderControl(
    order: List<TodaySection>,
    onSave: (List<TodaySection>, (Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var saveFailed by rememberSaveable { mutableStateOf(false) }

    TextButton(
        modifier = modifier,
        onClick = {
            saveFailed = false
            draft = TodaySection.encodeOrder(order)
        },
    ) {
        Text(stringResource(R.string.today_section_order))
    }

    val encoded = draft ?: return
    val sections = TodaySection.decodeOrder(encoded)
    AlertDialog(
        onDismissRequest = { if (!saving) draft = null },
        title = { Text(stringResource(R.string.today_section_order)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (saveFailed) {
                    Text(
                        text = stringResource(R.string.today_section_order_save_failed),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                sections.forEachIndexed { index, section ->
                    key(section) {
                        val label = stringResource(section.labelRes)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, Modifier.weight(1f))
                            IconButton(
                                enabled = !saving && index > 0,
                                onClick = {
                                    draft = TodaySection.encodeOrder(sections.toMutableList().apply {
                                        add(index - 1, removeAt(index))
                                    })
                                },
                            ) {
                                Icon(
                                    Icons.Outlined.ArrowUpward,
                                    contentDescription = stringResource(R.string.today_section_move_up, label),
                                )
                            }
                            IconButton(
                                enabled = !saving && index < sections.lastIndex,
                                onClick = {
                                    draft = TodaySection.encodeOrder(sections.toMutableList().apply {
                                        add(index + 1, removeAt(index))
                                    })
                                },
                            ) {
                                Icon(
                                    Icons.Outlined.ArrowDownward,
                                    contentDescription = stringResource(R.string.today_section_move_down, label),
                                )
                            }
                        }
                    }
                }
                TextButton(
                    enabled = !saving && sections != TodaySection.defaultOrder,
                    onClick = { draft = TodaySection.encodeOrder(TodaySection.defaultOrder) },
                ) {
                    Text(stringResource(R.string.today_section_order_reset))
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving,
                onClick = {
                    saving = true
                    saveFailed = false
                    onSave(sections) { saved ->
                        saving = false
                        saveFailed = !saved
                        if (saved) draft = null
                    }
                },
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = { draft = null }, enabled = !saving) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@get:StringRes
private val TodaySection.labelRes: Int
    get() = when (this) {
        TodaySection.PLANNING -> R.string.today_section_planning
        TodaySection.NOW -> R.string.today_now_title
        TodaySection.BACKUP -> R.string.today_backup_remind_title
        TodaySection.QUICK_ACTIONS -> R.string.today_quick_add_label
        TodaySection.ROUTINES -> R.string.personal_routines
        TodaySection.PLACE_OUTING -> R.string.place_outing_title
        TodaySection.DONE -> R.string.today_done_title
        TodaySection.EVENING -> R.string.evening_wind_down_card_title
        TodaySection.SUMMARY -> R.string.today_load_title
        TodaySection.OVERDUE -> R.string.today_section_overdue
        TodaySection.INBOX -> R.string.undated_inbox_section
        TodaySection.CONTACT -> R.string.today_section_contact
        TodaySection.MAINTENANCE -> R.string.today_section_maintenance
        TodaySection.HABITS -> R.string.today_section_habits
        TodaySection.TASKS_AND_EVENTS -> R.string.today_section_tasks_events
        TodaySection.NOTEBOOKS -> R.string.notebooks_title
        TodaySection.NOTES -> R.string.today_section_notes
        TodaySection.CONTEXT_REMINDERS -> R.string.today_section_context_reminders
    }
