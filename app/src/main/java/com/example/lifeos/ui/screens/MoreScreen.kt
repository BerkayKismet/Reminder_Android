package com.example.lifeos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.consumeWindowInsets
import com.example.lifeos.domain.model.MoreTool
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.ui.components.AppSurface
import com.example.lifeos.ui.components.BackupStatusLabels
import com.example.lifeos.ui.navigation.MoreScreenNavigation

@Composable
fun MoreScreen(
    navigation: MoreScreenNavigation,
    modifier: Modifier = Modifier,
    lastBackupAtEpochMillis: Long? = null,
    favorites: List<MoreTool> = MoreTool.defaultFavorites,
    onSaveFavorites: (List<MoreTool>) -> Unit = {},
) {
    val resources = LocalResources.current
    val backupSubtitle = BackupStatusLabels.moreSubtitle(
        resources = resources,
        lastBackupAtEpochMillis = lastBackupAtEpochMillis,
    )
    val tools = mapOf(
        MoreTool.BACKUP to MoreToolItem(R.string.data_management_title, Icons.Outlined.CloudUpload, navigation.onOpenBackup),
        MoreTool.TRASH to MoreToolItem(R.string.trash_menu, Icons.Outlined.DeleteOutline, navigation.onOpenTrash),
        MoreTool.TEMPLATES to MoreToolItem(R.string.templates_menu, Icons.Outlined.Description, navigation.onOpenTemplates),
        MoreTool.SHARED_LISTS to MoreToolItem(R.string.shared_lists_menu, Icons.Outlined.Groups, navigation.onOpenSharedLists),
        MoreTool.PEOPLE to MoreToolItem(R.string.people_menu, Icons.Outlined.PeopleOutline, navigation.onOpenPeople),
        MoreTool.PLACES to MoreToolItem(R.string.places_menu, Icons.Outlined.Place, navigation.onOpenPlaces),
        MoreTool.ASSETS to MoreToolItem(R.string.assets_menu, Icons.Outlined.Inventory2, navigation.onOpenAssets),
        MoreTool.PROJECTS to MoreToolItem(R.string.projects_menu, Icons.Outlined.AccountTree, navigation.onOpenProjects),
        MoreTool.GOALS to MoreToolItem(R.string.goals_menu, Icons.Outlined.Flag, navigation.onOpenGoals),
        MoreTool.FINANCE to MoreToolItem(R.string.finance_board_menu, Icons.Outlined.AccountBalanceWallet, navigation.onOpenFinance),
        MoreTool.AREAS to MoreToolItem(R.string.manage_life_areas, Icons.Outlined.Folder, navigation.onOpenCategories),
        MoreTool.SETTINGS to MoreToolItem(R.string.settings_menu, Icons.Outlined.Settings, navigation.onOpenSettings),
    )
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    draft?.let { encoded ->
        FavoriteEditor(
            favorites = MoreTool.decodeFavorites(encoded),
            tools = tools,
            onChange = { draft = it.joinToString(",") { tool -> tool.name } },
            onDismiss = { draft = null },
            onSave = {
                onSaveFavorites(MoreTool.decodeFavorites(encoded))
                draft = null
            },
        )
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tab_more)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            MoreHubSection(
                title = stringResource(R.string.more_section_frequent),
                trailing = {
                    TextButton(onClick = { draft = favorites.joinToString(",") { it.name } }) {
                        Text(stringResource(R.string.more_edit_favorites))
                    }
                },
            ) {
                favorites.forEach { tool ->
                    val item = tools.getValue(tool)
                    MoreHubItem(
                        title = stringResource(item.label),
                        icon = item.icon,
                        onClick = item.onClick,
                        subtitle = backupSubtitle.takeIf { tool == MoreTool.BACKUP },
                    )
                }
            }

            MoreHubSection(title = stringResource(R.string.more_section_other)) {
                tools.filterKeys { it !in favorites }.forEach { entry ->
                    val item = entry.value
                    MoreHubItem(
                        title = stringResource(item.label),
                        icon = item.icon,
                        onClick = item.onClick,
                        subtitle = backupSubtitle.takeIf { entry.key == MoreTool.BACKUP },
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private data class MoreToolItem(val label: Int, val icon: ImageVector, val onClick: () -> Unit)

@Composable
private fun FavoriteEditor(
    favorites: List<MoreTool>,
    tools: Map<MoreTool, MoreToolItem>,
    onChange: (List<MoreTool>) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.more_edit_favorites)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                favorites.forEachIndexed { index, tool ->
                    Text(stringResource(tools.getValue(tool).label))
                    Row {
                        TextButton(
                            enabled = index > 0,
                            onClick = {
                                onChange(favorites.toMutableList().apply {
                                    add(index - 1, removeAt(index))
                                })
                            },
                        ) { Text(stringResource(R.string.more_move_up)) }
                        TextButton(onClick = { onChange(favorites - tool) }) {
                            Text(stringResource(R.string.more_remove_favorite))
                        }
                    }
                }
                Text(stringResource(R.string.more_favorite_limit, MoreTool.MAX_FAVORITES))
                tools.filterKeys { it !in favorites }.forEach { (tool, item) ->
                    TextButton(
                        enabled = favorites.size < MoreTool.MAX_FAVORITES,
                        onClick = { onChange(favorites + tool) },
                    ) { Text(stringResource(item.label)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun MoreHubSection(
    title: String,
    trailing: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
            )
            trailing()
        }
        AppSurface(contentPadding = 4.dp) {
            content()
        }
    }
}

@Composable
private fun MoreHubItem(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            subtitle?.let { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        )
    }
}
