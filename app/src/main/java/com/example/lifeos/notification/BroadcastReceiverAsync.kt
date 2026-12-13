package com.example.lifeos.notification

import android.content.BroadcastReceiver
import android.util.Log
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Runs [block] on [Dispatchers.IO] after [BroadcastReceiver.goAsync], always finishing the
 * pending result. Keeps [BroadcastReceiver.onReceive] off the main-thread IO path per Android
 * ANR / broadcast guidance for short async receiver work.
 */
internal fun BroadcastReceiver.goAsyncWithCoroutine(
    block: suspend CoroutineScope.() -> Unit,
) {
    val pendingResult = goAsync()
    val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e(RECEIVER_ASYNC_TAG, "Async broadcast work failed", throwable)
    }
    CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler).launch {
        try {
            block()
        } finally {
            try {
                pendingResult.finish()
            } catch (throwable: IllegalStateException) {
                Log.w(RECEIVER_ASYNC_TAG, "PendingResult already finished", throwable)
            }
        }
    }
}

private const val RECEIVER_ASYNC_TAG = "BroadcastReceiverAsync"
