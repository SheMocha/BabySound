package com.luniva.monetization.entitlement

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val Context.entitlementDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "luniva_entitlement_cache"
)

/**
 * Centralized Premium entitlement manager for Luniva.
 *
 * SECURITY BOUNDARY:
 * - Local DataStore cache is NEVER treated as independent proof of purchase.
 * - Entitlements are only written after Google Play Billing verifies active purchases.
 * - On every app startup/resume when Play Billing connects, [applyLivePlayPurchases]
 *   reconciles against live Google Play records and immediately revokes expired,
 *   cancelled, or refunded purchases.
 * - For maximum production anti-tampering, pair with server-side verification via
 *   Google Play Developer API + Real-Time Developer Notifications (RTDN).
 */
class PremiumEntitlementManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private object Keys {
        val CACHED_ACCESS_LEVEL = stringPreferencesKey("cached_access_level")
        val CACHED_TOKEN_HASH = stringPreferencesKey("cached_token_hash")
        val LAST_VERIFIED_EPOCH_MS = longPreferencesKey("last_verified_epoch_ms")
        val CACHED_AUTO_RENEWING = booleanPreferencesKey("cached_auto_renewing")
    }

    private val _entitlementState = MutableStateFlow(PremiumEntitlementState())
    val entitlementState: StateFlow<PremiumEntitlementState> = _entitlementState.asStateFlow()

    @Volatile
    private var hasReceivedLivePlayUpdate: Boolean = false

    init {
        loadOfflineGraceCacheIfNeeded()
    }

    private fun loadOfflineGraceCacheIfNeeded() {
        scope.launch {
            val prefs = context.entitlementDataStore.data.first()
            if (hasReceivedLivePlayUpdate) return@launch
            val cachedLevel = PremiumAccessLevel.fromCode(prefs[Keys.CACHED_ACCESS_LEVEL])
            val tokenHash = prefs[Keys.CACHED_TOKEN_HASH].orEmpty()
            val lastVerified = prefs[Keys.LAST_VERIFIED_EPOCH_MS] ?: 0L
            val autoRenewing = prefs[Keys.CACHED_AUTO_RENEWING] ?: false

            val fallback = EntitlementResolver.resolveOfflineFallback(
                cachedLevel = cachedLevel,
                cachedTokenHash = tokenHash,
                lastVerifiedEpochMs = lastVerified,
                cachedAutoRenewing = autoRenewing,
                nowEpochMs = System.currentTimeMillis()
            )
            if (!hasReceivedLivePlayUpdate) {
                _entitlementState.value = fallback
            }
        }
    }

    /**
     * Reconciles entitlement state strictly from live Google Play Billing purchases.
     * Immediately downgrades and clears local cache if no active purchase exists.
     */
    fun applyLivePlayPurchases(records: List<VerifiedPurchaseRecord>) {
        val now = System.currentTimeMillis()
        val resolved = EntitlementResolver.resolveFromLivePlayPurchases(records, now)
        hasReceivedLivePlayUpdate = true
        _entitlementState.value = resolved

        val activeTokenHash = records
            .firstOrNull { it.isPurchased && !it.isPending }
            ?.purchaseTokenHash
            .orEmpty()

        scope.launch {
            context.entitlementDataStore.edit { prefs ->
                if (resolved.isPremium && activeTokenHash.isNotBlank()) {
                    prefs[Keys.CACHED_ACCESS_LEVEL] = resolved.accessLevel.storageCode
                    prefs[Keys.CACHED_TOKEN_HASH] = activeTokenHash
                    prefs[Keys.LAST_VERIFIED_EPOCH_MS] = now
                    prefs[Keys.CACHED_AUTO_RENEWING] = resolved.isAutoRenewing
                } else {
                    // Explicitly clear stale cached entitlement upon expiration, cancellation, or refund
                    prefs.remove(Keys.CACHED_ACCESS_LEVEL)
                    prefs.remove(Keys.CACHED_TOKEN_HASH)
                    prefs.remove(Keys.LAST_VERIFIED_EPOCH_MS)
                    prefs.remove(Keys.CACHED_AUTO_RENEWING)
                }
            }
        }
    }

    /**
     * Invoked when Play Billing is unavailable or device is offline during refresh.
     * Re-evaluates bounded offline grace cache without granting unverified access.
     */
    fun handleBillingUnavailable() {
        scope.launch {
            val prefs = context.entitlementDataStore.data.first()
            val cachedLevel = PremiumAccessLevel.fromCode(prefs[Keys.CACHED_ACCESS_LEVEL])
            val tokenHash = prefs[Keys.CACHED_TOKEN_HASH].orEmpty()
            val lastVerified = prefs[Keys.LAST_VERIFIED_EPOCH_MS] ?: 0L
            val autoRenewing = prefs[Keys.CACHED_AUTO_RENEWING] ?: false

            _entitlementState.value = EntitlementResolver.resolveOfflineFallback(
                cachedLevel = cachedLevel,
                cachedTokenHash = tokenHash,
                lastVerifiedEpochMs = lastVerified,
                cachedAutoRenewing = autoRenewing,
                nowEpochMs = System.currentTimeMillis()
            )
        }
    }
}
