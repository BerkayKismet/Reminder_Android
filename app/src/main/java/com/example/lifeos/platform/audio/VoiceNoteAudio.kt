package com.example.lifeos.platform.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import com.example.lifeos.data.repository.AttachmentFileStore
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class VoiceNoteAudio(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var draft: File? = null

    fun startRecording(onError: () -> Unit) {
        discardDraft()
        val file = File.createTempFile("voice-note-", ".m4a", context.cacheDir)
        draft = file
        try {
            val recording = MediaRecorder(context)
            recorder = recording
            recording.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(64_000)
                setAudioSamplingRate(44_100)
                setOutputFile(file.absolutePath)
                setOnErrorListener { source, _, _ ->
                    if (recorder === source) {
                        discardDraft()
                        onError()
                    }
                }
                prepare()
                start()
            }
        } catch (failure: Exception) {
            discardDraft()
            throw failure
        }
    }

    fun finishRecording(): Boolean {
        val recording = recorder ?: return false
        recorder = null
        val completed = try {
            recording.stop()
            draft?.length()?.let { it > 0 } == true
        } catch (_: RuntimeException) {
            false
        } finally {
            recording.release()
        }
        if (!completed) discardDraft()
        return completed
    }

    suspend fun readDraft(): ByteArray? {
        val file = draft ?: return null
        return withContext(Dispatchers.IO) { file.readBytes() }
    }

    fun play(relativePath: String?, onEnd: (Boolean) -> Unit) {
        stopPlayback()
        val file = if (relativePath == null) {
            requireNotNull(draft)
        } else {
            require(AttachmentFileStore.isSafeRelativePath(relativePath))
            File(context.filesDir, relativePath)
        }
        val playback = MediaPlayer()
        player = playback
        fun end(success: Boolean) {
            if (player === playback) {
                stopPlayback()
                onEnd(success)
            }
        }
        try {
            playback.apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                setDataSource(file.absolutePath)
                setOnPreparedListener {
                    if (player === playback && runCatching { start() }.isFailure) end(false)
                }
                setOnCompletionListener { end(true) }
                setOnErrorListener { _, _, _ ->
                    end(false)
                    true
                }
                prepareAsync()
            }
        } catch (failure: Exception) {
            stopPlayback()
            throw failure
        }
    }

    fun stopPlayback() {
        val playback = player
        player = null
        playback?.release()
    }

    fun discardDraft() {
        stopPlayback()
        val recording = recorder
        recorder = null
        recording?.release()
        draft?.delete()
        draft = null
    }
}
