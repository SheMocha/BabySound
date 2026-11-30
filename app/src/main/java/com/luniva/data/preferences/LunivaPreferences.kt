package com.luniva.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lunivaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "luniva_user_preferences"
)

data class UserPreferencesData(
    val lastPlayedSoundId: String? = null,
    val recentSoundIds: List<String> = emptyList(),
    val favoriteSoundIds: Set<String> = emptySet(),
    val defaultVolume: Float = 0.70f,
    val timerFadeOutEnabled: Boolean = true
)

class LunivaPreferences(private val context: Context) {

    private object Keys {
        val LAST_PLAYED_SOUND_ID = stringPreferencesKey("last_played_sound_id")
        val RECENT_SOUND_IDS = stringPreferencesKey("recent_sound_ids")
        val FAVORITE_SOUND_IDS = stringSetPreferencesKey("favorite_sound_ids")
        val DEFAULT_VOLUME = floatPreferencesKey("default_volume")
        val TIMER_FADE_OUT = booleanPreferencesKey("timer_fade_out")
    }

    val preferencesFlow: Flow<UserPreferencesData> = context.lunivaDataStore.data.map { prefs ->
        val rawRecents = prefs[Keys.RECENT_SOUND_IDS].orEmpty()
        val recentList = rawRecents
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        UserPreferencesData(
            lastPlayedSoundId = prefs[Keys.LAST_PLAYED_SOUND_ID],
            recentSoundIds = recentList,
            favoriteSoundIds = prefs[Keys.FAVORITE_SOUND_IDS].orEmpty(),
            defaultVolume = (prefs[Keys.DEFAULT_VOLUME] ?: 0.70f).coerceIn(0.05f, 1.0f),
            timerFadeOutEnabled = prefs[Keys.TIMER_FADE_OUT] ?: true
        )
    }

    suspend fun recordSoundPlayed(soundId: String) {
        context.lunivaDataStore.edit { prefs ->
            prefs[Keys.LAST_PLAYED_SOUND_ID] = soundId
            val current = prefs[Keys.RECENT_SOUND_IDS]
                .orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != soundId }
            val updated = (listOf(soundId) + current).take(6)
            prefs[Keys.RECENT_SOUND_IDS] = updated.joinToString(",")
        }
    }

    suspend fun toggleFavorite(soundId: String) {
        context.lunivaDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_SOUND_IDS].orEmpty().toMutableSet()
            if (current.contains(soundId)) {
                current.remove(soundId)
            } else {
                current.add(soundId)
            }
            prefs[Keys.FAVORITE_SOUND_IDS] = current
        }
    }

    suspend fun setDefaultVolume(volume: Float) {
        context.lunivaDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_VOLUME] = volume.coerceIn(0.05f, 1.0f)
        }
    }

    suspend fun setTimerFadeOutEnabled(enabled: Boolean) {
        context.lunivaDataStore.edit { prefs ->
            prefs[Keys.TIMER_FADE_OUT] = enabled
        }
    }
}
