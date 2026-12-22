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
data object SearchRoute : AppRoute

@Serializable
data class PlanSlotRoute(
    val start: String,
    val end: String,
    val durationMinutes: Int,
) : AppRoute

@Serializable
data object SettingsRoute : AppRoute

@Serializable
data object BackupRoute : AppRoute

@Serializable
data object TrashRoute : AppRoute

@Serializable
data object TemplatesRoute : AppRoute

@Serializable
data object StorageRoute : AppRoute

@Serializable
data class CategoriesRoute(val recordId: Long? = null) : AppRoute

@Serializable
data class PeopleRoute(val recordId: Long? = null) : AppRoute

@Serializable
data class AssetsRoute(val recordId: Long? = null) : AppRoute

@Serializable
data object FinanceRoute : AppRoute

@Serializable
data object SharedListsRoute : AppRoute

@Serializable
data class ProjectsRoute(val recordId: Long? = null) : AppRoute

@Serializable
data class GoalsRoute(val recordId: Long? = null) : AppRoute

@Serializable
data class PlacesRoute(val placeKey: String? = null) : AppRoute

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
