package com.example.lifeos

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lifeos.domain.PrivateContentRules
import com.example.lifeos.domain.ShareCaptureInput
import com.example.lifeos.domain.model.ThemeMode
import com.example.lifeos.notification.NotificationReceiver
import com.example.lifeos.notification.canDeliverTaskReminders
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.TaskViewModel
import com.example.lifeos.ui.catalog.CatalogViewModel
import com.example.lifeos.ui.components.AppLockScreen
import com.example.lifeos.ui.screens.MainScreen
import com.example.lifeos.ui.screens.TaskReminderDialog
import com.example.lifeos.ui.theme.LifeOsTheme
import com.example.lifeos.widget.TodayTasksWidget
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val pendingNotification = MutableStateFlow<Pair<Long, Boolean>?>(null)
    private val pendingQuickAdd = MutableStateFlow(value = false)
    private val pendingTodayBrief = MutableStateFlow(value = false)
    private val pendingOpenFocus = MutableStateFlow(value = false)
    private val pendingOpenJournal = MutableStateFlow(value = false)
    private val pendingShareCapture = MutableStateFlow<ShareCaptureInput?>(value = null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applyIncomingIntent(intent)

        setContent {
            val viewModel: TaskViewModel = hiltViewModel()
            val catalogViewModel: CatalogViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val editorState by viewModel.editorState.collectAsStateWithLifecycle()
            val notification by pendingNotification.collectAsStateWithLifecycle()
            val openQuickAdd by pendingQuickAdd.collectAsStateWithLifecycle()
            val openTodayBrief by pendingTodayBrief.collectAsStateWithLifecycle()
            val openFocus by pendingOpenFocus.collectAsStateWithLifecycle()
            val openJournal by pendingOpenJournal.collectAsStateWithLifecycle()
            val shareCapture by pendingShareCapture.collectAsStateWithLifecycle()
            val darkTheme = when (uiState.preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            var unlocked by remember { mutableStateOf(!uiState.preferences.appLockEnabled) }
            val privateContentOnScreen = remember(
                editorState.editingTask?.isPrivate,
                uiState.tasksForSelectedDate,
                uiState.overdueTasks,
                uiState.activeTasks,
            ) {
                (editorState.editingTask?.isPrivate == true) ||
                    uiState.tasksForSelectedDate.any { it.isPrivate } ||
                    uiState.overdueTasks.any { it.isPrivate } ||
                    uiState.activeTasks.any { it.isPrivate }
            }
            val secureWindow = PrivateContentRules.shouldSecureWindow(
                unlocked = unlocked,
                appLockEnabled = uiState.preferences.appLockEnabled,
                privateContentOnScreen = privateContentOnScreen,
            )
            val activityView = LocalView.current
            SideEffect {
                val window = (activityView.context as? android.app.Activity)?.window
                    ?: this@MainActivity.window
                if (secureWindow) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            LaunchedEffect(uiState.preferences.appLockEnabled) {
                if (!uiState.preferences.appLockEnabled) {
                    unlocked = true
                }
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                viewModel.onAction(
                    TaskUserAction.NotificationCapabilityChanged(
                        notificationsGranted = granted && canDeliverTaskReminders(this@MainActivity),
                        exactAlarmsAllowed = canScheduleExactAlarms(),
                    ),
                )
            }

            LaunchedEffect(Unit) {
                if (!hasNotificationPermission()) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                viewModel.onAction(
                    TaskUserAction.NotificationCapabilityChanged(
                        notificationsGranted = canDeliverTaskReminders(this@MainActivity),
                        exactAlarmsAllowed = canScheduleExactAlarms(),
                    ),
                )
            }

            LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
                if (uiState.preferences.appLockEnabled) {
                    unlocked = false
                }
            }

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                viewModel.onAction(TaskUserAction.AppResumed)
                viewModel.onAction(
                    TaskUserAction.NotificationCapabilityChanged(
                        notificationsGranted = canDeliverTaskReminders(this@MainActivity),
                        exactAlarmsAllowed = canScheduleExactAlarms(),
                    ),
                )
            }

            LaunchedEffect(notification, unlocked) {
                val (taskId, chooseTime) = notification ?: return@LaunchedEffect
                if (unlocked) {
                    pendingNotification.value = null
                    intent.removeExtra(NotificationReceiver.EXTRA_TASK_ID)
                    viewModel.onAction(
                        if (chooseTime) TaskUserAction.OpenReminder(taskId)
                        else TaskUserAction.OpenTaskFromNotification(taskId),
                    )
                }
            }

            LaunchedEffect(openQuickAdd, unlocked) {
                if (openQuickAdd && unlocked) {
                    pendingQuickAdd.value = false
                    viewModel.onAction(TaskUserAction.ShowTaskEditor)
                }
            }

            LaunchedEffect(openTodayBrief, unlocked) {
                if (openTodayBrief && unlocked) {
                    pendingTodayBrief.value = false
                    viewModel.onAction(TaskUserAction.RequestTodayBrief)
                }
            }

            LaunchedEffect(openFocus, unlocked) {
                if (openFocus && unlocked) {
                    pendingOpenFocus.value = false
                    viewModel.onAction(TaskUserAction.RequestOpenFocus)
                }
            }

            LaunchedEffect(openJournal, unlocked) {
                if (openJournal && unlocked) {
                    pendingOpenJournal.value = false
                    viewModel.onAction(TaskUserAction.RequestOpenJournal)
                }
            }

            LaunchedEffect(shareCapture, unlocked) {
                val input = shareCapture
                if (input != null && unlocked) {
                    pendingShareCapture.value = null
                    viewModel.onAction(TaskUserAction.CaptureIncomingShare(input))
                }
            }

            LifeOsTheme(
                darkTheme = darkTheme,
                dynamicColor = uiState.preferences.useDynamicColor,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    if (!unlocked) {
                        AppLockScreen(
                            onUnlocked = { unlocked = true },
                        )
                    } else {
                        MainScreen(
                            viewModel = viewModel,
                            catalogViewModel = catalogViewModel,
                        )
                        TaskReminderDialog(viewModel)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyIncomingIntent(intent)
    }

    private fun applyIncomingIntent(intent: Intent?) {
        pendingNotification.value = extractTaskId(intent).takeIf { it > 0L }?.let {
            it to (intent?.action == NotificationReceiver.ACTION_CUSTOM_SNOOZE)
        }
        pendingQuickAdd.value = extractQuickAdd(intent)
        pendingTodayBrief.value = extractTodayBrief(intent)
        pendingOpenFocus.value = extractOpenFocus(intent)
        pendingOpenJournal.value = extractOpenJournal(intent)
        pendingShareCapture.value = extractShareCapture(intent)
    }

    private fun extractShareCapture(intent: Intent?): ShareCaptureInput? {
        intent ?: return null
        val raw = IncomingShareIntent.extract(intent) ?: return null
        val resolved = IncomingShareIntent.withResolvedDisplayNames(raw, contentResolver)
        // Aynı paylaşımı yapılandırma değişiminde veya yeniden girişte tekrar açma.
        intent.action = Intent.ACTION_MAIN
        intent.removeExtra(Intent.EXTRA_TEXT)
        intent.removeExtra(Intent.EXTRA_SUBJECT)
        intent.removeExtra(Intent.EXTRA_STREAM)
        return resolved
    }

    private fun hasNotificationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun canScheduleExactAlarms(): Boolean {
        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }

    private fun extractTaskId(intent: Intent?): Long {
        return intent?.getLongExtra(NotificationReceiver.EXTRA_TASK_ID, NO_TASK_ID) ?: NO_TASK_ID
    }

    private fun extractQuickAdd(intent: Intent?): Boolean {
        intent ?: return false
        return (intent.action == AppShortcutIntents.ACTION_QUICK_ADD) ||
            intent.getBooleanExtra(TodayTasksWidget.EXTRA_OPEN_QUICK_ADD, false)
    }

    private fun extractTodayBrief(intent: Intent?): Boolean {
        return intent?.action == AppShortcutIntents.ACTION_TODAY_BRIEF
    }

    private fun extractOpenFocus(intent: Intent?): Boolean {
        intent ?: return false
        return (intent.action == AppShortcutIntents.ACTION_OPEN_FOCUS) ||
            intent.getBooleanExtra(AppShortcutIntents.EXTRA_OPEN_FOCUS, false)
    }

    private fun extractOpenJournal(intent: Intent?): Boolean {
        intent ?: return false
        return (intent.action == AppShortcutIntents.ACTION_OPEN_JOURNAL) ||
            intent.getBooleanExtra(AppShortcutIntents.EXTRA_OPEN_JOURNAL, false)
    }

    companion object {
        private const val NO_TASK_ID = -1L
    }
}
