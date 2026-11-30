package com.luniva.core.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.luniva.core.theme.LunivaBackground
import com.luniva.core.theme.LunivaPrimaryAccent
import com.luniva.core.theme.LunivaSurface
import com.luniva.core.theme.LunivaSurfaceSecondary
import com.luniva.core.theme.LunivaTextMuted
import com.luniva.core.theme.LunivaTextPrimary
import com.luniva.features.common.LunivaMiniPlayer
import com.luniva.features.common.LunivaViewModel
import com.luniva.features.favorites.FavoritesScreen
import com.luniva.features.home.HomeScreen
import com.luniva.features.library.SoundLibraryScreen
import com.luniva.features.player.SoundPlayerScreen
import com.luniva.features.settings.SettingsScreen

private data class BottomNavDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TOP_LEVEL_DESTINATIONS = listOf(
    BottomNavDestination(
        route = LunivaRoutes.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    BottomNavDestination(
        route = LunivaRoutes.LIBRARY,
        labelRes = R.string.nav_sounds,
        selectedIcon = Icons.Rounded.GraphicEq,
        unselectedIcon = Icons.Outlined.GraphicEq,
        testTag = "nav_sounds"
    ),
    BottomNavDestination(
        route = LunivaRoutes.FAVORITES,
        labelRes = R.string.nav_favorites,
        selectedIcon = Icons.Rounded.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        testTag = "nav_favorites"
    ),
    BottomNavDestination(
        route = LunivaRoutes.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

@Composable
fun LunivaApp(viewModel: LunivaViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isPlayerRoute = currentRoute?.startsWith("player/") == true

    val context = LocalContext.current
    var askedNotificationPermission by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Media playback works whether granted or denied */ }

    fun ensureNotificationPermissionOnce() {
        if (!askedNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            askedNotificationPermission = true
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openSoundPlayer(soundId: String, autoPlayIfReady: Boolean = false) {
        val sound = viewModel.getSoundById(soundId)
        if (autoPlayIfReady && sound != null && sound.isPlayableNow) {
            ensureNotificationPermissionOnce()
            viewModel.playSound(sound)
        }
        navController.navigate(LunivaRoutes.playerRoute(soundId)) {
            launchSingleTop = true
        }
    }

    val activeSound = uiState.activeSound
    val showMiniPlayer = !isPlayerRoute && activeSound != null && uiState.playback.hasActiveSession

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(LunivaBackground)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail && !isPlayerRoute) {
                NavigationRail(
                    containerColor = LunivaSurface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                ) {
                    TOP_LEVEL_DESTINATIONS.forEach { destination ->
                        val selected = isRouteSelected(currentRoute, destination.route)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(destination.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                    contentDescription = stringResource(id = destination.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(id = destination.labelRes),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = LunivaPrimaryAccent,
                                selectedTextColor = LunivaPrimaryAccent,
                                indicatorColor = LunivaSurfaceSecondary,
                                unselectedIconColor = LunivaTextMuted,
                                unselectedTextColor = LunivaTextMuted
                            ),
                            modifier = Modifier.testTag(destination.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = LunivaBackground,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!isPlayerRoute) {
                        Column(modifier = Modifier.background(LunivaBackground)) {
                            AnimatedVisibility(
                                visible = showMiniPlayer,
                                enter = slideInVertically { it },
                                exit = slideOutVertically { it }
                            ) {
                                if (activeSound != null) {
                                    LunivaMiniPlayer(
                                        sound = activeSound,
                                        isPlaying = uiState.playback.isPlaying,
                                        timerState = uiState.playback.timerState,
                                        onOpenPlayer = { openSoundPlayer(activeSound.id) },
                                        onTogglePlayPause = {
                                            ensureNotificationPermissionOnce()
                                            viewModel.toggleCurrentPlayPause()
                                        },
                                        onStop = { viewModel.stopPlayback() }
                                    )
                                }
                            }

                            if (!useNavigationRail) {
                                NavigationBar(
                                    containerColor = LunivaSurface,
                                    contentColor = LunivaTextPrimary,
                                    tonalElevation = 0.dp
                                ) {
                                    TOP_LEVEL_DESTINATIONS.forEach { destination ->
                                        val selected = isRouteSelected(currentRoute, destination.route)
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTopLevel(destination.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                                    contentDescription = stringResource(id = destination.labelRes)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = stringResource(id = destination.labelRes),
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = LunivaPrimaryAccent,
                                                selectedTextColor = LunivaPrimaryAccent,
                                                indicatorColor = LunivaSurfaceSecondary,
                                                unselectedIconColor = LunivaTextMuted,
                                                unselectedTextColor = LunivaTextMuted
                                            ),
                                            modifier = Modifier.testTag(destination.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isPlayerRoute) androidx.compose.foundation.layout.PaddingValues(0.dp) else innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = LunivaRoutes.HOME
                    ) {
                        composable(LunivaRoutes.HOME) {
                            HomeScreen(
                                uiState = uiState,
                                onQuickPlayClick = {
                                    ensureNotificationPermissionOnce()
                                    viewModel.quickPlay()
                                },
                                onSoundClick = { sound ->
                                    openSoundPlayer(sound.id, autoPlayIfReady = false)
                                },
                                onSoundPlayPause = { sound ->
                                    ensureNotificationPermissionOnce()
                                    viewModel.togglePlayPauseFor(sound)
                                },
                                onFavoriteToggle = { viewModel.toggleFavorite(it) },
                                onCategoryClick = { category ->
                                    navController.navigate(LunivaRoutes.libraryRoute(category.id)) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                    }
                                },
                                onSeeAllSounds = { navigateTopLevel(LunivaRoutes.LIBRARY) }
                            )
                        }

                        composable(
                            route = LunivaRoutes.LIBRARY_WITH_ARG,
                            arguments = listOf(
                                navArgument("category") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { entry ->
                            val categoryArg = entry.arguments?.getString("category")
                            SoundLibraryScreen(
                                uiState = uiState,
                                initialCategoryId = categoryArg,
                                onSoundClick = { sound ->
                                    openSoundPlayer(sound.id, autoPlayIfReady = false)
                                },
                                onSoundPlayPause = { sound ->
                                    ensureNotificationPermissionOnce()
                                    viewModel.togglePlayPauseFor(sound)
                                },
                                onFavoriteToggle = { viewModel.toggleFavorite(it) }
                            )
                        }

                        composable(LunivaRoutes.FAVORITES) {
                            FavoritesScreen(
                                uiState = uiState,
                                onSoundClick = { sound ->
                                    openSoundPlayer(sound.id, autoPlayIfReady = false)
                                },
                                onSoundPlayPause = { sound ->
                                    ensureNotificationPermissionOnce()
                                    viewModel.togglePlayPauseFor(sound)
                                },
                                onFavoriteToggle = { viewModel.toggleFavorite(it) },
                                onExploreSounds = { navigateTopLevel(LunivaRoutes.LIBRARY) }
                            )
                        }

                        composable(LunivaRoutes.SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                onFadeOutChanged = { viewModel.setTimerFadeOutEnabled(it) },
                                onDefaultVolumeChanged = { viewModel.setDefaultVolume(it) }
                            )
                        }

                        composable(
                            route = LunivaRoutes.PLAYER,
                            arguments = listOf(
                                navArgument("soundId") { type = NavType.StringType }
                            )
                        ) { entry ->
                            val soundId = entry.arguments?.getString("soundId")
                            val sound = viewModel.getSoundById(soundId)
                                ?: uiState.quickPlaySound
                                ?: uiState.allSounds.first()

                            SoundPlayerScreen(
                                sound = sound,
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onBrowsePlayable = {
                                    navController.popBackStack()
                                    navigateTopLevel(LunivaRoutes.LIBRARY)
                                },
                                onTogglePlayPause = {
                                    ensureNotificationPermissionOnce()
                                    viewModel.togglePlayPauseFor(sound)
                                },
                                onStop = { viewModel.stopPlayback() },
                                onVolumeChange = { viewModel.setLiveVolume(it) },
                                onStartTimer = { minutes ->
                                    ensureNotificationPermissionOnce()
                                    if (!uiState.playback.isPlaying && sound.isPlayableNow) {
                                        viewModel.playSound(sound)
                                    }
                                    viewModel.startTimer(minutes)
                                },
                                onCancelTimer = { viewModel.cancelTimer() },
                                onToggleFadeOut = { viewModel.setTimerFadeOutEnabled(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(sound.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun isRouteSelected(currentRoute: String?, targetRoute: String): Boolean {
    if (currentRoute == null) return false
    if (targetRoute == LunivaRoutes.LIBRARY) {
        return currentRoute.startsWith(LunivaRoutes.LIBRARY)
    }
    return currentRoute == targetRoute
}
