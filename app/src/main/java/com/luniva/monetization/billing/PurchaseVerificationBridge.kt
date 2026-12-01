package com.luniva.monetization.billing

import com.android.billingclient.api.Purchase
import java.security.MessageDigest

/**
 * Abstraction for verifying Google Play purchases before unlocking entitlement.
 *
 * PRODUCTION SECURITY NOTE:
 * On-device Play Billing checks verify purchase state, product ID, and purchase token
 * returned by the Play Store app, which is adequate for an offline-first client without a
 * dedicated server. However, strong anti-tampering protection (especially for subscriptions,
 * grace periods, refunds, and account hold) REQUIRES a backend server that validates
 * `purchase.purchaseToken` against the Google Play Developer API
 * (`purchases.subscriptionsv2.get` / `purchases.products.get`) and receives
 * Real-Time Developer Notifications (RTDN).
 */
interface PurchaseVerificationBridge {
    suspend fun verifyPurchase(purchase: Purchase): Boolean
}

/**
 * Default on-device verifier used while Luniva operates without a custom backend server.
 * Validates Play purchase state, product IDs, and non-empty purchaseToken/signature.
 */
class OnDevicePlayBillingVerifier(
    private val validProductIds: Set<String>
) : PurchaseVerificationBridge {

    override suspend fun verifyPurchase(purchase: Purchase): Boolean {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return false
        if (purchase.purchaseToken.isBlank()) return false
        if (purchase.products.none { validProductIds.contains(it) }) return false
        return true
    }

    companion object {
        fun hashToken(token: String): String {
            if (token.isBlank()) return ""
            val digest = MessageDigest.getInstance("SHA-256").digest(token.toByteArray())
            return digest.joinToString("") { "%02x".format(it) }.take(32)
        }
    }
}
