package com.example.lifeos.di

import com.example.lifeos.ui.TaskScheduleCommands
import com.example.lifeos.ui.TaskScheduleSync
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ScheduleModule {

    @Binds
    @Singleton
    abstract fun bindTaskScheduleCommands(
        impl: TaskScheduleSync,
    ): TaskScheduleCommands
}
