package com.example.lifeos.di

import com.example.lifeos.widget.TodayTasksWidgetRefresher
import com.example.lifeos.widget.WidgetRefresher
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class WidgetModule {

    @Binds
    @Singleton
    abstract fun bindWidgetRefresher(
        impl: TodayTasksWidgetRefresher,
    ): WidgetRefresher
}
