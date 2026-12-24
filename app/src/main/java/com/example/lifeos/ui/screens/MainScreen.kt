package com.example.lifeos.ui.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.TaskViewModel
import com.example.lifeos.ui.backup.BackupViewModel
import com.example.lifeos.ui.focus.FocusViewModel
import com.example.lifeos.ui.catalog.CatalogViewModel
import com.example.lifeos.ui.finance.FinanceViewModel
import com.example.lifeos.ui.journal.JournalDialog
import com.example.lifeos.ui.notes.NotebookDialogs
import com.example.lifeos.ui.notes.NotebookViewModel
import com.example.lifeos.ui.journal.JournalViewModel
import com.example.lifeos.ui.settings.SettingsViewModel
import com.example.lifeos.ui.navigation.FocusActions
import com.example.lifeos.ui.navigation.ReminderNavHost

/**
 * Screen-level route: ViewModel burada kalır (Google: VM’i alt composable’a geçirme).
 */
@Composable
fun MainScreen(
    viewModel: TaskViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    backupViewModel: BackupViewModel = hiltViewModel(),
    catalogViewModel: CatalogViewModel = hiltViewModel(),
    financeViewModel: FinanceViewModel = hiltViewModel(),
    journalViewModel: JournalViewModel = hiltViewModel(),
    focusViewModel: FocusViewModel = hiltViewModel(),
    notebookViewModel: NotebookViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val catalog by catalogViewModel.uiState.collectAsStateWithLifecycle()
    val settingsMessage by settingsViewModel.userMessage.collectAsStateWithLifecycle()
    val settingsUi by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val backupImport by backupViewModel.importUiState.collectAsStateWithLifecycle()
    val versionedBackup by backupViewModel.versionedUiState.collectAsStateWithLifecycle()
    val focusState by focusViewModel.uiState.collectAsStateWithLifecycle()
    val financeBoard by financeViewModel.board.collectAsStateWithLifecycle()
    val pendingReceiptDraft by financeViewModel.pendingReceiptDraft.collectAsStateWithLifecycle()
    val journalUi by journalViewModel.uiState.collectAsStateWithLifecycle()
    var notebooksOpen by rememberSaveable { mutableStateOf(false) }
    var markdownOpen by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    ReminderNavHost(
        uiState = uiState,
        editorState = editorState,
        catalog = catalog,
        onAction = viewModel::onAction,
        onSaveVoiceNote = viewModel::saveVoiceNote,
        onSettingsAction = settingsViewModel::onAction,
        onBackupAction = backupViewModel::onAction,
        backupImport = backupImport,
        versionedBackup = versionedBackup,
        focusState = focusState,
        focusActions = FocusActions(
            start = focusViewModel::start,
            pause = focusViewModel::pause,
            resume = focusViewModel::resume,
            stop = focusViewModel::stop,
            advancePhase = focusViewModel::advancePhase,
            skipBreak = focusViewModel::skipBreak,
        ),
        onCatalogAction = catalogViewModel::onAction,
        onFinanceAction = financeViewModel::onAction,
        financeBoard = financeBoard,
        pendingReceiptDraft = pendingReceiptDraft,
        onJournalAction = journalViewModel::onAction,
        onOpenNotebooks = { notebooksOpen = true },
        settingsMessage = settingsMessage,
        settingsUi = settingsUi,
        onSettingsMessageShown = settingsViewModel::onMessageShown,
        snackbarHostState = snackbarHostState,
    )
    JournalDialog(
        state = journalUi,
        onAction = journalViewModel::onAction,
        onExportMarkdown = { markdownOpen = true },
    )
    NotebookDialogs(
        viewModel = notebookViewModel,
        notebooksOpen = notebooksOpen,
        exportOpen = markdownOpen,
        onCloseNotebooks = { notebooksOpen = false },
        onCloseExport = { markdownOpen = false },
        onOpenExport = { markdownOpen = true },
        onAddNote = {
            notebooksOpen = false
            viewModel.onAction(TaskUserAction.ShowTaskEditorForKind(LifeItemKind.NOTE))
        },
        onEditNote = {
            notebooksOpen = false
            viewModel.onAction(TaskUserAction.ShowEditTaskDialog(it))
        },
        onArchiveNote = { viewModel.onAction(TaskUserAction.SetNoteArchived(it.id, !it.isArchived)) },
    )
}
