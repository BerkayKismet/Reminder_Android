package com.example.lifeos.ui

data class InboxWriteState(
    val saving: Boolean = false,
    val failedTaskId: Long? = null,
    val savedTaskId: Long? = null,
)
