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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val BILLING_TAG = "PlayBillingManager"

sealed interface BillingUiState {
    val formattedPrice: String
        get() = when (this) {
            is ProductReady -> priceLabel
            is PlayStoreProductPendingSetup -> fallbackPriceLabel
            else -> "₹1,999/month"
        }

    val sandboxFormattedPrice: String
        get() = when (this) {
            is ProductReady -> sandboxPriceLabel
            else -> "₹99 lifetime"
        }

    val hasPendingPurchase: Boolean
        get() = this is PurchasePendingPayment || this is PendingBackendVerification

    val hasPendingSandboxPurchase: Boolean
        get() = this is PendingBackendVerification && productId == QuotaAndLoyaltyEngine.SANDBOX_PRODUCT_ID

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
    data class ProductReady(
        val priceLabel: String,
        val billingPeriodLabel: String,
        val title: String,
        val description: String,
        val sandboxPriceLabel: String = "₹99 lifetime"
    ) : BillingUiState
    data class PlayStoreProductPendingSetup(
        val fallbackPriceLabel: String = "₹1,999/month",
        val notice: String = "Google Play products '${QuotaAndLoyaltyEngine.PREMIUM_PRODUCT_ID}' (₹1,999/mo) & '${QuotaAndLoyaltyEngine.SANDBOX_PRODUCT_ID}' (₹99 lifetime) require activation in Play Console."
    ) : BillingUiState
    data class PurchasePendingPayment(
        val message: String = "Your Google Play payment is pending confirmation. Entitlement activates automatically once verified."
    ) : BillingUiState
    data class PendingBackendVerification(
        val productId: String,
        val orderId: String,
        val purchaseToken: String,
        val autoRenewing: Boolean,
        val message: String = "Purchase received by Google Play. Waiting for trusted backend verification via Google Play Developer API."
    ) : BillingUiState
    data class Error(val message: String) : BillingUiState
}

/**
 * Production Google Play Billing Library manager supporting BOTH strictly separate products:
 * 1. FameGram Premium Monthly Subscription (`famegram_premium_monthly` — ₹1,999 INR/month, ProductType.SUBS)
 * 2. FameGram Sandbox Lifetime (`famegram_sandbox_lifetime` — ₹99 INR one-time, ProductType.INAPP)
 *
 * Security model:
 * - Never grants `isPremium = true` or `sandboxUnlimited = true` locally on Play Billing callback.
 * - Submits purchase tokens to Firestore as `PENDING_VERIFICATION` for trusted server-side validation.
 */
class PlayBillingManager(
    context: Context,
    private val onSubscriptionTokenReadyForServerVerification: (
        orderId: String,
        purchaseToken: String,
        autoRenewing: Boolean
    ) -> Unit,
    private val onSandboxTokenReadyForServerVerification: (
        orderId: String,
        purchaseToken: String
    ) -> Unit = { _, _ -> }
) : PurchasesUpdatedListener {

    private val _state = MutableStateFlow<BillingUiState>(BillingUiState.Idle)
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private var cachedPremiumProduct: ProductDetails? = null
    private var cachedPremiumOfferToken: String? = null
    private var cachedSandboxProduct: ProductDetails? = null
    private var cachedSandboxPriceLabel: String = "₹99 lifetime"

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
            queryPremiumSubscription()
            querySandboxInAppProduct()
            return
        }
        _state.value = BillingUiState.Connecting
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryPremiumSubscription()
                    querySandboxInAppProduct()
                    restoreSubscriptions(silent = true)
                } else {
                    Log.w(BILLING_TAG, "Billing setup unavailable: ${result.responseCode} ${result.debugMessage}")
                    _state.value = BillingUiState.PlayStoreProductPendingSetup(
                        notice = "Google Play Billing is unavailable on this build (${result.debugMessage.ifBlank { "code ${result.responseCode}" }})."
                    )
                }
            }

            override fun onBillingServiceDisconnected() {
                Log.w(BILLING_TAG, "Billing service disconnected")
            }
        })
    }

    private fun queryPremiumSubscription() {
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(QuotaAndLoyaltyEngine.PREMIUM_PRODUCT_ID)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsList ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val product = productDetailsList.firstOrNull()
                val offer = product?.subscriptionOfferDetails?.firstOrNull()
                if (product != null && offer != null) {
                    cachedPremiumProduct = product
                    cachedPremiumOfferToken = offer.offerToken
                    val phase = offer.pricingPhases.pricingPhaseList.firstOrNull()
                    val price = phase?.formattedPrice ?: "₹1,999"
                    _state.value = BillingUiState.ProductReady(
                        priceLabel = "$price / month",
                        billingPeriodLabel = "Monthly recurring subscription • Cancel anytime",
                        title = product.name.ifBlank { "FameGram Premium Monthly" },
                        description = product.description.ifBlank { "Unlimited DMs, posts, stories, likes, comments & VIP creator tools" },
                        sandboxPriceLabel = cachedSandboxPriceLabel
                    )
                } else {
                    _state.value = BillingUiState.PlayStoreProductPendingSetup()
                }
            } else {
                _state.value = BillingUiState.PlayStoreProductPendingSetup(
                    notice = "Could not load Play Store subscription (${billingResult.debugMessage.ifBlank { "code ${billingResult.responseCode}" }})."
                )
            }
        }
    }

    private fun querySandboxInAppProduct() {
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(QuotaAndLoyaltyEngine.SANDBOX_PRODUCT_ID)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, list ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val product = list.firstOrNull()
                if (product != null) {
                    cachedSandboxProduct = product
                    val price = product.oneTimePurchaseOfferDetails?.formattedPrice ?: "₹99"
                    cachedSandboxPriceLabel = "$price lifetime"
                    val current = _state.value
                    if (current is BillingUiState.ProductReady) {
                        _state.value = current.copy(sandboxPriceLabel = cachedSandboxPriceLabel)
                    }
                }
            }
        }
    }

    fun launchMonthlySubscription(activity: Activity) {
        val details = cachedPremiumProduct
        val offerToken = cachedPremiumOfferToken
        if (!billingClient.isReady || details == null || offerToken.isNullOrBlank()) {
            _state.value = BillingUiState.PlayStoreProductPendingSetup(
                notice = "Google Play checkout requires uploading a signed AAB to Play Console (Internal Testing) and activating subscription '${QuotaAndLoyaltyEngine.PREMIUM_PRODUCT_ID}' at ₹1,999 INR/month."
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
                "Could not open Google Play subscription checkout: ${result.debugMessage.ifBlank { "code ${result.responseCode}" }}"
            )
        }
    }

    fun launchSandboxLifetimePurchase(activity: Activity) {
        val details = cachedSandboxProduct
        if (!billingClient.isReady || details == null) {
            _state.value = BillingUiState.PlayStoreProductPendingSetup(
                notice = "Google Play checkout requires activating one-time product '${QuotaAndLoyaltyEngine.SANDBOX_PRODUCT_ID}' at ₹99 INR lifetime in Play Console."
            )
            return
        }
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.value = BillingUiState.Error(
                "Could not open Google Play Sandbox checkout: ${result.debugMessage.ifBlank { "code ${result.responseCode}" }}"
            )
        }
    }

    fun restoreSubscriptions(silent: Boolean = false) {
        if (!billingClient.isReady) {
            if (!silent) {
                _state.value = BillingUiState.PlayStoreProductPendingSetup(
                    notice = "Google Play Billing is not connected. Sign in to Play Store on a test track build to restore purchases."
                )
            }
            return
        }
        val subParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(subParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val activeSub = purchases.firstOrNull { QuotaAndLoyaltyEngine.PREMIUM_PRODUCT_ID in it.products }
                if (activeSub != null) {
                    handlePurchase(activeSub)
                } else if (!silent) {
                    _state.value = BillingUiState.Error("No active FameGram Premium subscription was found on this Google Play account.")
                }
            }
        }
        val inAppParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(inAppParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val sandboxPurchase = purchases.firstOrNull { QuotaAndLoyaltyEngine.SANDBOX_PRODUCT_ID in it.products }
                if (sandboxPurchase != null) {
                    handlePurchase(sandboxPurchase)
                }
            }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase ->
                    if (QuotaAndLoyaltyEngine.PREMIUM_PRODUCT_ID in purchase.products ||
                        QuotaAndLoyaltyEngine.SANDBOX_PRODUCT_ID in purchase.products
                    ) {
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
                if (QuotaAndLoyaltyEngine.PREMIUM_PRODUCT_ID in purchase.products) {
                    val autoRenewing = purchase.isAutoRenewing
                    _state.value = BillingUiState.PendingBackendVerification(
                        productId = QuotaAndLoyaltyEngine.PREMIUM_PRODUCT_ID,
                        orderId = orderId,
                        purchaseToken = token,
                        autoRenewing = autoRenewing,
                        message = "Monthly subscription received by Google Play. Waiting for trusted backend verification."
                    )
                    onSubscriptionTokenReadyForServerVerification(orderId, token, autoRenewing)
                } else if (QuotaAndLoyaltyEngine.SANDBOX_PRODUCT_ID in purchase.products) {
                    _state.value = BillingUiState.PendingBackendVerification(
                        productId = QuotaAndLoyaltyEngine.SANDBOX_PRODUCT_ID,
                        orderId = orderId,
                        purchaseToken = token,
                        autoRenewing = false,
                        message = "Sandbox Lifetime purchase received by Google Play. Waiting for trusted backend verification."
                    )
                    onSandboxTokenReadyForServerVerification(orderId, token)
                }
            }
            else -> {
                _state.value = BillingUiState.Error("Purchase state unspecified. Please try restoring purchases.")
            }
        }
    }

    fun release() {
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }
}
