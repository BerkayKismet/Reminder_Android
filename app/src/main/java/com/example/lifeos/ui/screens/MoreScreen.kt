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
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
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
) {
    val resources = LocalResources.current
    val backupSubtitle = BackupStatusLabels.moreSubtitle(
        resources = resources,
        lastBackupAtEpochMillis = lastBackupAtEpochMillis,
    )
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = stringResource(R.string.more_hub_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            MoreHubSection(title = stringResource(R.string.more_section_frequent)) {
                MoreHubItem(
                    title = stringResource(R.string.backup_menu),
                    subtitle = backupSubtitle,
                    icon = Icons.Outlined.CloudUpload,
                    onClick = navigation.onOpenBackup,
                )
                MoreHubItem(
                    title = stringResource(R.string.shared_lists_menu),
                    icon = Icons.Outlined.Groups,
                    onClick = navigation.onOpenSharedLists,
                )
                MoreHubItem(
                    title = stringResource(R.string.people_menu),
                    icon = Icons.Outlined.PeopleOutline,
                    onClick = navigation.onOpenPeople,
                )
            }

            MoreHubSection(title = stringResource(R.string.more_section_other)) {
                MoreHubItem(
                    title = stringResource(R.string.places_menu),
                    icon = Icons.Outlined.Place,
                    onClick = navigation.onOpenPlaces,
                )
                MoreHubItem(
                    title = stringResource(R.string.assets_menu),
                    icon = Icons.Outlined.Inventory2,
                    onClick = navigation.onOpenAssets,
                )
                MoreHubItem(
                    title = stringResource(R.string.projects_menu),
                    icon = Icons.Outlined.AccountTree,
                    onClick = navigation.onOpenProjects,
                )
                MoreHubItem(
                    title = stringResource(R.string.goals_menu),
                    icon = Icons.Outlined.Flag,
                    onClick = navigation.onOpenGoals,
                )
                MoreHubItem(
                    title = stringResource(R.string.finance_board_menu),
                    icon = Icons.Outlined.AccountBalanceWallet,
                    onClick = navigation.onOpenFinance,
                )
                MoreHubItem(
                    title = stringResource(R.string.manage_life_areas),
                    icon = Icons.Outlined.Folder,
                    onClick = navigation.onOpenCategories,
                )
                MoreHubItem(
                    title = stringResource(R.string.settings_menu),
                    icon = Icons.Outlined.Settings,
                    onClick = navigation.onOpenSettings,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun MoreHubSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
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
