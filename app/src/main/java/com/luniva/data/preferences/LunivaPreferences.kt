package com.luniva.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.luniva.core.utils.AppLanguage
import com.luniva.core.utils.LocaleHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lunivaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "luniva_user_preferences"
)

data class UserPreferencesData(
    val lastPlayedSoundId: String? = null,
    val recentSoundIds: List<String> = emptyList(),
    val favoriteSoundIds: Set<String> = emptySet(),
    val language: AppLanguage = AppLanguage.SYSTEM,
    val defaultTimerMinutes: Int = 30,
    val defaultVolume: Float = 0.70f,
    val timerFadeOutEnabled: Boolean = true
)

class LunivaPreferences(private val context: Context) {

    companion object {
        const val MAX_RECENT_SOUNDS = 10
        val SUPPORTED_DEFAULT_TIMERS = listOf(0, 15, 30, 45, 60, 90)

        /**
         * Pure helper for updating recent history: moves [soundId] to the front,
         * eliminates duplicates, and caps length to [maxSize].
         */
        fun buildUpdatedRecentHistory(
            currentIds: List<String>,
            soundId: String,
            maxSize: Int = MAX_RECENT_SOUNDS
        ): List<String> {
            val cleanId = soundId.trim()
            if (cleanId.isEmpty()) return currentIds.take(maxSize)
            return (listOf(cleanId) + currentIds.filter { it.isNotBlank() && it != cleanId })
                .take(maxSize)
        }
    }

    private object Keys {
        val LAST_PLAYED_SOUND_ID = stringPreferencesKey("last_played_sound_id")
        val RECENT_SOUND_IDS = stringPreferencesKey("recent_sound_ids")
        val FAVORITE_SOUND_IDS = stringSetPreferencesKey("favorite_sound_ids")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val DEFAULT_TIMER_MINUTES = intPreferencesKey("default_timer_minutes")
        val DEFAULT_VOLUME = floatPreferencesKey("default_volume")
        val TIMER_FADE_OUT = booleanPreferencesKey("timer_fade_out")
    }

    val preferencesFlow: Flow<UserPreferencesData> = context.lunivaDataStore.data.map { prefs ->
        val rawRecents = prefs[Keys.RECENT_SOUND_IDS].orEmpty()
        val recentList = rawRecents
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_RECENT_SOUNDS)

        UserPreferencesData(
            lastPlayedSoundId = prefs[Keys.LAST_PLAYED_SOUND_ID],
            recentSoundIds = recentList,
            favoriteSoundIds = prefs[Keys.FAVORITE_SOUND_IDS].orEmpty(),
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE_CODE]),
            defaultTimerMinutes = (prefs[Keys.DEFAULT_TIMER_MINUTES] ?: 30).coerceIn(0, 480),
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
                .filter { it.isNotEmpty() }
            val updated = buildUpdatedRecentHistory(current, soundId, MAX_RECENT_SOUNDS)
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

    suspend fun setLanguage(language: AppLanguage) {
        LocaleHelper.saveLanguageSync(context, language)
        context.lunivaDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = language.code
        }
    }

    suspend fun setDefaultTimerMinutes(minutes: Int) {
        context.lunivaDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_TIMER_MINUTES] = minutes.coerceIn(0, 480)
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
