package com.example.billing

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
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
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object SpendlyBillingProducts {
    const val PRO_MONTHLY = "spendly_pro_monthly"
    const val PRO_YEARLY = "spendly_pro_yearly"
    val ALL_SUBSCRIPTION_IDS = listOf(PRO_MONTHLY, PRO_YEARLY)

    fun displayTitleFor(productId: String?): String = when (productId) {
        PRO_YEARLY -> "Spendly Pro Annual"
        PRO_MONTHLY -> "Spendly Pro Monthly"
        else -> "Spendly Pro"
    }

    fun periodLabelFor(productId: String): String = when (productId) {
        PRO_YEARLY -> "per year"
        PRO_MONTHLY -> "per month"
        else -> "recurring"
    }
}

enum class BillingConnectionStatus(val label: String) {
    CONNECTING("Connecting to Google Play"),
    READY("Connected to Google Play"),
    UNAVAILABLE("Google Play Billing unavailable"),
    ERROR("Billing connection error"),
}

@Immutable
data class ProPlanOffer(
    val productId: String,
    val basePlanId: String = "",
    val offerToken: String = "",
    val title: String,
    val subtitle: String,
    val billingPeriodLabel: String,
    val formattedPrice: String? = null,
    val freeTrialLabel: String? = null,
    val isFromPlayStore: Boolean = false,
)

@Immutable
data class ProEntitlementUiState(
    val connectionStatus: BillingConnectionStatus = BillingConnectionStatus.CONNECTING,
    val isProActive: Boolean = false,
    val activeProductId: String? = null,
    val isAutoRenewing: Boolean = false,
    val isPendingPurchase: Boolean = false,
    val isAcknowledged: Boolean = false,
    val purchaseTimeMillis: Long? = null,
    val orderId: String? = null,
    val availablePlans: List<ProPlanOffer> = defaultPlanCatalogPlaceholders(),
    val statusMessage: String? = null,
    val isRefreshing: Boolean = false,
    val lastSyncedMillis: Long? = null,
) {
    val activePlanTitle: String
        get() = SpendlyBillingProducts.displayTitleFor(activeProductId)

    val hasLiveStoreOffers: Boolean
        get() = availablePlans.any { it.isFromPlayStore && it.offerToken.isNotBlank() }
}

fun defaultPlanCatalogPlaceholders(): List<ProPlanOffer> = listOf(
    ProPlanOffer(
        productId = SpendlyBillingProducts.PRO_YEARLY,
        title = "Spendly Pro Annual",
        subtitle = "Auto-renews yearly via Google Play",
        billingPeriodLabel = "per year",
        formattedPrice = null,
        isFromPlayStore = false,
    ),
    ProPlanOffer(
        productId = SpendlyBillingProducts.PRO_MONTHLY,
        title = "Spendly Pro Monthly",
        subtitle = "Auto-renews monthly via Google Play",
        billingPeriodLabel = "per month",
        formattedPrice = null,
        isFromPlayStore = false,
    ),
)

class SpendlyBillingManager(
    context: Context,
    private val obfuscatedUserId: String? = null,
    connectImmediately: Boolean = true,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(ProEntitlementUiState())
    val state: StateFlow<ProEntitlementUiState> = _state.asStateFlow()

    private val liveProductDetails = mutableMapOf<String, ProductDetails>()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        handlePurchaseUpdate(billingResult, purchases.orEmpty())
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    init {
        if (connectImmediately) {
            connectAndSync()
        }
    }

    fun connectAndSync() {
        if (billingClient.isReady) {
            scope.launch { syncStoreAndEntitlements() }
            return
        }
        _state.update {
            it.copy(
                connectionStatus = BillingConnectionStatus.CONNECTING,
                isRefreshing = true,
            )
        }
        runCatching {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _state.update {
                            it.copy(
                                connectionStatus = BillingConnectionStatus.READY,
                                statusMessage = null,
                            )
                        }
                        scope.launch { syncStoreAndEntitlements() }
                    } else {
                        val isUnavailable = billingResult.responseCode ==
                            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE ||
                            billingResult.responseCode == BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE
                        _state.update {
                            it.copy(
                                connectionStatus = if (isUnavailable) {
                                    BillingConnectionStatus.UNAVAILABLE
                                } else {
                                    BillingConnectionStatus.ERROR
                                },
                                isRefreshing = false,
                                statusMessage = formatBillingErrorMessage(billingResult),
                            )
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _state.update {
                        it.copy(
                            connectionStatus = BillingConnectionStatus.CONNECTING,
                            isRefreshing = false,
                        )
                    }
                }
            })
        }.onFailure { err ->
            Log.w(TAG, "Unable to start Play Billing connection", err)
            _state.update {
                it.copy(
                    connectionStatus = BillingConnectionStatus.UNAVAILABLE,
                    isRefreshing = false,
                    statusMessage = "Google Play Store billing service is unavailable on this device.",
                )
            }
        }
    }

    fun refreshNow() {
        connectAndSync()
    }

    private suspend fun syncStoreAndEntitlements() {
        _state.update { it.copy(isRefreshing = true) }
        querySubscriptionCatalog()
        queryActiveSubscriptions()
        _state.update {
            it.copy(
                isRefreshing = false,
                lastSyncedMillis = System.currentTimeMillis(),
            )
        }
    }

    private suspend fun querySubscriptionCatalog() {
        val productList = SpendlyBillingProducts.ALL_SUBSCRIPTION_IDS.map { productId ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        val result = withContext(Dispatchers.IO) {
            runCatching { billingClient.queryProductDetails(params) }.getOrNull()
        } ?: return

        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.update {
                it.copy(
                    statusMessage = formatBillingErrorMessage(result.billingResult),
                )
            }
            return
        }

        val fetchedDetails = result.productDetailsList.orEmpty()
        liveProductDetails.clear()
        val offers = mutableListOf<ProPlanOffer>()

        fetchedDetails.forEach { details ->
            liveProductDetails[details.productId] = details
            val selectedOffer = pickPreferredSubscriptionOffer(details)
            if (selectedOffer != null) {
                val phases = selectedOffer.pricingPhases.pricingPhaseList
                val recurringPhase = phases.lastOrNull()
                val freeTrialPhase = phases.firstOrNull { it.priceAmountMicros == 0L }
                offers += ProPlanOffer(
                    productId = details.productId,
                    basePlanId = selectedOffer.basePlanId,
                    offerToken = selectedOffer.offerToken,
                    title = details.name.ifBlank { SpendlyBillingProducts.displayTitleFor(details.productId) },
                    subtitle = details.description.ifBlank {
                        "Automatic ${SpendlyBillingProducts.periodLabelFor(details.productId)} billing via Google Play"
                    },
                    billingPeriodLabel = SpendlyBillingProducts.periodLabelFor(details.productId),
                    formattedPrice = recurringPhase?.formattedPrice,
                    freeTrialLabel = freeTrialPhase?.let { "Free trial included" },
                    isFromPlayStore = true,
                )
            }
        }

        val sortedOffers = offers.sortedBy { it.productId != SpendlyBillingProducts.PRO_YEARLY }
        _state.update { current ->
            current.copy(
                availablePlans = if (sortedOffers.isNotEmpty()) sortedOffers else defaultPlanCatalogPlaceholders(),
                statusMessage = if (sortedOffers.isEmpty()) {
                    "Play Store connected, but subscription products (${SpendlyBillingProducts.ALL_SUBSCRIPTION_IDS.joinToString(", ")}) are not published in Play Console yet."
                } else {
                    current.statusMessage
                },
            )
        }
    }

    private suspend fun queryActiveSubscriptions() {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        val purchasesResult = withContext(Dispatchers.IO) {
            runCatching { billingClient.queryPurchasesAsync(params) }.getOrNull()
        } ?: return

        if (purchasesResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            applyPurchaseList(purchasesResult.purchasesList)
        }
    }

    private fun handlePurchaseUpdate(
        billingResult: BillingResult,
        purchases: List<Purchase>,
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                scope.launch {
                    applyPurchaseList(purchases)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.update {
                    it.copy(statusMessage = "Purchase canceled. No charge was made.")
                }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _state.update {
                    it.copy(statusMessage = "Subscription already owned on this Google Play account. Syncing entitlement...")
                }
                scope.launch { queryActiveSubscriptions() }
            }
            else -> {
                _state.update {
                    it.copy(statusMessage = formatBillingErrorMessage(billingResult))
                }
            }
        }
    }

    private suspend fun applyPurchaseList(purchases: List<Purchase>) {
        val relevantPurchases = purchases.filter { purchase ->
            purchase.products.any { it in SpendlyBillingProducts.ALL_SUBSCRIPTION_IDS }
        }

        val activePurchased = relevantPurchases.firstOrNull {
            it.purchaseState == Purchase.PurchaseState.PURCHASED
        }
        val pendingPurchase = relevantPurchases.firstOrNull {
            it.purchaseState == Purchase.PurchaseState.PENDING
        }

        if (activePurchased != null) {
            var acknowledged = activePurchased.isAcknowledged
            if (!acknowledged) {
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(activePurchased.purchaseToken)
                    .build()
                val ackResult = withContext(Dispatchers.IO) {
                    runCatching { billingClient.acknowledgePurchase(ackParams) }.getOrNull()
                }
                acknowledged = ackResult?.responseCode == BillingClient.BillingResponseCode.OK
            }
            val matchedProduct = activePurchased.products.firstOrNull {
                it in SpendlyBillingProducts.ALL_SUBSCRIPTION_IDS
            } ?: activePurchased.products.firstOrNull()

            _state.update {
                it.copy(
                    isProActive = true,
                    activeProductId = matchedProduct,
                    isAutoRenewing = activePurchased.isAutoRenewing,
                    isPendingPurchase = false,
                    isAcknowledged = acknowledged,
                    purchaseTimeMillis = activePurchased.purchaseTime,
                    orderId = activePurchased.orderId,
                    statusMessage = null,
                    lastSyncedMillis = System.currentTimeMillis(),
                )
            }
        } else if (pendingPurchase != null) {
            _state.update {
                it.copy(
                    isProActive = false,
                    activeProductId = pendingPurchase.products.firstOrNull(),
                    isAutoRenewing = false,
                    isPendingPurchase = true,
                    isAcknowledged = false,
                    purchaseTimeMillis = pendingPurchase.purchaseTime,
                    orderId = pendingPurchase.orderId,
                    statusMessage = "Payment pending confirmation by Google Play. Spendly Pro unlocks automatically once cleared.",
                    lastSyncedMillis = System.currentTimeMillis(),
                )
            }
        } else {
            _state.update {
                it.copy(
                    isProActive = false,
                    activeProductId = null,
                    isAutoRenewing = false,
                    isPendingPurchase = false,
                    isAcknowledged = false,
                    purchaseTimeMillis = null,
                    orderId = null,
                    lastSyncedMillis = System.currentTimeMillis(),
                )
            }
        }
    }

    fun launchSubscriptionPurchase(
        activity: Activity?,
        plan: ProPlanOffer,
    ): String? {
        if (activity == null) {
            return "Unable to open Google Play checkout from this screen."
        }
        val productDetails = liveProductDetails[plan.productId]
        if (!billingClient.isReady || productDetails == null || plan.offerToken.isBlank()) {
            connectAndSync()
            return "Live Google Play Store product details are not available yet. Ensure Google Play is signed in and SKU \"${plan.productId}\" is active in Play Console."
        }

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .setOfferToken(plan.offerToken)
            .build()

        val flowBuilder = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))

        obfuscatedUserId?.takeIf { it.isNotBlank() }?.let { rawId ->
            flowBuilder.setObfuscatedAccountId(hashIdentifier(rawId))
        }

        val result = billingClient.launchBillingFlow(activity, flowBuilder.build())
        return if (result.responseCode == BillingClient.BillingResponseCode.OK) {
            null
        } else {
            formatBillingErrorMessage(result).also { msg ->
                _state.update { it.copy(statusMessage = msg) }
            }
        }
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    fun close() {
        runCatching { billingClient.endConnection() }
        scope.cancel()
    }

    companion object {
        private const val TAG = "SpendlyBilling"

        fun openPlaySubscriptionManagement(
            context: Context,
            activeProductId: String? = null,
        ) {
            val packageName = context.packageName
            val uri = if (!activeProductId.isNullOrBlank()) {
                Uri.parse(
                    "https://play.google.com/store/account/subscriptions?sku=${Uri.encode(activeProductId)}&package=${Uri.encode(packageName)}"
                )
            } else {
                Uri.parse("https://play.google.com/store/account/subscriptions")
            }
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }

        private fun pickPreferredSubscriptionOffer(
            details: ProductDetails,
        ): ProductDetails.SubscriptionOfferDetails? {
            val offers = details.subscriptionOfferDetails.orEmpty()
            if (offers.isEmpty()) return null
            // Prefer promotional/free-trial offer if Play marked the user eligible, else base plan.
            return offers.firstOrNull { !it.offerId.isNullOrBlank() } ?: offers.first()
        }

        private fun formatBillingErrorMessage(result: BillingResult): String {
            return when (result.responseCode) {
                BillingClient.BillingResponseCode.BILLING_UNAVAILABLE ->
                    "Google Play Billing is unavailable on this device or emulator."
                BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
                BillingClient.BillingResponseCode.NETWORK_ERROR ->
                    "Unable to reach Google Play. Check your internet connection and retry."
                BillingClient.BillingResponseCode.DEVELOPER_ERROR ->
                    "Play Console product configuration pending for this package ID."
                else -> result.debugMessage.takeIf { it.isNotBlank() }
                    ?: "Google Play Billing returned code ${result.responseCode}."
            }
        }

        private fun hashIdentifier(input: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }.take(64)
        }
    }
}
