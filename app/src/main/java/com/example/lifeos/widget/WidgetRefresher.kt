package com.example.lifeos.widget

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Abstracts home-screen widget refresh so ViewModels stay free of Context.
 */
fun interface WidgetRefresher {
    suspend fun refreshTodayTasks()
}

@Singleton
class TodayTasksWidgetRefresher @Inject constructor(
    @ApplicationContext private val context: Context,
) : WidgetRefresher {
    override suspend fun refreshTodayTasks() {
        val _ = runCatching { TodayTasksWidget.refreshAll(context) }
    }
}
