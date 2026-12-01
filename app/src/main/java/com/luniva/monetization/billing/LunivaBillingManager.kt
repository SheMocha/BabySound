package com.luniva.monetization.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.luniva.monetization.config.MonetizationConfig
import com.luniva.monetization.entitlement.PremiumEntitlementManager
import com.luniva.monetization.entitlement.VerifiedPurchaseRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min

enum class BillingPlanType {
    MONTHLY_SUBSCRIPTION,
    YEARLY_SUBSCRIPTION,
    LIFETIME_ONE_TIME
}

/**
 * Represents a real Google Play product fetched dynamically from Google Play Billing.
 * Prices and billing periods come EXCLUSIVELY from Google Play ProductDetails — never invented.
 */
data class StoreProductUiModel(
    val productId: String,
    val planType: BillingPlanType,
    val formattedPrice: String,
    val billingPeriodIso: String?,
    val isRecurring: Boolean,
    val offerToken: String?,
    val productDetails: ProductDetails
)

enum class BillingStatusMessage {
    NONE,
    PURCHASE_SUCCESS,
    PURCHASE_PENDING,
    PURCHASE_CANCELLED,
    ITEM_ALREADY_OWNED,
    RESTORE_SUCCESS,
    RESTORE_NONE_FOUND,
    BILLING_UNAVAILABLE,
    PRODUCTS_UNAVAILABLE,
    GENERIC_ERROR
}

data class BillingUiState(
    val isConnecting: Boolean = false,
    val isBillingAvailable: Boolean = true,
    val isLoadingProducts: Boolean = false,
    val isRestoring: Boolean = false,
    val isLaunchingPurchase: Boolean = false,
    val monthlyProduct: StoreProductUiModel? = null,
    val yearlyProduct: StoreProductUiModel? = null,
    val lifetimeProduct: StoreProductUiModel? = null,
    val statusMessage: BillingStatusMessage = BillingStatusMessage.NONE,
    val lastBillingResponseCode: Int? = null
) {
    val hasAnyAvailableProduct: Boolean
        get() = monthlyProduct != null || yearlyProduct != null || lifetimeProduct != null
}

/**
 * Official Google Play Billing Library (7.x) manager for Luniva.
 *
 * Handles:
 * - Dynamic product details query (Monthly Sub, Yearly Sub, Lifetime One-Time Purchase)
 * - Launch of Google Play Billing purchase flow
 * - Purchase verification via [PurchaseVerificationBridge]
 * - Mandatory purchase acknowledgement within Google Play's 3-day window
 * - Restore purchases & lifecycle subscription status refresh
 * - Pending, cancelled, expired, refunded, and unavailable states
 *
 * STRICT RULE: Never simulates purchases or unlocks Premium without a verified Play Purchase.
 */
class LunivaBillingManager(
    context: Context,
    private val entitlementManager: PremiumEntitlementManager,
    private val verificationBridge: PurchaseVerificationBridge = OnDevicePlayBillingVerifier(
        validProductIds = (MonetizationConfig.ALL_SUBSCRIPTION_IDS + MonetizationConfig.ALL_INAPP_IDS).toSet()
    )
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _billingState = MutableStateFlow(BillingUiState(isConnecting = true, isLoadingProducts = true))
    val billingState: StateFlow<BillingUiState> = _billingState.asStateFlow()

    @Volatile
    private var reconnectAttempt = 0

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .build()

    fun startConnectionAndSync() {
        if (billingClient.isReady) {
            scope.launch {
                queryAllProductsInternal()
                refreshEntitlementsInternal(isUserRestore = false)
            }
            return
        }

        _billingState.update { it.copy(isConnecting = true) }
        runCatching {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        reconnectAttempt = 0
                        _billingState.update {
                            it.copy(
                                isConnecting = false,
                                isBillingAvailable = true,
                                lastBillingResponseCode = billingResult.responseCode
                            )
                        }
                        scope.launch {
                            queryAllProductsInternal()
                            refreshEntitlementsInternal(isUserRestore = false)
                        }
                    } else {
                        Log.w(TAG, "Billing setup failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
                        _billingState.update {
                            it.copy(
                                isConnecting = false,
                                isLoadingProducts = false,
                                isBillingAvailable = false,
                                lastBillingResponseCode = billingResult.responseCode
                            )
                        }
                        entitlementManager.handleBillingUnavailable()
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _billingState.update { it.copy(isConnecting = false) }
                    scheduleReconnect()
                }
            })
        }.onFailure { error ->
            Log.e(TAG, "Failed to start BillingClient connection", error)
            _billingState.update {
                it.copy(
                    isConnecting = false,
                    isLoadingProducts = false,
                    isBillingAvailable = false
                )
            }
            entitlementManager.handleBillingUnavailable()
        }
    }

    private fun scheduleReconnect() {
        if (reconnectAttempt >= MAX_RECONNECT_ATTEMPTS) return
        val delayMs = min(30_000L, 1_500L * (1L shl reconnectAttempt))
        reconnectAttempt += 1
        scope.launch {
            delay(delayMs)
            if (!billingClient.isReady) {
                startConnectionAndSync()
            }
        }
    }

    fun refreshProductsAndEntitlements() {
        if (!billingClient.isReady) {
            startConnectionAndSync()
            return
        }
        scope.launch {
            queryAllProductsInternal()
            refreshEntitlementsInternal(isUserRestore = false)
        }
    }

    fun restorePurchases() {
        _billingState.update {
            it.copy(
                isRestoring = true,
                statusMessage = BillingStatusMessage.NONE
            )
        }
        if (!billingClient.isReady) {
            startConnectionAndSync()
            scope.launch {
                delay(1_200L)
                if (billingClient.isReady) {
                    refreshEntitlementsInternal(isUserRestore = true)
                } else {
                    _billingState.update {
                        it.copy(
                            isRestoring = false,
                            statusMessage = BillingStatusMessage.BILLING_UNAVAILABLE
                        )
                    }
                }
            }
            return
        }
        scope.launch {
            refreshEntitlementsInternal(isUserRestore = true)
        }
    }

    fun launchPurchaseFlow(activity: Activity, product: StoreProductUiModel) {
        if (!billingClient.isReady) {
            _billingState.update { it.copy(statusMessage = BillingStatusMessage.BILLING_UNAVAILABLE) }
            startConnectionAndSync()
            return
        }

        val productDetailsParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(product.productDetails)

        if (product.isRecurring) {
            val offerToken = product.offerToken
            if (offerToken.isNullOrBlank()) {
                _billingState.update { it.copy(statusMessage = BillingStatusMessage.PRODUCTS_UNAVAILABLE) }
                return
            }
            productDetailsParamsBuilder.setOfferToken(offerToken)
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParamsBuilder.build()))
            .build()

        _billingState.update {
            it.copy(
                isLaunchingPurchase = true,
                statusMessage = BillingStatusMessage.NONE
            )
        }

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            val mappedStatus = mapErrorCodeToStatus(result.responseCode)
            _billingState.update {
                it.copy(
                    isLaunchingPurchase = false,
                    statusMessage = mappedStatus,
                    lastBillingResponseCode = result.responseCode
                )
            }
            if (result.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
                scope.launch { refreshEntitlementsInternal(isUserRestore = false) }
            }
        }
    }

    fun clearStatusMessage() {
        _billingState.update { it.copy(statusMessage = BillingStatusMessage.NONE) }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
        _billingState.update {
            it.copy(
                isLaunchingPurchase = false,
                lastBillingResponseCode = billingResult.responseCode
            )
        }

        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    scope.launch {
                        processPurchasesAndReconcile(purchases, notifyPurchaseSuccess = true)
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _billingState.update { it.copy(statusMessage = BillingStatusMessage.PURCHASE_CANCELLED) }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _billingState.update { it.copy(statusMessage = BillingStatusMessage.ITEM_ALREADY_OWNED) }
                scope.launch { refreshEntitlementsInternal(isUserRestore = false) }
            }
            else -> {
                _billingState.update {
                    it.copy(statusMessage = mapErrorCodeToStatus(billingResult.responseCode))
                }
            }
        }
    }

    private suspend fun queryAllProductsInternal() {
        _billingState.update { it.copy(isLoadingProducts = true) }

        val subsProducts = queryProductsByType(
            productIds = MonetizationConfig.ALL_SUBSCRIPTION_IDS,
            productType = BillingClient.ProductType.SUBS
        )
        val inAppProducts = queryProductsByType(
            productIds = MonetizationConfig.ALL_INAPP_IDS,
            productType = BillingClient.ProductType.INAPP
        )

        val monthly = subsProducts
            .firstOrNull { it.productId == MonetizationConfig.PRODUCT_ID_MONTHLY_SUB }
            ?.toSubscriptionUiModel(BillingPlanType.MONTHLY_SUBSCRIPTION)

        val yearly = subsProducts
            .firstOrNull { it.productId == MonetizationConfig.PRODUCT_ID_YEARLY_SUB }
            ?.toSubscriptionUiModel(BillingPlanType.YEARLY_SUBSCRIPTION)

        val lifetime = inAppProducts
            .firstOrNull { it.productId == MonetizationConfig.PRODUCT_ID_LIFETIME }
            ?.toLifetimeUiModel()

        _billingState.update {
            it.copy(
                isLoadingProducts = false,
                monthlyProduct = monthly,
                yearlyProduct = yearly,
                lifetimeProduct = lifetime
            )
        }
    }

    private suspend fun queryProductsByType(
        productIds: List<String>,
        productType: String
    ): List<ProductDetails> {
        if (productIds.isEmpty() || !billingClient.isReady) return emptyList()
        val products = productIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(productType)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        val result = withContext(Dispatchers.IO) {
            billingClient.queryProductDetails(params)
        }
        return if (result.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            result.productDetailsList.orEmpty()
        } else {
            Log.w(TAG, "Product query ($productType) failed: ${result.billingResult.responseCode}")
            emptyList()
        }
    }

    private suspend fun refreshEntitlementsInternal(isUserRestore: Boolean) {
        if (!billingClient.isReady) {
            entitlementManager.handleBillingUnavailable()
            if (isUserRestore) {
                _billingState.update {
                    it.copy(
                        isRestoring = false,
                        statusMessage = BillingStatusMessage.BILLING_UNAVAILABLE
                    )
                }
            }
            return
        }

        val subsResult = withContext(Dispatchers.IO) {
            billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder()
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build()
            )
        }
        val inAppResult = withContext(Dispatchers.IO) {
            billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder()
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            )
        }

        val subsOk = subsResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK
        val inAppOk = inAppResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK

        if (!subsOk || !inAppOk) {
            entitlementManager.handleBillingUnavailable()
            if (isUserRestore) {
                _billingState.update {
                    it.copy(
                        isRestoring = false,
                        statusMessage = BillingStatusMessage.BILLING_UNAVAILABLE
                    )
                }
            }
            return
        }

        val combinedPurchases = subsResult.purchasesList + inAppResult.purchasesList
        processPurchasesAndReconcile(
            purchases = combinedPurchases,
            notifyPurchaseSuccess = false,
            isUserRestore = isUserRestore
        )
    }

    private suspend fun processPurchasesAndReconcile(
        purchases: List<Purchase>,
        notifyPurchaseSuccess: Boolean,
        isUserRestore: Boolean = false
    ) {
        val verifiedRecords = mutableListOf<VerifiedPurchaseRecord>()
        var hasPending = false
        var hasVerifiedActive = false

        for (purchase in purchases) {
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PENDING -> {
                    hasPending = true
                    purchase.products.forEach { productId ->
                        verifiedRecords.add(
                            VerifiedPurchaseRecord(
                                productId = productId,
                                isPurchased = false,
                                isPending = true,
                                isAcknowledged = purchase.isAcknowledged,
                                isAutoRenewing = purchase.isAutoRenewing,
                                purchaseTokenHash = OnDevicePlayBillingVerifier.hashToken(purchase.purchaseToken)
                            )
                        )
                    }
                }
                Purchase.PurchaseState.PURCHASED -> {
                    val isVerified = verificationBridge.verifyPurchase(purchase)
                    if (!isVerified) continue

                    val acknowledged = if (purchase.isAcknowledged) {
                        true
                    } else {
                        acknowledgePurchaseInternal(purchase)
                    }

                    if (acknowledged) {
                        hasVerifiedActive = true
                        val tokenHash = OnDevicePlayBillingVerifier.hashToken(purchase.purchaseToken)
                        purchase.products.forEach { productId ->
                            verifiedRecords.add(
                                VerifiedPurchaseRecord(
                                    productId = productId,
                                    isPurchased = true,
                                    isPending = false,
                                    isAcknowledged = true,
                                    isAutoRenewing = purchase.isAutoRenewing,
                                    purchaseTokenHash = tokenHash
                                )
                            )
                        }
                    }
                }
                else -> Unit
            }
        }

        // Reconcile against live Google Play purchase list (revokes expired/cancelled/refunded)
        entitlementManager.applyLivePlayPurchases(verifiedRecords)

        val message = when {
            isUserRestore && hasVerifiedActive -> BillingStatusMessage.RESTORE_SUCCESS
            isUserRestore && hasPending -> BillingStatusMessage.PURCHASE_PENDING
            isUserRestore -> BillingStatusMessage.RESTORE_NONE_FOUND
            notifyPurchaseSuccess && hasVerifiedActive -> BillingStatusMessage.PURCHASE_SUCCESS
            notifyPurchaseSuccess && hasPending -> BillingStatusMessage.PURCHASE_PENDING
            else -> _billingState.value.statusMessage
        }

        _billingState.update {
            it.copy(
                isRestoring = false,
                statusMessage = message
            )
        }
    }

    private suspend fun acknowledgePurchaseInternal(purchase: Purchase): Boolean {
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        val result = withContext(Dispatchers.IO) {
            billingClient.acknowledgePurchase(params)
        }
        val ok = result.responseCode == BillingClient.BillingResponseCode.OK
        if (!ok) {
            Log.w(TAG, "Acknowledge failed: ${result.responseCode} ${result.debugMessage}")
        }
        return ok
    }

    private fun ProductDetails.toSubscriptionUiModel(planType: BillingPlanType): StoreProductUiModel? {
        val offer = subscriptionOfferDetails?.firstOrNull() ?: return null
        val recurringPhase = offer.pricingPhases.pricingPhaseList.lastOrNull() ?: return null
        return StoreProductUiModel(
            productId = productId,
            planType = planType,
            formattedPrice = recurringPhase.formattedPrice,
            billingPeriodIso = recurringPhase.billingPeriod,
            isRecurring = true,
            offerToken = offer.offerToken,
            productDetails = this
        )
    }

    private fun ProductDetails.toLifetimeUiModel(): StoreProductUiModel? {
        val oneTime = oneTimePurchaseOfferDetails ?: return null
        return StoreProductUiModel(
            productId = productId,
            planType = BillingPlanType.LIFETIME_ONE_TIME,
            formattedPrice = oneTime.formattedPrice,
            billingPeriodIso = null,
            isRecurring = false,
            offerToken = null,
            productDetails = this
        )
    }

    private fun mapErrorCodeToStatus(responseCode: Int): BillingStatusMessage {
        return when (responseCode) {
            BillingClient.BillingResponseCode.USER_CANCELED -> BillingStatusMessage.PURCHASE_CANCELLED
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> BillingStatusMessage.ITEM_ALREADY_OWNED
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingClient.BillingResponseCode.SERVICE_DISCONNECTED,
            BillingClient.BillingResponseCode.NETWORK_ERROR -> BillingStatusMessage.BILLING_UNAVAILABLE
            BillingClient.BillingResponseCode.ITEM_UNAVAILABLE -> BillingStatusMessage.PRODUCTS_UNAVAILABLE
            else -> BillingStatusMessage.GENERIC_ERROR
        }
    }

    companion object {
        private const val TAG = "LunivaBillingManager"
        private const val MAX_RECONNECT_ATTEMPTS = 5
    }
}
