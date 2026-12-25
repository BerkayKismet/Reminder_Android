package com.example.lifeos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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

/** Yaşam sekmesi: yaşam alanları ve araçlar tek akışta. */
@Composable
fun LifeHubContent(
    navigation: MoreScreenNavigation,
    modifier: Modifier = Modifier,
    lastBackupAtEpochMillis: Long? = null,
    areas: @Composable () -> Unit = {},
) {
    val resources = LocalResources.current
    val backupSubtitle = BackupStatusLabels.moreSubtitle(
        resources = resources,
        lastBackupAtEpochMillis = lastBackupAtEpochMillis,
    )
    // Alan yönetimi alanlar başlığında olduğu için listede yok.
    val tools = listOf(
        MoreToolItem(R.string.notebooks_title, Icons.AutoMirrored.Outlined.MenuBook, navigation.onOpenNotebooks),
        MoreToolItem(R.string.data_management_title, Icons.Outlined.CloudUpload, navigation.onOpenBackup, subtitle = backupSubtitle),
        MoreToolItem(R.string.trash_menu, Icons.Outlined.DeleteOutline, navigation.onOpenTrash),
        MoreToolItem(R.string.templates_menu, Icons.Outlined.Description, navigation.onOpenTemplates),
        MoreToolItem(R.string.shared_lists_menu, Icons.Outlined.Groups, navigation.onOpenSharedLists),
        MoreToolItem(R.string.people_menu, Icons.Outlined.PeopleOutline, navigation.onOpenPeople),
        MoreToolItem(R.string.places_menu, Icons.Outlined.Place, navigation.onOpenPlaces),
        MoreToolItem(R.string.assets_menu, Icons.Outlined.Inventory2, navigation.onOpenAssets),
        MoreToolItem(R.string.projects_menu, Icons.Outlined.AccountTree, navigation.onOpenProjects),
        MoreToolItem(R.string.goals_menu, Icons.Outlined.Flag, navigation.onOpenGoals),
        MoreToolItem(R.string.finance_board_menu, Icons.Outlined.AccountBalanceWallet, navigation.onOpenFinance),
        MoreToolItem(R.string.settings_menu, Icons.Outlined.Settings, navigation.onOpenSettings),
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        areas()

        MoreHubSection(title = stringResource(R.string.more_section_other)) {
            tools.forEach { item ->
                MoreHubItem(
                    title = stringResource(item.label),
                    icon = item.icon,
                    onClick = item.onClick,
                    subtitle = item.subtitle,
                )
            }
        }
    }
}

private data class MoreToolItem(
    val label: Int,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val subtitle: String? = null,
)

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
