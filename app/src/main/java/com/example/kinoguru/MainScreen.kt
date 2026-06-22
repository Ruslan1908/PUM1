package com.example.kinoguru

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

sealed class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    object Library : BottomTab("tab_library", "Biblioteka", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary)
    object Favorites : BottomTab("tab_favorites", "Ulubione", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder)
    object History : BottomTab("tab_history", "Historia", Icons.Filled.History, Icons.Outlined.History)
}

@Composable
fun MainScreen(
    onMovieClick: (String) -> Unit,
    userData: UserDataRepository
) {
    val tabs = listOf(BottomTab.Library, BottomTab.Favorites, BottomTab.History)
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: BottomTab.Library.route

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppLogoBar()

        Scaffold(
            modifier = Modifier.weight(1f),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = BottomTab.Library.route,
                modifier = Modifier.padding(padding)
            ) {
                composable(BottomTab.Library.route) {
                    LibraryScreen(onMovieClick = onMovieClick, userData = userData)
                }
                composable(BottomTab.Favorites.route) { backStackEntry ->
                    FavoritesScreen(
                        onMovieClick = onMovieClick,
                        userData = userData,
                        viewModel = favoritesViewModel(backStackEntry, userData)
                    )
                }
                composable(BottomTab.History.route) { backStackEntry ->
                    HistoryScreen(
                        onMovieClick = onMovieClick,
                        userData = userData,
                        viewModel = historyViewModel(backStackEntry, userData)
                    )
                }
            }
        }
    }
}
