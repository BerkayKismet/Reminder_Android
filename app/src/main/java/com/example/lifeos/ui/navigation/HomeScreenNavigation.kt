package com.example.lifeos.ui.navigation

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task

/**
 * Ana sekme ekranlarından açılan destinasyonlar.
 * ReminderNavHost içinde bir kez kurulur; HomeScreen / MoreScreen parametre şişmesini önler.
 */
data class HomeScreenNavigation(
    val onOpenSettings: () -> Unit,
    val onOpenBackup: () -> Unit,
    val onOpenCategories: () -> Unit,
    val onOpenPeople: () -> Unit,
    val onOpenAssets: () -> Unit,
    val onOpenProjects: () -> Unit = {},
    val onOpenGoals: () -> Unit = {},
    val onOpenAddTask: () -> Unit,
    val onOpenEditTask: (Task) -> Unit,
    val onOpenAddKind: (LifeItemKind) -> Unit = {},
    val onOpenFocus: (Task) -> Unit = {},
)

data class MoreScreenNavigation(
    val onOpenSettings: () -> Unit,
    val onOpenBackup: () -> Unit,
    val onOpenCategories: () -> Unit,
    val onOpenPeople: () -> Unit,
    val onOpenAssets: () -> Unit,
    val onOpenFinance: () -> Unit,
    val onOpenSharedLists: () -> Unit,
    val onOpenProjects: () -> Unit,
    val onOpenGoals: () -> Unit,
    val onOpenPlaces: () -> Unit,
)
