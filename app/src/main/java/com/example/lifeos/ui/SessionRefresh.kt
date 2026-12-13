package com.example.lifeos.ui

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class SessionRefreshKind {
    TASKS,
    HEALTH,
    AGENDA,
}

/** Ayarlar tarafındaki yazmaların görev ekranındaki türetilmiş durumu yenilemesi için. */
@Singleton
class SessionRefresh @Inject constructor() {
    private val requestsFlow = MutableSharedFlow<SessionRefreshKind>(extraBufferCapacity = 8)
    val requests: SharedFlow<SessionRefreshKind> = requestsFlow.asSharedFlow()

    fun request(kind: SessionRefreshKind) {
        requestsFlow.tryEmit(kind)
    }
}
