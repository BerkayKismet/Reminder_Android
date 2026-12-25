package com.example.lifeos.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.lifeos.R
import com.example.lifeos.domain.backup.BackupFormats
import com.example.lifeos.ui.components.BackupStatusLabels
import com.example.lifeos.ui.backup.BackupImportUiState
import com.example.lifeos.ui.backup.BackupUserAction
import com.example.lifeos.ui.backup.VersionedBackupUiState
import java.text.DateFormat
import java.util.Date

@Composable
fun BackupScreen(
    onBack: () -> Unit,
    onExport: (android.net.Uri) -> Unit,
    onExportEncrypted: (android.net.Uri, String) -> Unit,
    onExportIcs: (android.net.Uri) -> Unit,
    onImport: (android.net.Uri, String?) -> Unit,
    modifier: Modifier = Modifier,
    onImportIcs: (android.net.Uri) -> Unit = {},
    onConfirmIcsImport: () -> Unit = {},
    importState: BackupImportUiState = BackupImportUiState(),
    versionedBackup: VersionedBackupUiState = VersionedBackupUiState(),
    onVersionedBackupAction: (BackupUserAction) -> Unit = {},
    lastBackupAtEpochMillis: Long? = null,
    onConfirmRestore: () -> Unit = {},
    onCancelRestore: () -> Unit = {},
    onOpenStorage: () -> Unit = {},
    syncNeedsAttention: Boolean = false,
    syncContent: @Composable () -> Unit = {},
    deviceCheckContent: @Composable () -> Unit = {},
) {
    val resources = LocalResources.current
    val backupStatus = BackupStatusLabels.backupScreenStatus(
        resources = resources,
        lastBackupAtEpochMillis = lastBackupAtEpochMillis,
    )
    var showExportDialog by remember { mutableStateOf(value = false) }
    var encryptExport by remember { mutableStateOf(value = false) }
    var versionedExpanded by rememberSaveable { mutableStateOf(value = false) }
    // Kullanıcı seçim yapmadıysa bozuk bağlantı bölümü açar.
    var syncExpandedChoice by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var icsExpanded by rememberSaveable { mutableStateOf(value = false) }
    var showVersionedPassphraseDialog by remember { mutableStateOf(value = false) }
    val exportPassphraseState = rememberTextFieldState()
    val exportPassphraseConfirmState = rememberTextFieldState()
    var exportPassphraseError by remember { mutableStateOf<String?>(null) }
    var pendingEncryptedExportPassphrase by remember { mutableStateOf<String?>(null) }
    val versionedPassphraseState = rememberTextFieldState()
    val versionedPassphraseConfirmState = rememberTextFieldState()
    var versionedPassphraseError by remember { mutableStateOf<String?>(null) }

    val importPassphraseState = rememberTextFieldState()
    val pendingEncryptedImportUri = importState.encryptedUri

    val passphraseTooShort = stringResource(
        R.string.backup_passphrase_too_short,
        BackupFormats.MIN_PASSPHRASE_LENGTH,
    )
    val passphraseMismatch = stringResource(R.string.backup_passphrase_mismatch)

    LaunchedEffect(pendingEncryptedImportUri) {
        if (pendingEncryptedImportUri == null) {
            importPassphraseState.clearText()
        }
    }

    // Başka cihazdan eklenen kopyalar ekran açılınca görünür.
    LaunchedEffect(Unit) {
        onVersionedBackupAction(BackupUserAction.RefreshVersionedBackups)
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

    val versionedFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        uri?.let {
            onVersionedBackupAction(BackupUserAction.SetVersionedBackupFolder(it))
        }
    }

    if (showExportDialog) {
        val dismissExport = {
            showExportDialog = false
            encryptExport = false
            exportPassphraseState.clearText()
            exportPassphraseConfirmState.clearText()
            exportPassphraseError = null
        }
        AlertDialog(
            onDismissRequest = dismissExport,
            title = { Text(stringResource(R.string.backup_create)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(
                                value = encryptExport,
                                role = Role.Checkbox,
                                onValueChange = {
                                    encryptExport = it
                                    exportPassphraseError = null
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Checkbox(checked = encryptExport, onCheckedChange = null)
                        Text(stringResource(R.string.backup_encrypt_option))
                    }
                    if (encryptExport) {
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
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val passphrase = exportPassphraseState.text.toString()
                        val confirm = exportPassphraseConfirmState.text.toString()
                        when {
                            !encryptExport -> {
                                dismissExport()
                                exportLauncher.launch(BackupFormats.DEFAULT_FILE_NAME)
                            }
                            passphrase.length < BackupFormats.MIN_PASSPHRASE_LENGTH -> {
                                exportPassphraseError = passphraseTooShort
                            }
                            passphrase != confirm -> {
                                exportPassphraseError = passphraseMismatch
                            }
                            else -> {
                                pendingEncryptedExportPassphrase = passphrase
                                dismissExport()
                                exportEncryptedLauncher.launch(BackupFormats.ENCRYPTED_FILE_NAME)
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = dismissExport) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showVersionedPassphraseDialog) {
        AlertDialog(
            onDismissRequest = {
                showVersionedPassphraseDialog = false
                versionedPassphraseState.clearText()
                versionedPassphraseConfirmState.clearText()
                versionedPassphraseError = null
            },
            title = { Text(stringResource(R.string.backup_versioned_create)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.backup_versioned_create_message),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedSecureTextField(
                        state = versionedPassphraseState,
                        label = { Text(stringResource(R.string.backup_passphrase_label)) },
                        modifier = Modifier.fillMaxWidth(),
                        onKeyboardAction = { versionedPassphraseError = null },
                    )
                    OutlinedSecureTextField(
                        state = versionedPassphraseConfirmState,
                        label = { Text(stringResource(R.string.backup_passphrase_confirm_label)) },
                        modifier = Modifier.fillMaxWidth(),
                        isError = versionedPassphraseError != null,
                        supportingText = versionedPassphraseError?.let { message ->
                            { Text(message) }
                        },
                        onKeyboardAction = { versionedPassphraseError = null },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val passphrase = versionedPassphraseState.text.toString()
                        val confirm = versionedPassphraseConfirmState.text.toString()
                        when {
                            passphrase.length < BackupFormats.MIN_PASSPHRASE_LENGTH -> {
                                versionedPassphraseError = passphraseTooShort
                            }
                            passphrase != confirm -> {
                                versionedPassphraseError = passphraseMismatch
                            }
                            else -> {
                                showVersionedPassphraseDialog = false
                                versionedPassphraseState.clearText()
                                versionedPassphraseConfirmState.clearText()
                                versionedPassphraseError = null
                                onVersionedBackupAction(
                                    BackupUserAction.CreateVersionedBackup(passphrase),
                                )
                            }
                        }
                    },
                    enabled = !versionedBackup.busy,
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showVersionedPassphraseDialog = false
                        versionedPassphraseState.clearText()
                        versionedPassphraseConfirmState.clearText()
                        versionedPassphraseError = null
                    },
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (pendingEncryptedImportUri != null) {
        AlertDialog(
            onDismissRequest = {
                importPassphraseState.clearText()
                onCancelRestore()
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
                        enabled = !importState.busy,
                        isError = importState.wrongPassphrase,
                        supportingText = if (importState.wrongPassphrase) {
                            { Text(stringResource(R.string.backup_wrong_passphrase)) }
                        } else {
                            null
                        },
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
                    enabled = !importState.busy &&
                        importPassphraseState.text.length >= BackupFormats.MIN_PASSPHRASE_LENGTH,
                ) {
                    Text(stringResource(R.string.backup_import))
                }
            },
            dismissButton = {
                Column {
                    TextButton(
                        onClick = {
                            importPassphraseState.clearText()
                            onCancelRestore()
                            importLauncher.launch(arrayOf(BackupFormats.MIME_TYPE, "text/*"))
                        },
                        enabled = !importState.busy,
                    ) {
                        Text(stringResource(R.string.backup_pick_another_file))
                    }
                    TextButton(
                        onClick = {
                            importPassphraseState.clearText()
                            onCancelRestore()
                        },
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            },
        )
    }

    importState.icsPreview?.let { preview ->
        IcsImportPreviewDialog(
            preview = preview,
            previewChanged = importState.icsPreviewChanged,
            onConfirm = onConfirmIcsImport,
            onDismiss = onCancelRestore,
        )
    }

    importState.preview?.let { preview ->
        val date = preview.exportedAtEpochMillis?.let { DateFormat.getDateTimeInstance().format(Date(it)) }
        AlertDialog(
            onDismissRequest = onCancelRestore,
            title = { Text(stringResource(R.string.backup_restore_preview_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (date == null) stringResource(R.string.backup_restore_preview_no_date)
                        else stringResource(R.string.backup_restore_preview_date, date),
                    )
                    Text(
                        stringResource(
                            R.string.backup_restore_preview_version,
                            preview.version,
                            BackupFormats.VERSION,
                        ),
                    )
                    Text(
                        stringResource(
                            R.string.backup_restore_preview_counts,
                            preview.taskCount,
                            preview.otherRecordCount,
                            preview.attachmentCount,
                        ),
                    )
                    when {
                        preview.attachmentCount == 0 -> Unit
                        preview.hasAttachmentIntegrityIssues -> Text(
                            text = stringResource(
                                R.string.backup_restore_preview_attachments_issues,
                                preview.attachmentsMissingContent,
                                preview.attachmentsCorruptContent,
                            ),
                            color = MaterialTheme.colorScheme.error,
                        )
                        else -> Text(
                            stringResource(
                                R.string.backup_restore_preview_attachments_ok,
                                preview.attachmentsWithContent,
                                preview.attachmentCount,
                            ),
                        )
                    }
                    Text(stringResource(R.string.backup_restore_preview_replacement))
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirmRestore, enabled = !importState.busy) {
                    Text(stringResource(R.string.backup_restore_confirm))
                }
            },
            dismissButton = {
                Column {
                    TextButton(
                        onClick = {
                            onCancelRestore()
                            importLauncher.launch(arrayOf(BackupFormats.MIME_TYPE, "text/*"))
                        },
                    ) {
                        Text(stringResource(R.string.backup_pick_another_file))
                    }
                    TextButton(onClick = onCancelRestore) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.data_management_title)) },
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
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
                onClick = { showExportDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(stringResource(R.string.backup_create))
            }
            OutlinedButton(
                enabled = !importState.busy,
                onClick = {
                    importLauncher.launch(arrayOf(BackupFormats.MIME_TYPE, "text/*"))
                },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(stringResource(R.string.backup_import))
            }
            if (importState.busy) {
                Text(stringResource(R.string.backup_restore_busy))
            }

            CollapsibleSection(
                title = stringResource(R.string.backup_versioned_title),
                expanded = versionedExpanded,
                onToggle = { versionedExpanded = !versionedExpanded },
            ) {
                Text(
                    text = stringResource(R.string.backup_versioned_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (versionedBackup.folderUri.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { versionedFolderLauncher.launch(null) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(stringResource(R.string.backup_versioned_pick_folder))
                    }
                } else {
                    Text(
                        text = stringResource(R.string.backup_versioned_folder_ready),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        enabled = !versionedBackup.busy && !importState.busy,
                        onClick = { showVersionedPassphraseDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(stringResource(R.string.backup_versioned_create))
                    }
                    TextButton(
                        onClick = {
                            onVersionedBackupAction(BackupUserAction.ClearVersionedBackupFolder)
                        },
                    ) {
                        Text(stringResource(R.string.backup_versioned_clear_folder))
                    }
                    if (versionedBackup.busy) {
                        Text(stringResource(R.string.backup_restore_busy))
                    } else if (versionedBackup.copies.isEmpty()) {
                        Text(
                            text = stringResource(R.string.backup_versioned_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.backup_versioned_list_title),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        versionedBackup.copies.forEach { copy ->
                            val label = DateFormat.getDateTimeInstance()
                                .format(Date(copy.createdAtEpochMillis))
                            Text(
                                text = stringResource(R.string.backup_versioned_copy_item, label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !importState.busy) {
                                        onImport(copy.uriString.toUri(), null)
                                    }
                                    .padding(vertical = 10.dp),
                            )
                        }
                    }
                }
            }
            val syncExpanded = syncExpandedChoice ?: syncNeedsAttention
            CollapsibleSection(
                title = stringResource(R.string.settings_sync_opt_in),
                expanded = syncExpanded,
                onToggle = { syncExpandedChoice = !syncExpanded },
            ) {
                syncContent()
            }
            CollapsibleSection(
                title = stringResource(R.string.backup_ics_section),
                expanded = icsExpanded,
                onToggle = { icsExpanded = !icsExpanded },
            ) {
                OutlinedButton(
                    onClick = { exportIcsLauncher.launch(BackupFormats.ICS_FILE_NAME) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(stringResource(R.string.backup_export_ics))
                }
                OutlinedButton(
                    enabled = !importState.busy,
                    onClick = {
                        importIcsLauncher.launch(
                            arrayOf(BackupFormats.ICS_MIME_TYPE, "text/calendar", "text/*"),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(stringResource(R.string.backup_import_ics))
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            deviceCheckContent()
            OutlinedButton(
                onClick = onOpenStorage,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(stringResource(R.string.storage_open))
            }
        }
    }
}

@Composable
private fun CollapsibleSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val state = stringResource(
        if (expanded) R.string.section_expanded else R.string.section_collapsed,
    )
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics { stateDescription = state }
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
            )
        }
        if (expanded) {
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                content()
            }
        }
    }
}
