package com.example.lifeos.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.lifeos.R
import com.example.lifeos.domain.backup.BackupFormats
import com.example.lifeos.ui.components.BackupStatusLabels

@Composable
fun BackupScreen(
    onBack: () -> Unit,
    onExport: (android.net.Uri) -> Unit,
    onExportEncrypted: (android.net.Uri, String) -> Unit,
    onExportIcs: (android.net.Uri) -> Unit,
    onImport: (android.net.Uri, String?) -> Unit,
    modifier: Modifier = Modifier,
    onImportIcs: (android.net.Uri) -> Unit = {},
    pendingEncryptedImportUri: String? = null,
    lastBackupAtEpochMillis: Long? = null,
    onCancelEncryptedImport: () -> Unit = {},
) {
    val resources = LocalResources.current
    val backupStatus = BackupStatusLabels.backupScreenStatus(
        resources = resources,
        lastBackupAtEpochMillis = lastBackupAtEpochMillis,
    )
    var showExportPassphraseDialog by remember { mutableStateOf(value = false) }
    val exportPassphraseState = rememberTextFieldState()
    val exportPassphraseConfirmState = rememberTextFieldState()
    var exportPassphraseError by remember { mutableStateOf<String?>(null) }
    var pendingEncryptedExportPassphrase by remember { mutableStateOf<String?>(null) }

    val importPassphraseState = rememberTextFieldState()
    var showImportPassphraseDialog by remember { mutableStateOf(value = false) }

    val passphraseTooShort = stringResource(
        R.string.backup_passphrase_too_short,
        BackupFormats.MIN_PASSPHRASE_LENGTH,
    )
    val passphraseMismatch = stringResource(R.string.backup_passphrase_mismatch)

    LaunchedEffect(pendingEncryptedImportUri) {
        showImportPassphraseDialog = pendingEncryptedImportUri != null
        if (pendingEncryptedImportUri == null) {
            importPassphraseState.clearText()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BackupFormats.MIME_TYPE),
    ) { uri ->
        uri?.let(onExport)
    }

    val exportEncryptedLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BackupFormats.MIME_TYPE),
    ) { uri ->
        val secret = pendingEncryptedExportPassphrase
        pendingEncryptedExportPassphrase = null
        if ((uri != null) && (secret != null)) {
            onExportEncrypted(uri, secret)
        }
    }

    val exportIcsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BackupFormats.ICS_MIME_TYPE),
    ) { uri ->
        uri?.let(onExportIcs)
    }

    val importIcsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let(onImportIcs)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let { onImport(it, null) }
    }

    if (showExportPassphraseDialog) {
        AlertDialog(
            onDismissRequest = {
                showExportPassphraseDialog = false
                exportPassphraseState.clearText()
                exportPassphraseConfirmState.clearText()
                exportPassphraseError = null
            },
            title = { Text(stringResource(R.string.backup_export_encrypted)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.backup_encrypted_warning),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedSecureTextField(
                        state = exportPassphraseState,
                        label = { Text(stringResource(R.string.backup_passphrase_label)) },
                        modifier = Modifier.fillMaxWidth(),
                        onKeyboardAction = { exportPassphraseError = null },
                    )
                    OutlinedSecureTextField(
                        state = exportPassphraseConfirmState,
                        label = { Text(stringResource(R.string.backup_passphrase_confirm_label)) },
                        modifier = Modifier.fillMaxWidth(),
                        isError = exportPassphraseError != null,
                        supportingText = exportPassphraseError?.let { message ->
                            { Text(message) }
                        },
                        onKeyboardAction = { exportPassphraseError = null },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val passphrase = exportPassphraseState.text.toString()
                        val confirm = exportPassphraseConfirmState.text.toString()
                        when {
                            passphrase.length < BackupFormats.MIN_PASSPHRASE_LENGTH -> {
                                exportPassphraseError = passphraseTooShort
                            }
                            passphrase != confirm -> {
                                exportPassphraseError = passphraseMismatch
                            }
                            else -> {
                                pendingEncryptedExportPassphrase = passphrase
                                showExportPassphraseDialog = false
                                exportPassphraseState.clearText()
                                exportPassphraseConfirmState.clearText()
                                exportPassphraseError = null
                                exportEncryptedLauncher.launch(BackupFormats.ENCRYPTED_FILE_NAME)
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showExportPassphraseDialog = false
                        exportPassphraseState.clearText()
                        exportPassphraseConfirmState.clearText()
                        exportPassphraseError = null
                    },
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showImportPassphraseDialog && (pendingEncryptedImportUri != null)) {
        AlertDialog(
            onDismissRequest = {
                importPassphraseState.clearText()
                onCancelEncryptedImport()
            },
            title = { Text(stringResource(R.string.backup_import_passphrase_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.backup_import_passphrase_message),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedSecureTextField(
                        state = importPassphraseState,
                        label = { Text(stringResource(R.string.backup_passphrase_label)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val uri = pendingEncryptedImportUri.toUri()
                        val secret = importPassphraseState.text.toString()
                        importPassphraseState.clearText()
                        onImport(uri, secret)
                    },
                    enabled = importPassphraseState.text.length >= BackupFormats.MIN_PASSPHRASE_LENGTH,
                ) {
                    Text(stringResource(R.string.backup_import))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        importPassphraseState.clearText()
                        onCancelEncryptedImport()
                    },
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.backup_title)) },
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
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.backup_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.backup_guide_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(R.string.backup_guide_step1),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.backup_guide_step2),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.backup_guide_step3),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = backupStatus,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.backup_update_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = { exportLauncher.launch(BackupFormats.DEFAULT_FILE_NAME) },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(stringResource(R.string.backup_quick_export))
            }
            OutlinedButton(
                onClick = { showExportPassphraseDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(R.string.backup_export_encrypted))
            }
            OutlinedButton(
                onClick = { exportIcsLauncher.launch(BackupFormats.ICS_FILE_NAME) },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(R.string.backup_export_ics))
            }
            OutlinedButton(
                onClick = {
                    importIcsLauncher.launch(
                        arrayOf(BackupFormats.ICS_MIME_TYPE, "text/calendar", "text/*"),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(R.string.backup_import_ics))
            }
            OutlinedButton(
                onClick = {
                    importLauncher.launch(arrayOf(BackupFormats.MIME_TYPE, "text/*"))
                },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(R.string.backup_import))
            }
        }
    }
}
