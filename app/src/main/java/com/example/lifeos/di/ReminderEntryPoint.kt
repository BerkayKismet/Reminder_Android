package com.example.lifeos.di

import com.example.lifeos.domain.repository.HabitRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.usecase.ToggleHabitCompletionUseCase
import com.example.lifeos.domain.usecase.ToggleTaskCompletionUseCase
import com.example.lifeos.notification.TaskAlarmScheduler
import com.example.lifeos.notification.TaskNotificationCoordinator
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReminderEntryPoint {
    fun taskRepository(): TaskRepository
    fun habitRepository(): HabitRepository
    fun toggleHabitCompletionUseCase(): ToggleHabitCompletionUseCase
    fun toggleTaskCompletionUseCase(): ToggleTaskCompletionUseCase
    fun alarmScheduler(): TaskAlarmScheduler
    fun taskNotificationCoordinator(): TaskNotificationCoordinator
    fun userPreferencesRepository(): UserPreferencesRepository
}
