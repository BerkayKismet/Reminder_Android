package com.example.lifeos.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RoutineSlot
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
    activeFilterCount: Int,
    onToggleFilters: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenPlaceOuting: () -> Unit,
    onAction: (TaskUserAction) -> Unit,
) {
    TopAppBar(
        title = { HomeTitle(homeTab) },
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
            if (homeTab == HomeTab.CALENDAR) {
                IconButton(onClick = onToggleFilters) {
                    BadgedBox(
                        badge = {
                            if (activeFilterCount > 0) Badge { Text(activeFilterCount.toString()) }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = stringResource(R.string.filters_label),
                        )
                    }
                }
            }
            HomeOverflowMenu(homeTab, navigation, onOpenRoutines, onOpenPlaceOuting, onAction)
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

@Composable
private fun HomeTitle(homeTab: HomeTab) {
    val today = LocalDate.now()
    val todayLabel = remember(today) {
        val locale = Locale.forLanguageTag("tr")
        today.format(DateTimeFormatter.ofPattern("d MMMM EEEE", locale))
    }
    Column {
        Text(
            text = stringResource(
                when (homeTab) {
                    HomeTab.TODAY -> R.string.tab_today
                    HomeTab.CALENDAR -> R.string.tab_calendar
                    HomeTab.AREAS -> R.string.tab_areas
                },
            ),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        if (homeTab == HomeTab.TODAY) {
            Text(
                text = todayLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HomeOverflowMenu(
    homeTab: HomeTab,
    navigation: HomeScreenNavigation,
    onOpenRoutines: () -> Unit,
    onOpenPlaceOuting: () -> Unit,
    onAction: (TaskUserAction) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun Item(@StringRes label: Int, onClick: () -> Unit) {
        DropdownMenuItem(
            text = { Text(stringResource(label)) },
            onClick = {
                expanded = false
                onClick()
            },
        )
    }

    IconButton(onClick = { expanded = true }) {
        Icon(
            imageVector = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.menu),
        )
    }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = { expanded = false },
        shape = MaterialTheme.shapes.large,
    ) {
        when (homeTab) {
            HomeTab.TODAY -> {
                Item(R.string.routine_morning) { onAction(TaskUserAction.ApplyRoutine(RoutineSlot.MORNING)) }
                Item(R.string.routine_evening) { onAction(TaskUserAction.ApplyRoutine(RoutineSlot.EVENING)) }
                Item(R.string.personal_routines, onOpenRoutines)
                Item(R.string.place_outing_title, onOpenPlaceOuting)
                Item(R.string.life_review_menu) { onAction(TaskUserAction.OpenLifeReview) }
            }
            HomeTab.CALENDAR -> {
                Item(R.string.selection_mode_cd) { onAction(TaskUserAction.EnterSelectionMode()) }
            }
            HomeTab.AREAS -> Unit
        }
        Item(R.string.settings_menu, navigation.onOpenSettings)
    }
}

/** Tek oluşturma girişi: her öğe doğrudan formunu açar, en sık kullanılan en üstte. */
@Composable
internal fun HomeCreateFab(
    expanded: Boolean,
    navigation: HomeScreenNavigation,
    onJournalAction: (JournalUserAction) -> Unit,
) {
    var showCreateSheet by rememberSaveable { mutableStateOf(false) }
    ExtendedFloatingActionButton(
        onClick = { showCreateSheet = true },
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
    if (showCreateSheet) {
        CreateSheet(
            onDismiss = { showCreateSheet = false },
            navigation = navigation,
            onOpenJournal = { onJournalAction(JournalUserAction.Show) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateSheet(
    onDismiss: () -> Unit,
    navigation: HomeScreenNavigation,
    onOpenJournal: () -> Unit,
) {
    @Composable
    fun Item(@StringRes label: Int, icon: ImageVector, onClick: () -> Unit) {
        DropdownMenuItem(
            text = { Text(stringResource(label), style = MaterialTheme.typography.bodyLarge) },
            leadingIcon = { Icon(icon, contentDescription = null) },
            onClick = {
                onDismiss()
                onClick()
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp)
                .padding(bottom = 16.dp),
        ) {
            Item(R.string.kind_task, Icons.Outlined.TaskAlt) { navigation.onOpenAddKind(LifeItemKind.TASK) }
            Item(R.string.kind_event, Icons.Outlined.Event) { navigation.onOpenAddKind(LifeItemKind.EVENT) }
            Item(R.string.kind_reminder, Icons.Outlined.Notifications) {
                navigation.onOpenAddKind(LifeItemKind.REMINDER)
            }
            Item(R.string.kind_habit, Icons.Outlined.Repeat) { navigation.onOpenAddKind(LifeItemKind.HABIT) }
            Item(R.string.kind_note, Icons.Outlined.Description) { navigation.onOpenAddKind(LifeItemKind.NOTE) }
            Item(R.string.create_journal, Icons.Outlined.Book, onOpenJournal)
        }
    }
}
