package com.example.lifeos.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.lifeos.R

@Composable
internal fun BluetoothReminderPermission() {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val permission = Manifest.permission.BLUETOOTH_CONNECT
    fun isGranted() = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    var granted by remember { mutableStateOf(isGranted()) }
    var showRationale by rememberSaveable { mutableStateOf(false) }
    var openSettings by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        granted = allowed
        openSettings = !allowed && activity?.shouldShowRequestPermissionRationale(permission) == false
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        granted = isGranted()
    }
    if (granted) return

    TextButton(onClick = {
        when {
            isGranted() -> granted = true
            openSettings -> context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
            )
            activity?.shouldShowRequestPermissionRationale(permission) == true -> showRationale = true
            else -> launcher.launch(permission)
        }
    }) {
        Text(stringResource(if (openSettings) R.string.context_bluetooth_open_settings else R.string.context_bluetooth_permission))
    }
    if (showRationale) {
        AlertDialog(
            onDismissRequest = { showRationale = false },
            text = { Text(stringResource(R.string.context_bluetooth_permission_reason)) },
            confirmButton = {
                TextButton(onClick = {
                    showRationale = false
                    launcher.launch(permission)
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showRationale = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
