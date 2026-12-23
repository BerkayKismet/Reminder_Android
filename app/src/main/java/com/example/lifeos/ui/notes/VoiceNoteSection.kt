package com.example.lifeos.ui.notes

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.lifeos.R
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.platform.audio.VoiceNoteAudio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun VoiceNoteSection(
    attachments: List<Attachment>,
    onSave: suspend (String, ByteArray) -> Boolean,
    onDelete: (Long) -> Unit,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val permission = Manifest.permission.RECORD_AUDIO
    val audio = remember(context) { VoiceNoteAudio(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val fileName = stringResource(R.string.voice_note_filename)
    var recording by remember { mutableStateOf(false) }
    var hasDraft by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var playingId by remember { mutableStateOf<Long?>(null) }
    var deleteTarget by remember { mutableStateOf<Attachment?>(null) }
    var error by remember { mutableStateOf<Int?>(null) }
    var showRationale by rememberSaveable { mutableStateOf(false) }
    var permissionInSettings by rememberSaveable { mutableStateOf(false) }

    fun startRecording() {
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
        error = null
        playingId = null
        recording = runCatching {
            audio.startRecording {
                recording = false
                error = R.string.voice_note_record_error
            }
        }.isSuccess
        if (!recording) error = R.string.voice_note_record_error
    }

    fun finishRecording() {
        hasDraft = audio.finishRecording()
        recording = false
        if (!hasDraft) error = R.string.voice_note_record_error
    }

    fun togglePlayback(id: Long, path: String?) {
        error = null
        if (playingId == id) {
            audio.stopPlayback()
            playingId = null
            return
        }
        playingId = id
        val started = runCatching {
            audio.play(path) { success ->
                playingId = null
                if (!success) error = R.string.voice_note_play_error
            }
        }.isSuccess
        if (!started) {
            playingId = null
            error = R.string.voice_note_play_error
        }
    }

    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        permissionInSettings = !allowed && activity?.shouldShowRequestPermissionRationale(permission) == false
        if (allowed) startRecording() else error = R.string.voice_note_permission_denied
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
            permissionInSettings = false
            if (error == R.string.voice_note_permission_denied) error = null
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (recording) finishRecording()
        audio.stopPlayback()
        playingId = null
    }
    DisposableEffect(audio) {
        onDispose { audio.discardDraft() }
    }
    LaunchedEffect(recording) {
        if (recording) {
            delay(5 * 60 * 1_000L)
            finishRecording()
        }
    }
    LaunchedEffect(attachments) {
        val id = playingId
        if (id != null && id != DRAFT_ID && attachments.none { it.id == id }) {
            audio.stopPlayback()
            playingId = null
        }
    }

    Text(stringResource(R.string.voice_note_title), style = MaterialTheme.typography.titleMedium)
    when {
        recording -> {
            Text(stringResource(R.string.voice_note_recording))
            TextButton(onClick = ::finishRecording) { Text(stringResource(R.string.voice_note_stop_recording)) }
        }
        hasDraft -> {
            Text(stringResource(R.string.voice_note_draft))
            TextButton(enabled = !saving, onClick = { togglePlayback(DRAFT_ID, null) }) {
                Text(stringResource(if (playingId == DRAFT_ID) R.string.voice_note_stop_playing else R.string.voice_note_play))
            }
            TextButton(enabled = !saving, onClick = {
                saving = true
                error = null
                scope.launch {
                    try {
                        val bytes = audio.readDraft()
                        if (bytes != null && onSave(fileName, bytes)) {
                            audio.discardDraft()
                            hasDraft = false
                            playingId = null
                        } else {
                            error = R.string.voice_note_save_error
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        error = R.string.voice_note_save_error
                    } finally {
                        saving = false
                    }
                }
            }) { Text(stringResource(R.string.voice_note_save)) }
            TextButton(enabled = !saving, onClick = {
                audio.discardDraft()
                hasDraft = false
                playingId = null
                error = null
            }) { Text(stringResource(R.string.voice_note_discard)) }
        }
        else -> TextButton(onClick = {
            when {
                ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED ->
                    startRecording()
                activity?.shouldShowRequestPermissionRationale(permission) == true -> showRationale = true
                permissionInSettings -> context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                )
                else -> requestPermission.launch(permission)
            }
        }) {
            val label = if (permissionInSettings &&
                ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
            ) R.string.voice_note_permission_settings else R.string.voice_note_record
            Text(stringResource(label))
        }
    }
    attachments.forEach { attachment ->
        Text(attachment.displayName)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(enabled = !recording && !saving, onClick = {
                togglePlayback(attachment.id, attachment.relativePath)
            }) {
                val label = if (playingId == attachment.id) R.string.voice_note_stop_playing else R.string.voice_note_play
                Text(stringResource(label))
            }
            TextButton(enabled = !saving, onClick = { deleteTarget = attachment }) {
                Text(stringResource(R.string.voice_note_delete))
            }
        }
    }
    error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }

    if (showRationale) {
        AlertDialog(
            onDismissRequest = { showRationale = false },
            text = { Text(stringResource(R.string.voice_note_permission_reason)) },
            confirmButton = {
                TextButton(onClick = {
                    showRationale = false
                    requestPermission.launch(permission)
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showRationale = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.voice_note_delete_title)) },
            text = { Text(target.displayName) },
            confirmButton = {
                TextButton(onClick = {
                    if (playingId == target.id) {
                        audio.stopPlayback()
                        playingId = null
                    }
                    onDelete(target.id)
                    deleteTarget = null
                }) { Text(stringResource(R.string.voice_note_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

private const val DRAFT_ID = 0L
