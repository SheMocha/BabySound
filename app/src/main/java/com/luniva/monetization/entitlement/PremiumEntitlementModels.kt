package com.luniva.monetization.entitlement

import com.luniva.monetization.config.MonetizationConfig

enum class PremiumAccessLevel(val storageCode: String) {
    FREE("free"),
    PREMIUM_MONTHLY("monthly"),
    PREMIUM_YEARLY("yearly"),
    PREMIUM_LIFETIME("lifetime");

    val isPremium: Boolean
        get() = this != FREE

    val isSubscription: Boolean
        get() = this == PREMIUM_MONTHLY || this == PREMIUM_YEARLY

    companion object {
        fun fromCode(code: String?): PremiumAccessLevel =
            entries.firstOrNull { it.storageCode == code } ?: FREE
    }
}

enum class EntitlementVerificationSource {
    /** Confirmed directly from live Google Play Billing active purchase query in this session */
    GOOGLE_PLAY_LIVE,

    /**
     * Temporary offline fallback to the last Google-Play-verified purchase while Play Billing
     * is unreachable (e.g., offline device), strictly bounded by OFFLINE_ENTITLEMENT_GRACE_MS.
     */
    OFFLINE_GRACE_CACHE,

    /** Google Play Billing returned a PENDING purchase (not yet settled — Premium stays locked) */
    PENDING_PURCHASE,

    /** Google Play Billing unavailable on device or unable to connect */
    BILLING_UNAVAILABLE,

    /** Verified free tier (no active entitlements in Google Play) */
    FREE_VERIFIED
}

data class PremiumEntitlementState(
    val accessLevel: PremiumAccessLevel = PremiumAccessLevel.FREE,
    val source: EntitlementVerificationSource = EntitlementVerificationSource.FREE_VERIFIED,
    val hasPendingPurchase: Boolean = false,
    val pendingProductId: String? = null,
    val isAutoRenewing: Boolean = false,
    val lastVerifiedEpochMs: Long = 0L
) {
    val isPremium: Boolean
        get() = accessLevel.isPremium
}

/**
 * Simplified, SDK-independent purchase record used by [EntitlementResolver]
 * so all entitlement rules (precedence, pending state, revocation, offline grace)
 * can be deterministically unit-tested offline.
 */
data class VerifiedPurchaseRecord(
    val productId: String,
    val isPurchased: Boolean,
    val isPending: Boolean,
    val isAcknowledged: Boolean,
    val isAutoRenewing: Boolean,
    val purchaseTokenHash: String
)

/**
 * Pure entitlement reconciliation engine.
 *
 * Precedence: LIFETIME > YEARLY > MONTHLY > FREE.
 * Pending purchases NEVER unlock Premium access.
 * When live Google Play query succeeds with empty active purchases, any previously
 * cached subscription/entitlement is immediately revoked (handles expiry/cancellation/refunds).
 */
object EntitlementResolver {

    fun resolveFromLivePlayPurchases(
        records: List<VerifiedPurchaseRecord>,
        nowEpochMs: Long
    ): PremiumEntitlementState {
        val pendingRecord = records.firstOrNull { it.isPending }
        val activePurchased = records.filter { it.isPurchased && !it.isPending }

        val lifetime = activePurchased.firstOrNull {
            it.productId == MonetizationConfig.PRODUCT_ID_LIFETIME
        }
        if (lifetime != null) {
            return PremiumEntitlementState(
                accessLevel = PremiumAccessLevel.PREMIUM_LIFETIME,
                source = EntitlementVerificationSource.GOOGLE_PLAY_LIVE,
                hasPendingPurchase = pendingRecord != null,
                pendingProductId = pendingRecord?.productId,
                isAutoRenewing = false,
                lastVerifiedEpochMs = nowEpochMs
            )
        }

        val yearly = activePurchased.firstOrNull {
            it.productId == MonetizationConfig.PRODUCT_ID_YEARLY_SUB
        }
        if (yearly != null) {
            return PremiumEntitlementState(
                accessLevel = PremiumAccessLevel.PREMIUM_YEARLY,
                source = EntitlementVerificationSource.GOOGLE_PLAY_LIVE,
                hasPendingPurchase = pendingRecord != null,
                pendingProductId = pendingRecord?.productId,
                isAutoRenewing = yearly.isAutoRenewing,
                lastVerifiedEpochMs = nowEpochMs
            )
        }

        val monthly = activePurchased.firstOrNull {
            it.productId == MonetizationConfig.PRODUCT_ID_MONTHLY_SUB
        }
        if (monthly != null) {
            return PremiumEntitlementState(
                accessLevel = PremiumAccessLevel.PREMIUM_MONTHLY,
                source = EntitlementVerificationSource.GOOGLE_PLAY_LIVE,
                hasPendingPurchase = pendingRecord != null,
                pendingProductId = pendingRecord?.productId,
                isAutoRenewing = monthly.isAutoRenewing,
                lastVerifiedEpochMs = nowEpochMs
            )
        }

        // No active purchased entitlement returned by Google Play -> strictly FREE
        return PremiumEntitlementState(
            accessLevel = PremiumAccessLevel.FREE,
            source = if (pendingRecord != null) {
                EntitlementVerificationSource.PENDING_PURCHASE
            } else {
                EntitlementVerificationSource.FREE_VERIFIED
            },
            hasPendingPurchase = pendingRecord != null,
            pendingProductId = pendingRecord?.productId,
            isAutoRenewing = false,
            lastVerifiedEpochMs = nowEpochMs
        )
    }

    /**
     * Resolves temporary offline state when Google Play Billing cannot be reached.
     * - Requires a non-blank Play-verified purchase token hash and a valid timestamp.
     * - Lifetime cache survives offline restart; subscriptions only survive within
     *   [graceWindowMs] so expired subscriptions cannot persist indefinitely offline.
     * - Live Play Billing always overrides this state upon reconnection.
     */
    fun resolveOfflineFallback(
        cachedLevel: PremiumAccessLevel,
        cachedTokenHash: String,
        lastVerifiedEpochMs: Long,
        cachedAutoRenewing: Boolean,
        nowEpochMs: Long,
        graceWindowMs: Long = MonetizationConfig.OFFLINE_ENTITLEMENT_GRACE_MS
    ): PremiumEntitlementState {
        if (!cachedLevel.isPremium || cachedTokenHash.isBlank() || lastVerifiedEpochMs <= 0L) {
            return PremiumEntitlementState(
                accessLevel = PremiumAccessLevel.FREE,
                source = EntitlementVerificationSource.BILLING_UNAVAILABLE,
                lastVerifiedEpochMs = lastVerifiedEpochMs
            )
        }

        val elapsed = (nowEpochMs - lastVerifiedEpochMs).coerceAtLeast(0L)
        val withinOfflineAllowance = cachedLevel == PremiumAccessLevel.PREMIUM_LIFETIME ||
            elapsed <= graceWindowMs

        return if (withinOfflineAllowance) {
            PremiumEntitlementState(
                accessLevel = cachedLevel,
                source = EntitlementVerificationSource.OFFLINE_GRACE_CACHE,
                isAutoRenewing = cachedAutoRenewing,
                lastVerifiedEpochMs = lastVerifiedEpochMs
            )
        } else {
            PremiumEntitlementState(
                accessLevel = PremiumAccessLevel.FREE,
                source = EntitlementVerificationSource.BILLING_UNAVAILABLE,
                lastVerifiedEpochMs = lastVerifiedEpochMs
            )
        }
    }
}
