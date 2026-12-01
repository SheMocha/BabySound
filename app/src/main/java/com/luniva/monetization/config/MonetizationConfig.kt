package com.luniva.monetization.config

import com.example.BuildConfig

/**
 * Central configuration for Google Play Billing product IDs and Google AdMob ad units.
 *
 * IMPORTANT — GOOGLE PLAY CONSOLE SETUP REQUIRED:
 * The product IDs below are configuration placeholders that MUST be created and activated
 * in Google Play Console under the app's package (`com.aistudio.luniva.kzmptr`) before
 * real purchases or closed-track billing tests can succeed.
 *
 * IMPORTANT — ADMOB SETUP REQUIRED:
 * Development builds ALWAYS use Google's official test App ID and test Ad Unit IDs.
 * Replace production IDs only when releasing to Google Play after configuring AdMob.
 */
object MonetizationConfig {

    // =========================================================================
    // Google Play Billing Product IDs (Configure matching IDs in Play Console)
    // =========================================================================

    /** Monthly recurring subscription product ID (ProductType.SUBS) — configure in Play Console */
    const val PRODUCT_ID_MONTHLY_SUB = "luniva_premium_monthly"

    /** Yearly recurring subscription product ID (ProductType.SUBS) — configure in Play Console */
    const val PRODUCT_ID_YEARLY_SUB = "luniva_premium_yearly"

    /** One-time non-consumable Lifetime Premium product ID (ProductType.INAPP) — configure in Play Console */
    const val PRODUCT_ID_LIFETIME = "luniva_premium_lifetime"

    val ALL_SUBSCRIPTION_IDS: List<String> = listOf(
        PRODUCT_ID_MONTHLY_SUB,
        PRODUCT_ID_YEARLY_SUB
    )

    val ALL_INAPP_IDS: List<String> = listOf(
        PRODUCT_ID_LIFETIME
    )

    /** Official Google Play subscription management deep link */
    const val PLAY_SUBSCRIPTIONS_URL = "https://play.google.com/store/account/subscriptions"

    // =========================================================================
    // Google AdMob Test & Production Ad Unit Configuration
    // =========================================================================

    /** Official Google AdMob TEST Banner Ad Unit ID (safe for all development & CI builds) */
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"

    /** Official Google AdMob TEST Interstitial Ad Unit ID (safe for all development & CI builds) */
    const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"

    /**
     * Production Ad Unit ID placeholders.
     * Leave blank until real AdMob units are created and verified for production release.
     */
    private const val PROD_BANNER_AD_UNIT_ID = ""
    private const val PROD_INTERSTITIAL_AD_UNIT_ID = ""

    fun bannerAdUnitId(): String {
        if (BuildConfig.DEBUG || PROD_BANNER_AD_UNIT_ID.isBlank()) {
            return TEST_BANNER_AD_UNIT_ID
        }
        return PROD_BANNER_AD_UNIT_ID
    }

    fun interstitialAdUnitId(): String {
        if (BuildConfig.DEBUG || PROD_INTERSTITIAL_AD_UNIT_ID.isBlank()) {
            return TEST_INTERSTITIAL_AD_UNIT_ID
        }
        return PROD_INTERSTITIAL_AD_UNIT_ID
    }

    // =========================================================================
    // Entitlement & Ad Frequency Guardrails
    // =========================================================================

    /**
     * Maximum offline grace duration (72 hours) for a previously Google-Play-verified
     * entitlement when Play Billing is temporarily unreachable (e.g., airplane mode).
     * Never treated as permanent proof; live Play Billing refresh always overrides it.
     */
    const val OFFLINE_ENTITLEMENT_GRACE_MS: Long = 72L * 60L * 60L * 1000L

    /** Minimum elapsed time between interstitial ads (3 minutes) */
    const val INTERSTITIAL_MIN_COOLDOWN_MS: Long = 3L * 60L * 1000L

    /** Minimum safe navigation transitions before first interstitial opportunity */
    const val INTERSTITIAL_MIN_NAVIGATIONS: Int = 4

    /** Hard cap on interstitial impressions per app session */
    const val INTERSTITIAL_MAX_PER_SESSION: Int = 3
}
