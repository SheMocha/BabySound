package com.luniva.core.utils

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

enum class AppLanguage(val code: String) {
    SYSTEM("system"),
    ENGLISH("en"),
    TURKISH("tr");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

/**
 * Manages persisted locale resolution for both cold Activity startup (attachBaseContext)
 * and instant live Compose updates without restarting playback.
 */
object LocaleHelper {
    private const val SYNC_PREFS = "luniva_locale_sync"
    private const val KEY_LANGUAGE_CODE = "selected_language_code"

    fun saveLanguageSync(context: Context, language: AppLanguage) {
        context.getSharedPreferences(SYNC_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE_CODE, language.code)
            .apply()
    }

    fun getSavedLanguageSync(context: Context): AppLanguage {
        val code = context.getSharedPreferences(SYNC_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE_CODE, AppLanguage.SYSTEM.code)
        return AppLanguage.fromCode(code)
    }

    /**
     * Resolves the effective Locale:
     * - ENGLISH -> Locale("en")
     * - TURKISH -> Locale("tr")
     * - SYSTEM  -> Uses device locale if Turkish, otherwise defaults to English.
     */
    fun resolveLocale(language: AppLanguage, deviceLocale: Locale = Locale.getDefault()): Locale {
        return when (language) {
            AppLanguage.ENGLISH -> Locale("en")
            AppLanguage.TURKISH -> Locale("tr")
            AppLanguage.SYSTEM -> {
                if (deviceLocale.language.equals("tr", ignoreCase = true)) {
                    Locale("tr")
                } else {
                    Locale("en")
                }
            }
        }
    }

    private fun getDeviceLocale(base: Context): Locale {
        val systemConfig = Resources.getSystem().configuration
        return if (!systemConfig.locales.isEmpty) {
            systemConfig.locales.get(0)
        } else if (!base.resources.configuration.locales.isEmpty) {
            base.resources.configuration.locales.get(0)
        } else {
            Locale.getDefault()
        }
    }

    fun createLocalizedContext(base: Context, language: AppLanguage): Context {
        val targetLocale = resolveLocale(language, getDeviceLocale(base))
        val config = Configuration(base.resources.configuration)
        config.setLocale(targetLocale)
        return base.createConfigurationContext(config)
    }

    /**
     * Wraps [base] (e.g., ComponentActivity) while delegating [getResources] to the localized
     * configuration context. Preserves the Activity ContextWrapper chain required by
     * ActivityResultRegistryOwner, OnBackPressedDispatcherOwner, and startActivity().
     */
    fun createLocalizedContextWrapper(base: Context, language: AppLanguage): Context {
        val localizedConfigContext = createLocalizedContext(base, language)
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = localizedConfigContext.resources
        }
    }
}
