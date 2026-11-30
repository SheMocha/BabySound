package com.luniva.core.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.luniva.core.theme.LunivaNightBlue
import com.luniva.features.common.LunivaMiniPlayer
import com.luniva.features.common.LunivaViewModel
import com.luniva.features.favorites.FavoritesScreen
import com.luniva.features.home.HomeScreen
import com.luniva.features.library.SoundLibraryScreen
import com.luniva.features.player.SleepTimerSheet
import com.luniva.features.player.SoundPlayerScreen
import com.luniva.features.settings.SettingsScreen

@Composable
fun LunivaApp(viewModel: LunivaViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isPlayerRoute = currentRoute?.startsWith("player/") == true

    var showTimerSheet by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var askedNotificationPermission by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Playback works regardless of notification permission */ }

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

    fun openAndPlaySound(soundId: String, replacePlayerEntry: Boolean = false) {
        val sound = viewModel.getSoundById(soundId) ?: viewModel.getDefaultSound()
        ensureNotificationPermissionOnce()
        viewModel.playSound(sound)
        navController.navigate(LunivaRoutes.playerRoute(sound.id)) {
            if (replacePlayerEntry && currentRoute != null) {
                popUpTo(currentRoute) { inclusive = true }
            }
            launchSingleTop = true
        }
    }

    val activeSound = uiState.activeSound
    val showMiniPlayer = !isPlayerRoute && activeSound != null && uiState.playback.hasActiveSession

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LunivaNightBlue)
    ) {
        NavHost(
            navController = navController,
            startDestination = LunivaRoutes.HOME,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(LunivaRoutes.HOME) {
                HomeScreen(
                    uiState = uiState,
                    hasMiniPlayer = showMiniPlayer,
                    onBigPlayClick = {
                        ensureNotificationPermissionOnce()
                        val sound = viewModel.startHomeQuickPlay()
                        navController.navigate(LunivaRoutes.playerRoute(sound.id)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenSounds = {
                        navController.navigate(LunivaRoutes.libraryRoute()) {
                            launchSingleTop = true
                        }
                    },
                    onOpenFavorites = {
                        navController.navigate(LunivaRoutes.FAVORITES) {
                            launchSingleTop = true
                        }
                    },
                    onOpenTimer = { showTimerSheet = true },
                    onOpenSettings = {
                        navController.navigate(LunivaRoutes.SETTINGS) {
                            launchSingleTop = true
                        }
                    }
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
                    hasMiniPlayer = showMiniPlayer,
                    onBack = { navController.popBackStack() },
                    onSoundSelected = { sound -> openAndPlaySound(sound.id) },
                    onFavoriteToggle = { viewModel.toggleFavorite(it) }
                )
            }

            composable(LunivaRoutes.FAVORITES) {
                FavoritesScreen(
                    uiState = uiState,
                    hasMiniPlayer = showMiniPlayer,
                    onBack = { navController.popBackStack() },
                    onSoundSelected = { sound -> openAndPlaySound(sound.id) },
                    onFavoriteToggle = { viewModel.toggleFavorite(it) },
                    onExploreSounds = {
                        navController.navigate(LunivaRoutes.libraryRoute()) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(LunivaRoutes.SETTINGS) {
                SettingsScreen(
                    uiState = uiState,
                    hasMiniPlayer = showMiniPlayer,
                    onBack = { navController.popBackStack() },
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
                val sound = viewModel.getSoundById(soundId) ?: viewModel.getDefaultSound()

                SoundPlayerScreen(
                    sound = sound,
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onOpenTimer = { showTimerSheet = true },
                    onSelectCategory = { category ->
                        val target = viewModel.getFirstSoundInCategory(category)
                        if (target != null && target.id != sound.id) {
                            openAndPlaySound(target.id, replacePlayerEntry = true)
                        }
                    },
                    onPreviousSound = {
                        val prev = viewModel.getPreviousSound(sound.id)
                        openAndPlaySound(prev.id, replacePlayerEntry = true)
                    },
                    onNextSound = {
                        val next = viewModel.getNextSound(sound.id)
                        openAndPlaySound(next.id, replacePlayerEntry = true)
                    },
                    onTogglePlayPause = {
                        ensureNotificationPermissionOnce()
                        viewModel.togglePlayPauseFor(sound)
                    },
                    onVolumeChange = { viewModel.setLiveVolume(it) },
                    onToggleFavorite = { viewModel.toggleFavorite(sound.id) }
                )
            }
        }

        // Compact Bottom Mini-Player (strictly NO progress bar, seek bar, or timeline)
        AnimatedVisibility(
            visible = showMiniPlayer,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            if (activeSound != null) {
                LunivaMiniPlayer(
                    sound = activeSound,
                    isPlaying = uiState.playback.isPlaying,
                    onOpenPlayer = {
                        navController.navigate(LunivaRoutes.playerRoute(activeSound.id)) {
                            launchSingleTop = true
                        }
                    },
                    onTogglePlayPause = {
                        ensureNotificationPermissionOnce()
                        viewModel.toggleCurrentPlayPause()
                    },
                    onStop = { viewModel.stopPlayback() }
                )
            }
        }
    }

    if (showTimerSheet) {
        SleepTimerSheet(
            timerState = uiState.playback.timerState,
            fadeOutEnabled = uiState.timerFadeOutEnabled,
            onSelectDurationMinutes = { minutes ->
                ensureNotificationPermissionOnce()
                if (!uiState.playback.hasActiveSession) {
                    viewModel.startHomeQuickPlay()
                }
                viewModel.startTimer(minutes)
            },
            onToggleFadeOut = { viewModel.setTimerFadeOutEnabled(it) },
            onCancelTimer = { viewModel.cancelTimer() },
            onDismiss = { showTimerSheet = false }
        )
    }
}
