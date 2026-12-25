package com.example.lifeos.ui

import kotlin.coroutines.cancellation.CancellationException

/** [runCatching] gibidir ama coroutine iptalini yutmaz. */
internal inline fun <T> runCatchingCancellable(block: () -> T): Result<T> =
    runCatching(block).onFailure { if (it is CancellationException) throw it }

/**
 * Yazmanın yakalamadığı hatayı kullanıcı mesajına çevirir. Yazma yarıda kalmış olabileceği
 * için listeler, widget ve geofence'ler yeniden okunur.
 */
internal suspend fun guardTaskWrite(block: suspend () -> TaskWriteOutcome): TaskWriteOutcome =
    runCatchingCancellable { block() }.getOrElse {
        TaskWriteOutcome(
            message = TaskUserMessage.TaskUpdateFailed,
            reloadDates = true,
            refreshStats = true,
            refreshWidget = true,
            syncGeofences = true,
        )
    }
