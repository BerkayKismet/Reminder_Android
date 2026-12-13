package com.example.lifeos.ui

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Ayarlar, yedek ve katalog ekranlarının ortak snackbar mesajı. */
@Singleton
class UserMessageCenter @Inject constructor() {
    private val messageState = MutableStateFlow<TaskUserMessage?>(null)
    val message: StateFlow<TaskUserMessage?> = messageState.asStateFlow()

    fun show(message: TaskUserMessage) {
        messageState.value = message
    }

    fun consume() {
        messageState.value = null
    }
}
