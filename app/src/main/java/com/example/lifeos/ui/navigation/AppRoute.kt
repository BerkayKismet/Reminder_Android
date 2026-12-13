package com.example.lifeos.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Tip güvenli Navigation 3 anahtarları (Google: NavKey + @Serializable).
 */
@Serializable
sealed interface AppRoute : NavKey

/** Üst seviye sekmeler — her biri kendi back stack’ine sahip. */
@Serializable
data object TodayRoute : AppRoute

@Serializable
data object CalendarRoute : AppRoute

@Serializable
data object AreasRoute : AppRoute

@Serializable
data object MoreRoute : AppRoute

@Serializable
data object SettingsRoute : AppRoute

@Serializable
data object BackupRoute : AppRoute

@Serializable
data object CategoriesRoute : AppRoute

@Serializable
data object PeopleRoute : AppRoute

@Serializable
data object AssetsRoute : AppRoute

@Serializable
data object FinanceRoute : AppRoute

@Serializable
data object SharedListsRoute : AppRoute

@Serializable
data object ProjectsRoute : AppRoute

@Serializable
data object GoalsRoute : AppRoute

@Serializable
data object PlacesRoute : AppRoute

@Serializable
data object AddTaskRoute : AppRoute

@Serializable
data class EditTaskRoute(val taskId: Long) : AppRoute

@Serializable
data class FocusRoute(val taskId: Long) : AppRoute

val TopLevelRoutes: Set<AppRoute> = setOf(
    TodayRoute,
    CalendarRoute,
    AreasRoute,
    MoreRoute,
)
