package com.luniva

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.luniva.audio.service.PlaybackUiState
import com.luniva.audio.timer.SleepTimerState
import com.luniva.core.theme.LunivaTheme
import com.luniva.data.models.SoundCategory
import com.luniva.data.repositories.SoundCatalogRepository
import com.luniva.features.common.LunivaMiniPlayer
import com.luniva.features.common.LunivaUiState
import com.luniva.features.home.HomeScreen
import com.luniva.features.player.SoundPlayerScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LunivaCoreVerificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun all22CatalogSoundsHaveValidNonEmptyWavAssets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = SoundCatalogRepository(context)

        assertEquals(22, catalog.allSounds.size)
        assertEquals(4, SoundCategory.entries.size)

        catalog.allSounds.forEach { sound ->
            assertTrue("Missing asset for ${sound.id}", sound.isAssetAvailable)
            assertTrue("Sound ${sound.id} must be playable", sound.isPlayableNow)
            val header = context.assets.open("sounds/${sound.assetFileName}").use { stream ->
                val bytes = ByteArray(12)
                val read = stream.read(bytes)
                assertEquals(12, read)
                String(bytes, 0, 4) + String(bytes, 8, 4)
            }
            assertEquals("Valid RIFF/WAVE header for ${sound.id}", "RIFFWAVE", header)
        }
    }

    @Test
    fun catalogPreviousAndNextCycleAcrossSounds() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = SoundCatalogRepository(context)
        val first = catalog.allSounds.first()
        val next = catalog.getNextSound(first.id)
        val prevFromFirst = catalog.getPreviousSound(first.id)

        assertNotEquals(first.id, next.id)
        assertEquals(catalog.allSounds.last().id, prevFromFirst.id)
        assertEquals(first.id, catalog.getPreviousSound(next.id).id)
    }

    @Test
    fun sleepTimerStateFormatsRemainingTimeCleanly() {
        val underOneHour = SleepTimerState(isActive = true, totalDurationMs = 900_000L, remainingMs = 899_100L)
        assertEquals("15:00", underOneHour.formattedRemaining())

        val overOneHour = SleepTimerState(isActive = true, totalDurationMs = 5_400_000L, remainingMs = 5_400_000L)
        assertEquals("1:30:00", overOneHour.formattedRemaining())
    }

    @Test
    fun bottomMiniPlayerDisplaysBlackMediaCardTimerShortcutsAndNonSeekingProgress() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rainSound = SoundCatalogRepository(context).getById("rain")!!
        var selectedMinutes: Int? = null

        composeTestRule.setContent {
            LunivaTheme {
                LunivaMiniPlayer(
                    sound = rainSound,
                    isPlaying = true,
                    sessionElapsedMs = 275_000L, // 04:35
                    timerState = SleepTimerState(
                        isActive = true,
                        totalDurationMs = 1_800_000L, // 30 min
                        remainingMs = 1_525_000L
                    ),
                    onOpenPlayer = {},
                    onTogglePlayPause = {},
                    onStop = {},
                    onSelectTimerShortcut = { selectedMinutes = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Top section: rounded square artwork, Luniva header, title, tap hint, Play/Pause, Stop
        composeTestRule.onNodeWithTag("mini_player_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mini_player_icon").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mini_player_app_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mini_player_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mini_player_tap_hint").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mini_player_play_pause").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mini_player_stop").assertIsDisplayed()

        // Middle section: 15 / 30 / 60 stopwatch timer shortcuts
        composeTestRule.onNodeWithTag("mini_player_timer_15").assertIsDisplayed().performClick()
        assertEquals(15, selectedMinutes)
        composeTestRule.onNodeWithTag("mini_player_timer_30").assertIsDisplayed().performClick()
        assertEquals(30, selectedMinutes)
        composeTestRule.onNodeWithTag("mini_player_timer_60").assertIsDisplayed().performClick()
        assertEquals(60, selectedMinutes)

        // Bottom section: non-seeking progress bar + elapsed + remaining time (no interactive Slider)
        composeTestRule.onNodeWithTag("mini_player_elapsed_time").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mini_player_progress_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mini_player_total_or_remaining_time").assertIsDisplayed()
        composeTestRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .assertCountEquals(0)
    }

    @Test
    fun homeScreenDisplaysPlayButtonAndAllFourShortcuts() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = SoundCatalogRepository(context)
        var openedSounds = false

        composeTestRule.setContent {
            LunivaTheme {
                HomeScreen(
                    uiState = LunivaUiState(
                        allSounds = catalog.allSounds,
                        quickPlaySound = catalog.getDefaultSound()
                    ),
                    hasMiniPlayer = false,
                    onBigPlayClick = {},
                    onRecentSoundSelected = {},
                    onOpenSounds = { openedSounds = true },
                    onOpenFavorites = {},
                    onOpenTimer = {},
                    onOpenSettings = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_play_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_shortcut_sounds").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("home_shortcut_favorites").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_shortcut_timer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_shortcut_settings").assertIsDisplayed()

        assertTrue(openedSounds)
    }

    @Test
    fun mainSoundPlayerDisplaysMixerTrackSlidersTimerVolumeAndPrevPlayNextControls() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = SoundCatalogRepository(context)
        val hairDryer = catalog.getById("hair_dryer")!!
        val washingMachine = catalog.getById("washing_machine")!!
        var nextClicked = false
        var prevClicked = false

        composeTestRule.setContent {
            LunivaTheme {
                SoundPlayerScreen(
                    sound = hairDryer,
                    uiState = LunivaUiState(
                        allSounds = catalog.allSounds,
                        activeSound = hairDryer,
                        mixerTracks = listOf(
                            com.luniva.features.common.MixerTrackUiModel(
                                sound = hairDryer,
                                volume = 0.70f,
                                isEnabled = true,
                                isActuallyPlaying = true
                            ),
                            com.luniva.features.common.MixerTrackUiModel(
                                sound = washingMachine,
                                volume = 0.35f,
                                isEnabled = true,
                                isActuallyPlaying = true
                            )
                        ),
                        playback = PlaybackUiState(
                            selectedSoundId = hairDryer.id,
                            isPlaying = true,
                            hasActiveSession = true,
                            masterVolume = 0.80f
                        )
                    ),
                    onBack = {},
                    onOpenTimer = {},
                    onPreviousSound = { prevClicked = true },
                    onNextSound = { nextClicked = true },
                    onTogglePlayPause = {},
                    onMasterVolumeChange = {},
                    onToggleFavorite = {},
                    onSelectTrack = {},
                    onToggleTrackEnabled = {},
                    onTrackVolumeChange = { _, _ -> },
                    onRemoveTrack = {},
                    onAddSoundToMix = {},
                    onReplaceTrack = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("player_timer_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mixer_tracks_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mixer_track_slider_hair_dryer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mixer_track_slider_washing_machine").assertIsDisplayed()
        composeTestRule.onNodeWithTag("player_illustration_hair_dryer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("player_sound_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("player_previous_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("player_play_pause_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("player_next_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("player_volume_slider").assertIsDisplayed()

        assertTrue(prevClicked)
        assertTrue(nextClicked)
    }
}
