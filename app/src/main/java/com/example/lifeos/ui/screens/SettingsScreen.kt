package com.example.lifeos.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.core.content.ContextCompat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.lifeos.R
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.ui.settings.SettingsUserAction
import java.time.LocalTime


@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    categories: List<Category>,
    onBack: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenPlace: (String) -> Unit,
    onAction: (SettingsUserAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var timeTarget by remember { mutableStateOf<SettingsTimeTarget?>(null) }
    var pendingEnableCalendarSync by remember { mutableStateOf(value = false) }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = (grants[Manifest.permission.READ_CALENDAR] == true) &&
            (grants[Manifest.permission.WRITE_CALENDAR] == true)
        if (granted && pendingEnableCalendarSync) {
            onAction(SettingsUserAction.SetCalendarSyncEnabled(true))
        }
        pendingEnableCalendarSync = false
    }

    fun hasCalendarPermission(): Boolean {
        val read = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR,
        ) == PackageManager.PERMISSION_GRANTED
        val write = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CALENDAR,
        ) == PackageManager.PERMISSION_GRANTED
        return read && write
    }

    timeTarget?.let { target ->
        key(target) {
            val initialTime = when (target) {
                SettingsTimeTarget.QuietStart -> preferences.quietHoursStart
                SettingsTimeTarget.QuietEnd -> preferences.quietHoursEnd
                SettingsTimeTarget.Digest -> preferences.dailyDigestTime
                SettingsTimeTarget.DefaultNotification -> preferences.defaultNotificationTime
            }
            val timePickerState = rememberTimePickerState(
                initialHour = initialTime.hour,
                initialMinute = initialTime.minute,
            )
            Dialog(onDismissRequest = { timeTarget = null }) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    tonalElevation = 6.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.select_time),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                        )
                        TimePicker(state = timePickerState)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = { timeTarget = null }) {
                                Text(stringResource(R.string.cancel))
                            }
                            TextButton(
                                onClick = {
                                    val selected = LocalTime.of(
                                        timePickerState.hour,
                                        timePickerState.minute,
                                    )
                                    when (target) {
                                        SettingsTimeTarget.DefaultNotification ->
                                            onAction(
                                                SettingsUserAction.SetDefaultNotificationTime(
                                                    selected,
                                                ),
                                            )
                                        SettingsTimeTarget.QuietStart ->
                                            onAction(
                                                SettingsUserAction.SetQuietHoursStart(selected),
                                            )
                                        SettingsTimeTarget.QuietEnd ->
                                            onAction(
                                                SettingsUserAction.SetQuietHoursEnd(selected),
                                            )
                                        SettingsTimeTarget.Digest ->
                                            onAction(
                                                SettingsUserAction.SetDailyDigestTime(selected),
                                            )
                                    }
                                    timeTarget = null
                                },
                            ) {
                                Text(stringResource(R.string.ok))
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsForm(
                preferences = preferences,
                categories = categories,
                context = context,
                onAction = onAction,
                onOpenBackup = onOpenBackup,
                onOpenPlace = onOpenPlace,
                onPickTime = { timeTarget = it },
                hasCalendarPermission = { hasCalendarPermission() },
            ) {
                pendingEnableCalendarSync = true
                calendarPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.READ_CALENDAR,
                        Manifest.permission.WRITE_CALENDAR,
                    ),
                )
            }
        }
    }
}
