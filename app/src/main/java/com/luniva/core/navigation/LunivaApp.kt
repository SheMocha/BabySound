package com.luniva.core.navigation

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.luniva.features.mixstudio.MixStudioScreen
import com.luniva.features.player.SleepTimerSheet
import com.luniva.features.player.SoundPlayerScreen
import com.luniva.features.premium.PremiumScreen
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
    val hostActivity = remember(context) { context.findActivity() }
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

    fun openPremiumScreen() {
        viewModel.clearBillingStatusMessage()
        navController.navigate(LunivaRoutes.PREMIUM) {
            launchSingleTop = true
        }
    }

    /**
     * Adds [soundId] to the simultaneous multi-sound mixer WITHOUT stopping any active tracks,
     * then opens the Mixer / Player screen.
     */
    fun addAndOpenMixerSound(soundId: String) {
        val sound = viewModel.getSoundById(soundId) ?: viewModel.getDefaultSound()
        // Locked Premium sound -> open PremiumScreen WITHOUT interrupting active playback
        if (viewModel.isSoundLocked(sound)) {
            openPremiumScreen()
            return
        }
        ensureNotificationPermissionOnce()
        viewModel.addOrActivateSound(sound, selectTrack = true, startImmediately = true)
        navController.navigate(LunivaRoutes.playerRoute(sound.id)) {
            launchSingleTop = true
        }
    }

    fun popWithSafeBoundaryCheck() {
        navController.popBackStack()
        // Interstitial policy strictly checks: Free, NOT playing, NO timer, consent OK, cooldown met
        viewModel.onSafeNavigationBoundary(hostActivity)
    }

    val activeSound = uiState.activeSound
    val activeCustomMixName = if (uiState.activePreset == null) {
        uiState.activeCustomMix?.name ?: uiState.playback.activeMixName
    } else {
        null
    }
    val isKeyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val showMiniPlayer = !isPlayerRoute &&
        !showTimerSheet &&
        !isKeyboardVisible &&
        activeSound != null &&
        uiState.playback.hasActiveSession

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
                    onRecentSoundSelected = { sound -> addAndOpenMixerSound(sound.id) },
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
                    },
                    onOpenPremium = { openPremiumScreen() },
                    onOpenMixStudio = {
                        navController.navigate(LunivaRoutes.MIX_STUDIO) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(LunivaRoutes.MIX_STUDIO) {
                MixStudioScreen(
                    uiState = uiState,
                    hasMiniPlayer = showMiniPlayer,
                    onBack = { popWithSafeBoundaryCheck() },
                    onPlayPreset = { preset ->
                        ensureNotificationPermissionOnce()
                        val primarySoundId = viewModel.playPresetMix(preset)
                        navController.navigate(LunivaRoutes.playerRoute(primarySoundId)) {
                            launchSingleTop = true
                        }
                    },
                    onPlayCustomMix = { mix ->
                        ensureNotificationPermissionOnce()
                        val primarySoundId = viewModel.playCustomMix(mix)
                        navController.navigate(LunivaRoutes.playerRoute(primarySoundId)) {
                            launchSingleTop = true
                        }
                    },
                    onEditCustomMix = { mix ->
                        ensureNotificationPermissionOnce()
                        val primarySoundId = viewModel.openCustomMixForEdit(mix)
                        navController.navigate(LunivaRoutes.playerRoute(primarySoundId)) {
                            launchSingleTop = true
                        }
                    },
                    onStartEmptyMix = {
                        viewModel.startEmptyCustomMix()
                        navController.navigate(LunivaRoutes.playerRoute(viewModel.getDefaultSound().id)) {
                            launchSingleTop = true
                        }
                    },
                    onSaveCurrentMixAsNew = { name, timerMinutes ->
                        viewModel.saveCurrentMixAsNew(name, timerMinutes)
                    },
                    onSaveChangesToCustomMix = { existingId, name, timerMinutes ->
                        viewModel.saveChangesToActiveCustomMix(existingId, name, timerMinutes)
                    },
                    onRenameCustomMix = { id, newName ->
                        viewModel.renameCustomMix(id, newName)
                    },
                    onDuplicateCustomMix = { id, copyName ->
                        viewModel.duplicateCustomMix(id, copyName)
                    },
                    onDeleteCustomMix = { id ->
                        viewModel.deleteCustomMix(id)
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
                    onBack = { popWithSafeBoundaryCheck() },
                    onSoundSelected = { sound -> addAndOpenMixerSound(sound.id) },
                    onFavoriteToggle = { viewModel.toggleFavorite(it) }
                )
            }

            composable(LunivaRoutes.FAVORITES) {
                FavoritesScreen(
                    uiState = uiState,
                    hasMiniPlayer = showMiniPlayer,
                    onBack = { popWithSafeBoundaryCheck() },
                    onSoundSelected = { sound -> addAndOpenMixerSound(sound.id) },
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
                    onBack = { popWithSafeBoundaryCheck() },
                    onLanguageChanged = { viewModel.setLanguage(it) },
                    onDefaultTimerChanged = { viewModel.setDefaultTimerMinutes(it) },
                    onFadeOutChanged = { viewModel.setTimerFadeOutEnabled(it) },
                    onDefaultVolumeChanged = { viewModel.setDefaultVolume(it) },
                    onOpenPremium = { openPremiumScreen() },
                    onRestorePurchases = { viewModel.restorePurchases() },
                    onDismissBillingMessage = { viewModel.clearBillingStatusMessage() },
                    onOpenAdPrivacy = {
                        hostActivity?.let { viewModel.showPrivacyOptionsForm(it) }
                    }
                )
            }

            composable(LunivaRoutes.PREMIUM) {
                PremiumScreen(
                    uiState = uiState,
                    hasMiniPlayer = showMiniPlayer,
                    onClose = { navController.popBackStack() },
                    onPurchaseProduct = { product ->
                        hostActivity?.let { activity ->
                            viewModel.launchPurchase(activity, product)
                        }
                    },
                    onRestorePurchases = { viewModel.restorePurchases() },
                    onRetryLoadProducts = { viewModel.retryLoadProducts() },
                    onDismissStatusMessage = { viewModel.clearBillingStatusMessage() }
                )
            }

            composable(
                route = LunivaRoutes.PLAYER,
                arguments = listOf(
                    navArgument("soundId") { type = NavType.StringType }
                )
            ) { entry ->
                val routeSoundId = entry.arguments?.getString("soundId")
                val spotlightSound = uiState.activeSound
                    ?: viewModel.getSoundById(routeSoundId)
                    ?: viewModel.getDefaultSound()

                SoundPlayerScreen(
                    sound = spotlightSound,
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onOpenTimer = { showTimerSheet = true },
                    onPreviousSound = {
                        ensureNotificationPermissionOnce()
                        viewModel.selectPreviousTrack(spotlightSound.id)
                    },
                    onNextSound = {
                        ensureNotificationPermissionOnce()
                        viewModel.selectNextTrack(spotlightSound.id)
                    },
                    onTogglePlayPause = {
                        ensureNotificationPermissionOnce()
                        viewModel.toggleMixPlayPause(spotlightSound)
                    },
                    onMasterVolumeChange = { viewModel.setMasterVolume(it) },
                    onToggleFavorite = { viewModel.toggleFavorite(spotlightSound.id) },
                    onSelectTrack = { soundId -> viewModel.selectTrack(soundId) },
                    onToggleTrackEnabled = { soundId ->
                        ensureNotificationPermissionOnce()
                        viewModel.toggleTrackEnabled(soundId)
                    },
                    onTrackVolumeChange = { soundId, volume ->
                        viewModel.setTrackVolume(soundId, volume)
                    },
                    onRemoveTrack = { soundId -> viewModel.removeTrack(soundId) },
                    onAddSoundToMix = { sound ->
                        if (viewModel.isSoundLocked(sound)) {
                            openPremiumScreen()
                        } else {
                            ensureNotificationPermissionOnce()
                            viewModel.addOrActivateSound(sound, selectTrack = true, startImmediately = true)
                        }
                    },
                    onReplaceTrack = { oldSoundId, newSound ->
                        if (viewModel.isSoundLocked(newSound)) {
                            openPremiumScreen()
                        } else {
                            ensureNotificationPermissionOnce()
                            viewModel.replaceTrack(oldSoundId, newSound)
                        }
                    },
                    onSaveAsNewMix = { name, timerMinutes ->
                        viewModel.saveCurrentMixAsNew(name, timerMinutes)
                    },
                    onSaveChangesToCustomMix = { existingId, name, timerMinutes ->
                        viewModel.saveChangesToActiveCustomMix(existingId, name, timerMinutes)
                    },
                    onOpenMixStudio = {
                        navController.navigate(LunivaRoutes.MIX_STUDIO) {
                            launchSingleTop = true
                        }
                    }
                )
            }
        }

        // Redesigned Black Bottom Mini-Player Card (independent from Android notification controls)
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
                    activeTracks = uiState.mixerTracks,
                    activeTrackCount = uiState.activeTrackCount,
                    activePreset = uiState.activePreset,
                    activeCustomMixName = activeCustomMixName,
                    timerState = uiState.playback.timerState,
                    sessionElapsedMs = uiState.playback.sessionElapsedMs,
                    onOpenPlayer = {
                        navController.navigate(LunivaRoutes.playerRoute(activeSound.id)) {
                            launchSingleTop = true
                        }
                    },
                    onTogglePlayPause = {
                        ensureNotificationPermissionOnce()
                        viewModel.toggleMixPlayPause(activeSound)
                    },
                    onStop = { viewModel.stopPlayback() },
                    onSelectTimerShortcut = { minutes ->
                        ensureNotificationPermissionOnce()
                        viewModel.selectOrToggleTimerShortcut(minutes)
                    }
                )
            }
        }
    }

    if (showTimerSheet) {
        SleepTimerSheet(
            timerState = uiState.playback.timerState,
            defaultTimerMinutes = uiState.defaultTimerMinutes,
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
