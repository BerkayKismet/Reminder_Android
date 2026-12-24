package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.example.lifeos.R
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.ui.HomeTab
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.journal.JournalUserAction
import com.example.lifeos.ui.navigation.HomeScreenNavigation
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun HomeTopBar(
    homeTab: HomeTab,
    navigation: HomeScreenNavigation,
    onAction: (TaskUserAction) -> Unit,
) {
    var showDropdownMenu by remember { mutableStateOf(value = false) }
    val todayLabel = remember {
        LocalDate.now()
            .format(DateTimeFormatter.ofPattern("d MMM · EEE", Locale.forLanguageTag("tr")))
            .replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.forLanguageTag("tr")) else it.toString()
            }
    }
    TopAppBar(
        title = {
            Column {
                Text(
                    text = stringResource(R.string.home_greeting),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = todayLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        actions = {
            if (homeTab == HomeTab.TODAY) {
                navigation.onResumeFocus?.let { onResumeFocus ->
                    TextButton(onClick = onResumeFocus) {
                        Text(stringResource(R.string.focus_return))
                    }
                }
            }
            IconButton(onClick = navigation.onOpenSearch) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = stringResource(R.string.search_cd),
                )
            }
            IconButton(onClick = { showDropdownMenu = true }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.menu),
                )
            }
            DropdownMenu(
                expanded = showDropdownMenu,
                onDismissRequest = { showDropdownMenu = false },
                shape = MaterialTheme.shapes.large,
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.selection_mode_cd)) },
                    onClick = {
                        showDropdownMenu = false
                        onAction(TaskUserAction.EnterSelectionMode())
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.life_review_menu)) },
                    onClick = {
                        showDropdownMenu = false
                        onAction(TaskUserAction.OpenLifeReview)
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.settings_menu)) },
                    onClick = {
                        showDropdownMenu = false
                        navigation.onOpenSettings()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.backup_menu)) },
                    onClick = {
                        showDropdownMenu = false
                        navigation.onOpenBackup()
                    },
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

@Composable
internal fun HomeCreateFab(
    expanded: Boolean,
    navigation: HomeScreenNavigation,
    onJournalAction: (JournalUserAction) -> Unit,
) {
    var showCreateMenu by remember { mutableStateOf(value = false) }
    Column(horizontalAlignment = Alignment.End) {
        DropdownMenu(
            expanded = showCreateMenu,
            onDismissRequest = {
                showCreateMenu = false
            },
            shape = MaterialTheme.shapes.large,
        ) {
            CreateKindMenuItem(
                labelRes = R.string.kind_habit,
                kind = LifeItemKind.HABIT,
            ) {
                showCreateMenu = false
                navigation.onOpenAddKind(it)
            }
            CreateKindMenuItem(
                labelRes = R.string.kind_event,
                kind = LifeItemKind.EVENT,
            ) {
                showCreateMenu = false
                navigation.onOpenAddKind(it)
            }
            CreateKindMenuItem(
                labelRes = R.string.kind_reminder,
                kind = LifeItemKind.REMINDER,
            ) {
                showCreateMenu = false
                navigation.onOpenAddKind(it)
            }
            CreateKindMenuItem(
                labelRes = R.string.kind_note,
                kind = LifeItemKind.NOTE,
            ) {
                showCreateMenu = false
                navigation.onOpenAddKind(it)
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.create_person)) },
                onClick = {
                    showCreateMenu = false
                    navigation.onOpenPeople()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.create_asset)) },
                onClick = {
                    showCreateMenu = false
                    navigation.onOpenAssets()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.create_project)) },
                onClick = {
                    showCreateMenu = false
                    navigation.onOpenProjects()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.create_goal)) },
                onClick = {
                    showCreateMenu = false
                    navigation.onOpenGoals()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.create_journal)) },
                onClick = {
                    showCreateMenu = false
                    onJournalAction(JournalUserAction.Show)
                },
            )
        }
        TextButton(
            onClick = { showCreateMenu = true },
        ) {
            Text(stringResource(R.string.create_other_types))
        }
        ExtendedFloatingActionButton(
            onClick = {
                showCreateMenu = false
                navigation.onOpenAddKind(LifeItemKind.TASK)
            },
            expanded = expanded,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = MaterialTheme.shapes.large,
            icon = {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.create_menu_cd),
                )
            },
            text = { Text(stringResource(R.string.add_task_cd)) },
        )
    }
}
