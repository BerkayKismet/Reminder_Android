package com.example.lifeos.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Google multiple-back-stacks tarifindeki Navigator.
 * Navigasyon olaylarını [NavigationState] üzerinde uygular.
 */
class Navigator(val state: NavigationState) {
    private val _reselectEvents = MutableSharedFlow<NavKey>(extraBufferCapacity = 1)
    val reselectEvents = _reselectEvents.asSharedFlow()

    fun navigate(route: NavKey) {
        val topLevel = route as? AppRoute
        if ((topLevel != null) && (topLevel in TopLevelRoutes)) {
            if (topLevel == state.topLevelRoute) {
                // Sekme yeniden seçildi: stack köküne in
                popToRoot(topLevel)
                _reselectEvents.tryEmit(topLevel)
            } else {
                state.topLevelRoute = topLevel
            }
            return
        }

        val currentTop = (state.topLevelRoute as? AppRoute) ?: return
        val stack = state.backStacks[currentTop] ?: return
        if (stack.lastOrNull() == route) return
        stack.add(route)
    }

    fun goBack() {
        val currentTop = (state.topLevelRoute as? AppRoute) ?: return
        val currentStack = state.backStacks[currentTop]
            ?: error("Stack for $currentTop not found")
        val currentRoute = currentStack.last()

        if (currentRoute == currentTop) {
            // Üst seviye kökündeyiz → start route’a dön (exit through home)
            if (currentTop != state.startRoute) {
                state.topLevelRoute = state.startRoute
            }
        } else {
            currentStack.removeLastOrNull()
        }
    }

    fun popEditorIfPresent() {
        val currentTop = (state.topLevelRoute as? AppRoute) ?: return
        val stack = state.backStacks[currentTop] ?: return
        while (stack.lastOrNull().isTaskEditor()) {
            stack.removeLastOrNull()
        }
    }

    private fun popToRoot(route: AppRoute) {
        val stack = state.backStacks[route] ?: return
        while (stack.size > 1) {
            stack.removeLastOrNull()
        }
    }
}

internal fun NavKey?.isTaskEditor(): Boolean =
    (this is AddTaskRoute) || (this is EditTaskRoute)
