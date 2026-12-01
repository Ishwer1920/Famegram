package com.example.billing

import android.app.Activity
import android.content.Context
import android.util.Log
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val BILLING_TAG = "PlayBillingManager"

sealed interface BillingUiState {
    val tierPriceLabels: Map<SubscriptionTier, String>
        get() = when (this) {
            is ProductsReady -> tierPrices
            else -> mapOf(
                SubscriptionTier.BASIC to SubscriptionTier.BASIC.priceDisplay,
                SubscriptionTier.PRO to SubscriptionTier.PRO.priceDisplay,
                SubscriptionTier.MAX to SubscriptionTier.MAX.priceDisplay
            )
        }

    val formattedPrice: String
        get() = tierPriceLabels[SubscriptionTier.MAX] ?: SubscriptionTier.MAX.priceDisplay

    val sandboxFormattedPrice: String
        get() = when (this) {
            is ProductsReady -> sandboxPriceLabel
            else -> QuotaAndLoyaltyEngine.SANDBOX_PRICE_DISPLAY
        }

    val hasPendingPurchase: Boolean
        get() = this is PurchasePendingPayment || this is PendingBackendVerification

    val hasPendingSandboxPurchase: Boolean
        get() = this is PendingBackendVerification && productId == QuotaAndLoyaltyEngine.SANDBOX_MONTHLY_PRODUCT_ID

    val isPurchaseInFlight: Boolean
        get() = this is Connecting

    val statusMessage: String?
        get() = when (this) {
            is PlayStoreProductPendingSetup -> notice
            is PurchasePendingPayment -> message
            is PendingBackendVerification -> message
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
        val message: String = "Your Google Play payment is pending confirmation. Entitlement activates automatically once verified."
    ) : BillingUiState
    data class PendingBackendVerification(
        val productId: String,
        val orderId: String,
        val purchaseToken: String,
        val autoRenewing: Boolean,
        val message: String = "Purchase received by Google Play. Waiting for trusted server-side verification."
    ) : BillingUiState
    data class Error(val message: String) : BillingUiState
}

/**
 * Production Google Play Billing Library manager supporting FOUR strictly separate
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
 * Zero-trust security model:
 * - Never activates entitlements locally from a client callback.
 * - Submits purchase tokens for trusted server-side Google Play Developer API verification.
 */
class PlayBillingManager(
    context: Context,
    private val onTierSubscriptionTokenReadyForServerVerification: (
        tier: SubscriptionTier,
        orderId: String,
        purchaseToken: String,
        autoRenewing: Boolean
    ) -> Unit,
    private val onSandboxMonthlyTokenReadyForServerVerification: (
        orderId: String,
        purchaseToken: String,
        autoRenewing: Boolean
    ) -> Unit = { _, _, _ -> }
) : PurchasesUpdatedListener {

    private val _state = MutableStateFlow<BillingUiState>(BillingUiState.Idle)
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private val cachedProducts = mutableMapOf<String, ProductDetails>()
    private val cachedOfferTokens = mutableMapOf<String, String>()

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
        .build()

    fun connectAndLoadSubscription() {
        if (billingClient.isReady) {
            queryAllMonthlySubscriptions()
            return
        }
        startConnectionInternal(retryCount = 0)
    }

    private fun startConnectionInternal(
        retryCount: Int,
        onConnectedCallback: (() -> Unit)? = null
    ) {
        _state.value = BillingUiState.Connecting
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryAllMonthlySubscriptions()
                    restoreSubscriptions(silent = true)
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
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(
                        {
                            if (!billingClient.isReady) {
                                startConnectionInternal(retryCount = retryCount + 1)
                            }
                        },
                        1_500L * (retryCount + 1)
                    )
                } else {
                    _state.value = BillingUiState.PlayStoreProductPendingSetup(
                        notice = "Google Play Billing service disconnected. Tap Restore or retry to reconnect."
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
                val tierPrices = mutableMapOf(
                    SubscriptionTier.BASIC to SubscriptionTier.BASIC.priceDisplay,
                    SubscriptionTier.PRO to SubscriptionTier.PRO.priceDisplay,
                    SubscriptionTier.MAX to SubscriptionTier.MAX.priceDisplay
                )
                var sandboxLabel = QuotaAndLoyaltyEngine.SANDBOX_PRICE_DISPLAY

                productDetailsList.forEach { product ->
                    val offer = product.subscriptionOfferDetails?.firstOrNull()
                    if (offer != null) {
                        cachedProducts[product.productId] = product
                        cachedOfferTokens[product.productId] = offer.offerToken
                        val formatted = offer.pricingPhases.pricingPhaseList.firstOrNull()?.formattedPrice
                        if (!formatted.isNullOrBlank()) {
                            val monthlyStr = "$formatted / month"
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
                _state.value = BillingUiState.ProductsReady(
                    tierPrices = tierPrices,
                    sandboxPriceLabel = sandboxLabel
                )
            } else {
                _state.value = BillingUiState.PlayStoreProductPendingSetup(
                    notice = "Google Play monthly subscriptions require activation in Play Console (${billingResult.debugMessage.ifBlank { "products pending setup" }})."
                )
            }
        }
    }

    fun launchTierMonthlySubscription(activity: Activity, tier: SubscriptionTier) {
        if (tier == SubscriptionTier.FREE || tier.productId.isBlank()) return
        launchMonthlySubProduct(
            activity = activity,
            productId = tier.productId,
            label = "FameGram ${tier.displayName} (${tier.priceDisplay})"
        )
    }

    fun launchSandboxMonthlySubscription(activity: Activity) {
        launchMonthlySubProduct(
            activity = activity,
            productId = QuotaAndLoyaltyEngine.SANDBOX_MONTHLY_PRODUCT_ID,
            label = "FameGram Sandbox (${QuotaAndLoyaltyEngine.SANDBOX_PRICE_DISPLAY})"
        )
    }

    private fun launchMonthlySubProduct(activity: Activity, productId: String, label: String) {
        if (!billingClient.isReady) {
            startConnectionInternal(retryCount = 0)
            _state.value = BillingUiState.PlayStoreProductPendingSetup(
                notice = "Reconnecting to Google Play Billing for $label. If products are configured in Play Console, tap again in a moment."
            )
            return
        }
        val details = cachedProducts[productId]
        val offerToken = cachedOfferTokens[productId]
        if (details == null || offerToken.isNullOrBlank()) {
            queryAllMonthlySubscriptions()
            _state.value = BillingUiState.PlayStoreProductPendingSetup(
                notice = "Google Play checkout for $label requires uploading a signed AAB to Play Console and activating monthly subscription '$productId'."
            )
            return
        }
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(offerToken)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.value = BillingUiState.Error(
                "Could not open Google Play checkout: ${result.debugMessage.ifBlank { "code ${result.responseCode}" }}"
            )
        }
    }

    fun restoreSubscriptions(silent: Boolean = false) {
        if (!billingClient.isReady) {
            if (!silent) {
                startConnectionInternal(retryCount = 0) {
                    restoreSubscriptions(silent = false)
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
                    matching.forEach { handlePurchase(it) }
                } else if (!silent) {
                    _state.value = BillingUiState.Error("No active FameGram monthly subscriptions were found on this Google Play account.")
                }
            }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase ->
                    if (purchase.products.any { it in allSubscriptionIds }) {
                        handlePurchase(purchase)
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.value = BillingUiState.Error("Checkout was cancelled before completion.")
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                restoreSubscriptions(silent = false)
            }
            else -> {
                _state.value = BillingUiState.Error(
                    "Payment failed (${billingResult.debugMessage.ifBlank { "code ${billingResult.responseCode}" }})."
                )
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PENDING -> {
                _state.value = BillingUiState.PurchasePendingPayment()
            }
            Purchase.PurchaseState.PURCHASED -> {
                val orderId = purchase.orderId.orEmpty()
                val token = purchase.purchaseToken
                val autoRenewing = purchase.isAutoRenewing

                val matchedSandbox = QuotaAndLoyaltyEngine.SANDBOX_MONTHLY_PRODUCT_ID in purchase.products
                if (matchedSandbox) {
                    _state.value = BillingUiState.PendingBackendVerification(
                        productId = QuotaAndLoyaltyEngine.SANDBOX_MONTHLY_PRODUCT_ID,
                        orderId = orderId,
                        purchaseToken = token,
                        autoRenewing = autoRenewing,
                        message = "Sandbox monthly subscription received by Google Play. Waiting for server-side verification."
                    )
                    onSandboxMonthlyTokenReadyForServerVerification(orderId, token, autoRenewing)
                }

                val matchedTierProduct = purchase.products.firstOrNull { SubscriptionTier.fromProductId(it) != null }
                val matchedTier = matchedTierProduct?.let { SubscriptionTier.fromProductId(it) }
                if (matchedTier != null) {
                    _state.value = BillingUiState.PendingBackendVerification(
                        productId = matchedTier.productId,
                        orderId = orderId,
                        purchaseToken = token,
                        autoRenewing = autoRenewing,
                        message = "FameGram ${matchedTier.displayName} monthly subscription received. Waiting for server-side verification."
                    )
                    onTierSubscriptionTokenReadyForServerVerification(matchedTier, orderId, token, autoRenewing)
                }
            }
            else -> {
                _state.value = BillingUiState.Error("Purchase state unspecified. Please try Restore Purchases.")
            }
        }
    }

    fun release() {
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }
}
