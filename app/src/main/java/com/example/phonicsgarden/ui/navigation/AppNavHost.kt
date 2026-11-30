package com.example.phonicsgarden.ui.navigation

import androidx.compose.ui.res.stringResource
import com.example.phonicsgarden.R
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.phonicsgarden.ui.components.SkyBackground
import com.example.phonicsgarden.ui.parentgate.ParentGateDialog

private data class TopLevelItem(
    val label: String,
    val route: Any,
    val icon: ImageVector?,
    val selected: Boolean,
    /** Shown instead of [icon] when there is no suitable built-in icon. */
    val emoji: String? = null
)

/** Screens that open straight from the bottom bar but need a grown-up first. */
private fun isProtected(route: Any) = route is Stats || route is Settings

/** The app shell: sky background, bottom bar, parent gate, and the nested navigation graphs. */
@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    var isParentUnlocked by remember { mutableStateOf(false) }
    var pendingRoute by remember { mutableStateOf<Any?>(null) }
    val navigator = remember(navController) {
        AppNavigator(navController, onParentLocked = { isParentUnlocked = false })
    }

    PlayTimeEffects(current = backStackEntry, navigator = navigator)

    val items = listOf(
        TopLevelItem(stringResource(R.string.nav_garden), Landing, Icons.Default.Home, destination?.hasRoute<Landing>() == true),
        TopLevelItem(stringResource(R.string.nav_learn), Learn, null, destination?.hasRoute<Learn>() == true, emoji = "📚"),
        TopLevelItem(stringResource(R.string.nav_progress), Stats, Icons.Default.Star, destination?.hasRoute<Stats>() == true),
        TopLevelItem(stringResource(R.string.nav_settings), Settings, Icons.Default.Settings, destination?.hasRoute<Settings>() == true)
    )
    // Re-lock the parent gate as soon as the adult leaves Progress/Settings, so a child who
    // picks the device up cannot walk straight back in.
    val onProtectedScreen = destination?.hasRoute<Stats>() == true ||
        destination?.hasRoute<Settings>() == true ||
        destination?.hasRoute<Privacy>() == true
    LaunchedEffect(onProtectedScreen) {
        if (!onProtectedScreen) isParentUnlocked = false
    }

    // Bottom bar only on top-level screens; games use the full screen.
    val showBottomBar = items.any { it.selected }

    pendingRoute?.let { targetRoute ->
        ParentGateDialog(
            onSuccess = {
                pendingRoute = null
                isParentUnlocked = true
                navigator.switchTab(targetRoute)
            },
            onDismiss = { pendingRoute = null }
        )
    }

    // One sky-and-clouds background behind every screen; the Scaffold itself is see-through.
    SkyBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
                        items.forEach { item ->
                            NavigationBarItem(
                                selected = item.selected,
                                onClick = {
                                    if (isProtected(item.route) && !isParentUnlocked) {
                                        pendingRoute = item.route
                                    } else {
                                        navigator.switchTab(item.route)
                                    }
                                },
                                icon = {
                                    if (item.icon != null) Icon(item.icon, contentDescription = null)
                                    else Text(item.emoji.orEmpty(), fontSize = 22.sp)
                                },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            // Short fades only: nothing slides or zooms, so it is gentle with Reduce motion too.
            NavHost(
                navController = navController,
                startDestination = GardenGraph,
                modifier = Modifier.padding(padding),
                enterTransition = { fadeIn(tween(FADE_MS)) },
                exitTransition = { fadeOut(tween(FADE_MS)) },
                popEnterTransition = { fadeIn(tween(FADE_MS)) },
                popExitTransition = { fadeOut(tween(FADE_MS)) }
            ) {
                appGraph(navigator) { route, nav -> AppScreen(route, nav) }
            }
        }
    }
}

private const val FADE_MS = 200
