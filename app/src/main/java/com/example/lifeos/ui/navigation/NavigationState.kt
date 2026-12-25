package com.example.lifeos.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.compose.serialization.serializers.MutableStateSerializer

/**
 * Google Navigation 3 multiple-back-stacks tarifine dayalı durum tutucu.
 * Config change / process death için [rememberNavBackStack] kullanır.
 */
@Composable
fun rememberNavigationState(
    startRoute: AppRoute,
    topLevelRoutes: Set<AppRoute>,
): NavigationState {
    val topLevelRoute = rememberSerializable(
        startRoute,
        topLevelRoutes,
        serializer = MutableStateSerializer(NavKeySerializer()),
    ) {
        mutableStateOf<NavKey>(startRoute)
    }

    val backStacks = topLevelRoutes.associateWith { key ->
        rememberNavBackStack(key)
    }

    return remember(startRoute, topLevelRoutes) {
        NavigationState(
            startRoute = startRoute,
            topLevelRouteState = topLevelRoute,
            backStacks = backStacks,
        )
    }
}

class NavigationState(
    val startRoute: AppRoute,
    topLevelRouteState: MutableState<NavKey>,
    val backStacks: Map<AppRoute, NavBackStack<NavKey>>,
) {
    var topLevelRoute: NavKey by topLevelRouteState

    @Composable
    fun toDecoratedEntries(
        entryProvider: (NavKey) -> NavEntry<NavKey>,
    ): List<NavEntry<NavKey>> {
        // Navigation 3 entry'leri yığın değişene kadar önbellekte tutar; içerik her zaman
        // güncel provider'dan okunmazsa ekranlar eski uiState ile kalır.
        val latestEntryProvider by rememberUpdatedState(entryProvider)
        val liveEntryProvider: (NavKey) -> NavEntry<NavKey> = { key ->
            NavEntry(navEntry = entryProvider(key)) { latestEntryProvider(it).Content() }
        }
        val decoratedEntries = backStacks.mapValues { [_, stack] ->
            val decorators = listOf(
                // Google: SaveableStateHolder + ViewModelStore per NavEntry
                rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
                rememberViewModelStoreNavEntryDecorator<NavKey>(),
            )
            rememberDecoratedNavEntries(
                backStack = stack,
                entryDecorators = decorators,
                entryProvider = liveEntryProvider,
            )
        }

        return topLevelRoutesInUse().flatMap { route ->
            decoratedEntries[route] ?: emptyList()
        }
    }

    /**
     * "Exit through home": start route her zaman listede; en fazla bir diğer üst seviye aktif.
     */
    private fun topLevelRoutesInUse(): List<AppRoute> {
        val current = (topLevelRoute as? AppRoute) ?: startRoute
        return if (current == startRoute) {
            listOf(startRoute)
        } else {
            listOf(startRoute, current)
        }
    }

    fun currentKey(): NavKey? =
        backStacks[topLevelRoute as? AppRoute]?.lastOrNull()
}
