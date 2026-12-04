package com.example.billing

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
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
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.SubscriptionTier
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.functions.functions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

private const val BILLING_TAG = "PlayBillingManager"

const val PENDING_UPI_APPROVAL_MESSAGE =
    "Payment pending UPI approval — your plan will unlock automatically once confirmed"

data class PlayVerificationResult(
    val verified: Boolean,
    val active: Boolean,
    val productId: String,
    val tier: String,
    val status: String,
    val expiresAtEpochMs: Long = 0L,
    val message: String = ""
)

/**
 * Abstraction over the `verifyPlaySubscription` HTTPS Callable Firebase Cloud Function
 * so production uses real Firebase Functions while unit tests can verify billing flows deterministically.
 */
fun interface PlaySubscriptionVerifier {
    suspend fun verifyPlaySubscription(
        purchaseToken: String,
        productId: String,
        uid: String
    ): Result<PlayVerificationResult>
}

class FirebasePlaySubscriptionVerifier : PlaySubscriptionVerifier {
    override suspend fun verifyPlaySubscription(
        purchaseToken: String,
        productId: String,
        uid: String
    ): Result<PlayVerificationResult> {
        return try {
            val payload = hashMapOf<String, Any>(
                "purchaseToken" to purchaseToken,
                "productId" to productId,
                "uid" to uid
            )
            val response = Firebase.functions
                .getHttpsCallable("verifyPlaySubscription")
                .call(payload)
                .await()
            val data = response.getData() as? Map<*, *> ?: emptyMap<String, Any>()
            Result.success(
                PlayVerificationResult(
                    verified = data["verified"] == true,
                    active = data["active"] == true,
                    productId = (data["productId"] as? String).orEmpty().ifBlank { productId },
                    tier = (data["tier"] as? String).orEmpty(),
                    status = (data["status"] as? String).orEmpty(),
                    expiresAtEpochMs = (data["expiresAtEpochMs"] as? Number)?.toLong() ?: 0L,
                    message = (data["message"] as? String).orEmpty()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(BILLING_TAG, "verifyPlaySubscription callable failed for $productId: ${e.message}")
            Result.failure(e)
        }
    }
}

sealed interface BillingUiState {
    val tierPriceLabels: Map<SubscriptionTier, String>
        get() = when (this) {
            is ProductsReady -> tierPrices
            is PurchasePendingPayment -> cachedTierPrices
            is PendingBackendVerification -> cachedTierPrices
            is Verified -> cachedTierPrices
            is Error -> cachedTierPrices
            else -> DEFAULT_TIER_PRICES
        }

    val formattedPrice: String
        get() = tierPriceLabels[SubscriptionTier.MAX] ?: SubscriptionTier.MAX.priceDisplay

    val sandboxFormattedPrice: String
        get() = when (this) {
            is ProductsReady -> sandboxPriceLabel
            is PurchasePendingPayment -> cachedSandboxPrice
            is PendingBackendVerification -> cachedSandboxPrice
            is Verified -> cachedSandboxPrice
            is Error -> cachedSandboxPrice
            else -> QuotaAndLoyaltyEngine.SANDBOX_PRICE_DISPLAY
        }

    val hasPendingUpiApproval: Boolean
        get() = this is PurchasePendingPayment

    val hasPendingPurchase: Boolean
        get() = this is PurchasePendingPayment || this is PendingBackendVerification

    val hasPendingSandboxPurchase: Boolean
        get() = this is PendingBackendVerification && productId == QuotaAndLoyaltyEngine.SANDBOX_MONTHLY_PRODUCT_ID

    val isPurchaseInFlight: Boolean
        get() = this is Connecting || this is PendingBackendVerification

    val isPlayConnected: Boolean
        get() = this is ProductsReady || this is Verified || this is PurchasePendingPayment || this is PendingBackendVerification

    val statusMessage: String?
        get() = when (this) {
            is PlayStoreProductPendingSetup -> notice
            is PurchasePendingPayment -> message
            is PendingBackendVerification -> message
            is Verified -> message
            is Error -> message
            else -> null
        }

    data object Idle : BillingUiState
    data object Connecting : BillingUiState
    data class ProductsReady(
        val tierPrices: Map<SubscriptionTier, String>,
        val sandboxPriceLabel: String = QuotaAndLoyaltyEngine.SANDBOX_PRICE_DISPLAY,
        val billingPeriodLabel: String = "1-Month recurring subscription • Cancel anytime"
    ) : BillingUiState

    data class PlayStoreProductPendingSetup(
        val notice: String = "Google Play monthly subscriptions (Basic ₹599/mo, Pro ₹999/mo, Max ₹1,999/mo & separate Sandbox ₹99/mo) require activation in Play Console."
    ) : BillingUiState

    data class PurchasePendingPayment(
        val message: String = PENDING_UPI_APPROVAL_MESSAGE,
        val cachedTierPrices: Map<SubscriptionTier, String> = DEFAULT_TIER_PRICES,
        val cachedSandboxPrice: String = QuotaAndLoyaltyEngine.SANDBOX_PRICE_DISPLAY
    ) : BillingUiState

    data class PendingBackendVerification(
        val productId: String,
        val orderId: String,
        val purchaseToken: String,
        val autoRenewing: Boolean,
        val message: String = "Verifying your Google Play subscription securely...",
        val cachedTierPrices: Map<SubscriptionTier, String> = DEFAULT_TIER_PRICES,
        val cachedSandboxPrice: String = QuotaAndLoyaltyEngine.SANDBOX_PRICE_DISPLAY
    ) : BillingUiState

    data class Verified(
        val productId: String,
        val tierLabel: String,
        val message: String,
        val cachedTierPrices: Map<SubscriptionTier, String> = DEFAULT_TIER_PRICES,
        val cachedSandboxPrice: String = QuotaAndLoyaltyEngine.SANDBOX_PRICE_DISPLAY
    ) : BillingUiState

    data class Error(
        val message: String,
        val cachedTierPrices: Map<SubscriptionTier, String> = DEFAULT_TIER_PRICES,
        val cachedSandboxPrice: String = QuotaAndLoyaltyEngine.SANDBOX_PRICE_DISPLAY
    ) : BillingUiState

    companion object {
        val DEFAULT_TIER_PRICES: Map<SubscriptionTier, String> = mapOf(
            SubscriptionTier.BASIC to SubscriptionTier.BASIC.priceDisplay,
            SubscriptionTier.PRO to SubscriptionTier.PRO.priceDisplay,
            SubscriptionTier.MAX to SubscriptionTier.MAX.priceDisplay
        )
    }
}

/**
 * Production Google Play Billing Library 8.x manager supporting FOUR strictly separate
 * 1-MONTH ONLY subscriptions (`ProductType.SUBS`):
 *
 * Premium Plans:
 * 1. `famegram_basic_monthly` — ₹599 / month
 * 2. `famegram_pro_monthly`   — ₹999 / month
 * 3. `famegram_max_monthly`   — ₹1,999 / month
 *
 * Strictly Separate Sandbox Membership (accessed ONLY via Settings -> Sandbox):
 * 4. `famegram_sandbox_monthly` — ₹99 / month
 *
 * Production hardening guarantees:
 * - Enables pending purchases for one-time products & prepaid plans (Indian UPI AutoPay / mandates).
 * - Handles `PurchaseState.PENDING` cleanly with clear UPI approval messaging (never an error).
 * - Verifies every `PurchaseState.PURCHASED` token via the `verifyPlaySubscription` HTTPS Callable
 *   Cloud Function, then calls `acknowledgePurchase` once verified to prevent 3-minute auto-refunds.
 * - Queries active subscriptions on startup and inside `onResume()` to catch delayed UPI approvals
 *   and renewals automatically.
 * - Zero-trust: NEVER grants entitlements locally; Firestore `users/{uid}` snapshot listener unlocks
 *   Basic/Pro/Max/Sandbox immediately once updated by the backend Admin SDK.
 */
class PlayBillingManager(
    context: Context,
    private val currentUidProvider: () -> String = { Firebase.auth.currentUser?.uid.orEmpty() },
    private val verifier: PlaySubscriptionVerifier = FirebasePlaySubscriptionVerifier(),
    private val onTierSubscriptionTokenReadyForServerVerification: (
        tier: SubscriptionTier,
        orderId: String,
        purchaseToken: String,
        autoRenewing: Boolean
    ) -> Unit = { _, _, _, _ -> },
    private val onSandboxMonthlyTokenReadyForServerVerification: (
        orderId: String,
        purchaseToken: String,
        autoRenewing: Boolean
    ) -> Unit = { _, _, _ -> },
    private val onSubscriptionVerified: (productId: String, tierLabel: String) -> Unit = { _, _ -> }
) : PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow<BillingUiState>(BillingUiState.Idle)
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private val cachedProducts = ConcurrentHashMap<String, ProductDetails>()
    private val cachedOfferTokens = ConcurrentHashMap<String, String>()
    private val inFlightTokenVerifications = ConcurrentHashMap.newKeySet<String>()
    private val verifiedAndAcknowledgedTokens = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var latestTierPrices: Map<SubscriptionTier, String> = BillingUiState.DEFAULT_TIER_PRICES

    @Volatile
    private var latestSandboxPrice: String = QuotaAndLoyaltyEngine.SANDBOX_PRICE_DISPLAY

    private val allSubscriptionIds = listOf(
        QuotaAndLoyaltyEngine.BASIC_MONTHLY_PRODUCT_ID,
        QuotaAndLoyaltyEngine.PRO_MONTHLY_PRODUCT_ID,
        QuotaAndLoyaltyEngine.MAX_MONTHLY_PRODUCT_ID,
        QuotaAndLoyaltyEngine.SANDBOX_MONTHLY_PRODUCT_ID
    )

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun connectAndLoadSubscription() {
        if (billingClient.isReady) {
            queryAllMonthlySubscriptions()
            queryActiveSubscriptions(silent = true)
            return
        }
        startConnectionInternal(retryCount = 0)
    }

    /**
     * Must be called from Activity/Lifecycle `ON_RESUME` to catch delayed Indian UPI mandate
     * approvals, external Play Store renewals, and pending-to-purchased transitions.
     */
    fun refreshOnResume() {
        if (billingClient.isReady) {
            if (cachedProducts.isEmpty()) {
                queryAllMonthlySubscriptions()
            }
            queryActiveSubscriptions(silent = true)
        } else {
            startConnectionInternal(retryCount = 0)
        }
    }

    private fun startConnectionInternal(
        retryCount: Int,
        onConnectedCallback: (() -> Unit)? = null
    ) {
        if (_state.value is BillingUiState.Idle) {
            _state.value = BillingUiState.Connecting
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryAllMonthlySubscriptions()
                    queryActiveSubscriptions(silent = true)
                    onConnectedCallback?.invoke()
                } else {
                    Log.w(BILLING_TAG, "Billing setup unavailable: ${result.responseCode} ${result.debugMessage}")
                    _state.value = BillingUiState.PlayStoreProductPendingSetup(
                        notice = "Google Play Billing is unavailable on this build (${result.debugMessage.ifBlank { "code ${result.responseCode}" }})."
                    )
                }
            }

            override fun onBillingServiceDisconnected() {
                Log.w(BILLING_TAG, "Billing service disconnected (attempt=${retryCount + 1})")
                if (retryCount < 2) {
                    mainHandler.postDelayed(
                        {
                            if (!billingClient.isReady) {
                                startConnectionInternal(retryCount = retryCount + 1)
                            }
                        },
                        1_500L * (retryCount + 1)
                    )
                } else {
                    _state.value = BillingUiState.PlayStoreProductPendingSetup(
                        notice = "Google Play Billing service disconnected. Tap Restore Purchases to reconnect."
                    )
                }
            }
        })
    }

    private fun queryAllMonthlySubscriptions() {
        val productList = allSubscriptionIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            val productDetailsList = queryProductDetailsResult.productDetailsList
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && productDetailsList.isNotEmpty()) {
                val tierPrices = BillingUiState.DEFAULT_TIER_PRICES.toMutableMap()
                var sandboxLabel = QuotaAndLoyaltyEngine.SANDBOX_PRICE_DISPLAY

                productDetailsList.forEach { product ->
                    val offer = selectPrimaryMonthlyOffer(product)
                    if (offer != null) {
                        cachedProducts[product.productId] = product
                        cachedOfferTokens[product.productId] = offer.offerToken
                        val recurringPhase = offer.pricingPhases.pricingPhaseList.lastOrNull()
                            ?: offer.pricingPhases.pricingPhaseList.firstOrNull()
                        val formatted = recurringPhase?.formattedPrice
                        if (!formatted.isNullOrBlank()) {
                            val monthlyStr = formatMonthlyPriceLabel(formatted)
                            if (product.productId == QuotaAndLoyaltyEngine.SANDBOX_MONTHLY_PRODUCT_ID) {
                                sandboxLabel = monthlyStr
                            } else {
                                SubscriptionTier.fromProductId(product.productId)?.let { tier ->
                                    tierPrices[tier] = monthlyStr
                                }
                            }
                        }
                    }
                }
                latestTierPrices = tierPrices.toMap()
                latestSandboxPrice = sandboxLabel
                if (_state.value !is BillingUiState.PurchasePendingPayment &&
                    _state.value !is BillingUiState.PendingBackendVerification
                ) {
                    _state.value = BillingUiState.ProductsReady(
                        tierPrices = latestTierPrices,
                        sandboxPriceLabel = latestSandboxPrice
                    )
                }
            } else {
                _state.value = BillingUiState.PlayStoreProductPendingSetup(
                    notice = "Google Play monthly subscriptions require activation in Play Console (${billingResult.debugMessage.ifBlank { "products pending setup" }})."
                )
            }
        }
    }

    private fun selectPrimaryMonthlyOffer(product: ProductDetails): ProductDetails.SubscriptionOfferDetails? {
        val offers = product.subscriptionOfferDetails.orEmpty()
        if (offers.isEmpty()) return null
        // Prefer standard recurring base plan offer (no intro-only restriction) when available
        return offers.firstOrNull { it.offerId.isNullOrBlank() } ?: offers.first()
    }

    fun launchTierMonthlySubscription(activity: Activity, tier: SubscriptionTier) {
        if (tier == SubscriptionTier.FREE || tier.productId.isBlank()) return
        launchMonthlySubProduct(
            activity = activity,
            productId = tier.productId,
            label = "FameGram ${tier.displayName} (${latestTierPrices[tier] ?: tier.priceDisplay})"
        )
    }

    fun launchSandboxMonthlySubscription(activity: Activity) {
        launchMonthlySubProduct(
            activity = activity,
            productId = QuotaAndLoyaltyEngine.SANDBOX_MONTHLY_PRODUCT_ID,
            label = "FameGram Sandbox ($latestSandboxPrice)"
        )
    }

    private fun launchMonthlySubProduct(activity: Activity, productId: String, label: String) {
        if (!billingClient.isReady) {
            startConnectionInternal(retryCount = 0)
            _state.value = BillingUiState.PlayStoreProductPendingSetup(
                notice = "Reconnecting to Google Play Billing for $label. Tap again in a moment."
            )
            return
        }
        val details = cachedProducts[productId]
        val offerToken = cachedOfferTokens[productId]
        if (details == null || offerToken.isNullOrBlank()) {
            queryAllMonthlySubscriptions()
            _state.value = BillingUiState.PlayStoreProductPendingSetup(
                notice = "Google Play checkout for $label requires an active Play Console subscription '$productId'."
            )
            return
        }
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(offerToken)
            .build()
        val flowBuilder = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))

        val uid = currentUidProvider().trim()
        if (uid.isNotEmpty()) {
            flowBuilder.setObfuscatedAccountId(uid.take(64))
        }

        val result = billingClient.launchBillingFlow(activity, flowBuilder.build())
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.value = BillingUiState.Error(
                message = "Could not open Google Play checkout: ${result.debugMessage.ifBlank { "code ${result.responseCode}" }}",
                cachedTierPrices = latestTierPrices,
                cachedSandboxPrice = latestSandboxPrice
            )
        }
    }

    fun restoreSubscriptions(silent: Boolean = false) {
        queryActiveSubscriptions(silent = silent)
    }

    fun queryActiveSubscriptions(silent: Boolean = true) {
        if (!billingClient.isReady) {
            if (!silent) {
                startConnectionInternal(retryCount = 0) {
                    queryActiveSubscriptions(silent = false)
                }
            }
            return
        }
        val subParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(subParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val matching = purchases.filter { p -> p.products.any { it in allSubscriptionIds } }
                if (matching.isNotEmpty()) {
                    matching.forEach { handlePurchase(it, forceReverify = !silent) }
                } else if (!silent) {
                    _state.value = BillingUiState.Error(
                        message = "No active FameGram monthly subscriptions were found on this Google Play account.",
                        cachedTierPrices = latestTierPrices,
                        cachedSandboxPrice = latestSandboxPrice
                    )
                } else if (_state.value is BillingUiState.PurchasePendingPayment) {
                    // Pending UPI mandate may have been cancelled externally; return cleanly to ProductsReady
                    _state.value = BillingUiState.ProductsReady(
                        tierPrices = latestTierPrices,
                        sandboxPriceLabel = latestSandboxPrice
                    )
                }
            } else if (!silent) {
                _state.value = BillingUiState.Error(
                    message = "Unable to query Google Play purchases right now (${result.debugMessage.ifBlank { "code ${result.responseCode}" }}).",
                    cachedTierPrices = latestTierPrices,
                    cachedSandboxPrice = latestSandboxPrice
                )
            }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase ->
                    if (purchase.products.any { it in allSubscriptionIds }) {
                        handlePurchase(purchase, forceReverify = true)
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.value = BillingUiState.ProductsReady(
                    tierPrices = latestTierPrices,
                    sandboxPriceLabel = latestSandboxPrice
                )
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryActiveSubscriptions(silent = false)
            }
            else -> {
                _state.value = BillingUiState.Error(
                    message = "Payment could not be completed (${billingResult.debugMessage.ifBlank { "code ${billingResult.responseCode}" }}).",
                    cachedTierPrices = latestTierPrices,
                    cachedSandboxPrice = latestSandboxPrice
                )
            }
        }
    }

    private fun handlePurchase(purchase: Purchase, forceReverify: Boolean) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PENDING -> {
                _state.value = BillingUiState.PurchasePendingPayment(
                    message = PENDING_UPI_APPROVAL_MESSAGE,
                    cachedTierPrices = latestTierPrices,
                    cachedSandboxPrice = latestSandboxPrice
                )
            }
            Purchase.PurchaseState.PURCHASED -> {
                val orderId = purchase.orderId.orEmpty()
                val token = purchase.purchaseToken
                val autoRenewing = purchase.isAutoRenewing
                val matchingProducts = purchase.products.filter { it in allSubscriptionIds }
                if (matchingProducts.isEmpty() || token.isBlank()) return

                // Skip redundant silent re-verification if already verified & acknowledged this session
                if (!forceReverify && purchase.isAcknowledged && token in verifiedAndAcknowledgedTokens) {
                    return
                }
                if (!inFlightTokenVerifications.add(token)) {
                    return
                }

                val primaryProductId = matchingProducts.first()
                val matchedSandbox = QuotaAndLoyaltyEngine.SANDBOX_MONTHLY_PRODUCT_ID in matchingProducts
                val matchedTier = matchingProducts.firstNotNullOfOrNull { SubscriptionTier.fromProductId(it) }

                _state.value = BillingUiState.PendingBackendVerification(
                    productId = primaryProductId,
                    orderId = orderId,
                    purchaseToken = token,
                    autoRenewing = autoRenewing,
                    message = if (matchedSandbox) {
                        "Verifying your Sandbox monthly subscription with Google Play..."
                    } else {
                        "Verifying your FameGram ${matchedTier?.displayName ?: "Premium"} subscription with Google Play..."
                    },
                    cachedTierPrices = latestTierPrices,
                    cachedSandboxPrice = latestSandboxPrice
                )

                // Record pending token metadata in Firestore (never grants entitlements client-side)
                if (matchedSandbox) {
                    onSandboxMonthlyTokenReadyForServerVerification(orderId, token, autoRenewing)
                }
                if (matchedTier != null) {
                    onTierSubscriptionTokenReadyForServerVerification(matchedTier, orderId, token, autoRenewing)
                }

                verifyAndAcknowledgePurchase(
                    purchase = purchase,
                    productIds = matchingProducts
                )
            }
            else -> {
                _state.value = BillingUiState.Error(
                    message = "Purchase state unspecified. Tap Restore Purchases to refresh.",
                    cachedTierPrices = latestTierPrices,
                    cachedSandboxPrice = latestSandboxPrice
                )
            }
        }
    }

    private fun verifyAndAcknowledgePurchase(
        purchase: Purchase,
        productIds: List<String>
    ) {
        val token = purchase.purchaseToken
        val uid = currentUidProvider().trim()
        if (uid.isEmpty()) {
            inFlightTokenVerifications.remove(token)
            _state.value = BillingUiState.Error(
                message = "Please sign in to verify and activate your subscription.",
                cachedTierPrices = latestTierPrices,
                cachedSandboxPrice = latestSandboxPrice
            )
            return
        }

        scope.launch {
            try {
                var verifiedActiveAny = false
                var lastVerifiedProductId = productIds.first()
                var lastTierLabel = ""
                var lastErrorMsg: String? = null

                for (productId in productIds) {
                    val result = verifier.verifyPlaySubscription(
                        purchaseToken = token,
                        productId = productId,
                        uid = uid
                    )
                    result.onSuccess { res ->
                        if (res.verified && res.active) {
                            verifiedActiveAny = true
                            lastVerifiedProductId = res.productId
                            lastTierLabel = res.tier.ifBlank {
                                SubscriptionTier.fromProductId(productId)?.displayName ?: "Sandbox"
                            }
                        } else if (res.verified && !res.active) {
                            lastErrorMsg = res.message.ifBlank {
                                "This Google Play subscription is no longer active (${res.status.ifBlank { "EXPIRED" }})."
                            }
                        }
                    }.onFailure { err ->
                        lastErrorMsg = err.message
                    }
                }

                if (verifiedActiveAny) {
                    acknowledgeIfNeeded(purchase) { ackOk ->
                        if (ackOk) {
                            verifiedAndAcknowledgedTokens.add(token)
                        }
                        _state.value = BillingUiState.Verified(
                            productId = lastVerifiedProductId,
                            tierLabel = lastTierLabel,
                            message = "FameGram $lastTierLabel verified and active!",
                            cachedTierPrices = latestTierPrices,
                            cachedSandboxPrice = latestSandboxPrice
                        )
                        onSubscriptionVerified(lastVerifiedProductId, lastTierLabel)
                    }
                } else {
                    _state.value = BillingUiState.PendingBackendVerification(
                        productId = productIds.first(),
                        orderId = purchase.orderId.orEmpty(),
                        purchaseToken = token,
                        autoRenewing = purchase.isAutoRenewing,
                        message = lastErrorMsg?.takeIf { it.isNotBlank() }
                            ?: "Purchase received by Google Play. Server verification will retry automatically or tap Restore Purchases.",
                        cachedTierPrices = latestTierPrices,
                        cachedSandboxPrice = latestSandboxPrice
                    )
                }
            } finally {
                inFlightTokenVerifications.remove(token)
            }
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase, onDone: (Boolean) -> Unit) {
        if (purchase.isAcknowledged) {
            onDone(true)
            return
        }
        if (!billingClient.isReady) {
            Log.w(BILLING_TAG, "BillingClient not ready to acknowledge purchase; server-side acknowledge remains active.")
            onDone(false)
            return
        }
        val ackParams = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(ackParams) { ackResult ->
            val ok = ackResult.responseCode == BillingClient.BillingResponseCode.OK
            if (!ok) {
                Log.w(BILLING_TAG, "acknowledgePurchase returned code=${ackResult.responseCode} ${ackResult.debugMessage}")
            }
            onDone(ok)
        }
    }

    fun release() {
        scope.cancel()
        mainHandler.removeCallbacksAndMessages(null)
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }

    companion object {
        fun formatMonthlyPriceLabel(formattedPrice: String): String {
            val clean = formattedPrice.trim()
            if (clean.isEmpty()) return ""
            return if (clean.contains("/")) clean else "$clean / month"
        }
    }
}
