package com.example.lifeos.ui.navigation

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task

/**
 * Ana sekme ekranlarından açılan destinasyonlar.
 * ReminderNavHost içinde bir kez kurulur; HomeScreen / MoreScreen parametre şişmesini önler.
 */
data class HomeScreenNavigation(
    val onOpenSearch: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onOpenBackup: () -> Unit,
    val onOpenCategories: () -> Unit,
    val onOpenPeople: () -> Unit,
    val onOpenAssets: () -> Unit,
    val onOpenProjects: () -> Unit = {},
    val onOpenGoals: () -> Unit = {},
    val onOpenAddTask: () -> Unit,
    val onOpenEditTask: (Task) -> Unit,
    val onResumeFocus: (() -> Unit)? = null,
    val onOpenAddKind: (LifeItemKind) -> Unit = {},
    val onOpenFocus: (Task) -> Unit = {},
)

data class MoreScreenNavigation(
    val onOpenSettings: () -> Unit,
    val onOpenBackup: () -> Unit,
    val onOpenTrash: () -> Unit = {},
    val onOpenNotebooks: () -> Unit = {},
    val onOpenTemplates: () -> Unit = {},
    val onOpenCategories: () -> Unit,
    val onOpenPeople: () -> Unit,
    val onOpenAssets: () -> Unit,
    val onOpenFinance: () -> Unit,
    val onOpenSharedLists: () -> Unit,
    val onOpenProjects: () -> Unit,
    val onOpenGoals: () -> Unit,
    val onOpenPlaces: () -> Unit,
)
