package com.example.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import com.example.BuildConfig
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.wallet.IsReadyToPayRequest
import com.google.android.gms.wallet.PaymentCardRecognitionIntentRequest
import com.google.android.gms.wallet.PaymentCardRecognitionResult
import com.google.android.gms.wallet.PaymentsClient
import com.google.android.gms.wallet.Wallet
import com.google.android.gms.wallet.WalletConstants
import org.json.JSONArray
import org.json.JSONObject

/**
 * Privacy-preserving preview extracted from Google Play Services camera card OCR.
 * Intentionally excludes the full PAN and CVV so sensitive card numbers are never retained.
 */
data class ScannedCardPreview(
    val network: String,
    val lastFour: String,
    val validThru: String,
    val suggestedFinishId: String?,
)

data class WalletCardPreset(
    val id: String,
    val issuerName: String,
    val network: String,
    val suggestedFinishId: String,
    val defaultCardType: String, // "CREDIT_CARD" or "DEBIT_CARD"
)

val popularWalletCardPresets: List<WalletCardPreset> = listOf(
    WalletCardPreset("chase", "Chase", "Visa", "SAPPHIRE", "CREDIT_CARD"),
    WalletCardPreset("citi", "Citi", "Mastercard", "OBSIDIAN", "CREDIT_CARD"),
    WalletCardPreset("amex", "Amex", "Amex", "CHAMPAGNE", "CREDIT_CARD"),
    WalletCardPreset("capital_one", "Capital One", "Mastercard", "GRAPHITE", "CREDIT_CARD"),
    WalletCardPreset("wise", "Wise", "Visa", "EMERALD", "DEBIT_CARD"),
    WalletCardPreset("monzo", "Monzo", "Mastercard", "CORAL", "DEBIT_CARD"),
    WalletCardPreset("revolut", "Revolut", "Mastercard", "SAPPHIRE", "DEBIT_CARD"),
    WalletCardPreset("hsbc", "HSBC", "Visa", "CRIMSON", "CREDIT_CARD"),
)

enum class GoogleWalletDeviceStatus {
    CHECKING,
    READY_WITH_SAVED_CARDS,
    GOOGLE_PAY_SUPPORTED_NO_CARDS,
    UNAVAILABLE,
}

object GoogleWalletHelper {

    const val GOOGLE_WALLET_PACKAGE = "com.google.android.apps.walletnfcrel"
    private const val GOOGLE_WALLET_WEB_URL = "https://wallet.google.com"

    fun isGoogleWalletInstalled(context: Context): Boolean {
        return runCatching {
            context.packageManager.getLaunchIntentForPackage(GOOGLE_WALLET_PACKAGE) != null
        }.getOrDefault(false)
    }

    /**
     * Launches the Google Wallet Android app if installed, or opens wallet.google.com in the browser.
     * Returns true if an activity was launched cleanly.
     */
    fun openGoogleWalletApp(context: Context): Boolean {
        val launchIntent = runCatching {
            context.packageManager.getLaunchIntentForPackage(GOOGLE_WALLET_PACKAGE)
        }.getOrNull()

        if (launchIntent != null) {
            if (context !is Activity) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return try {
                context.startActivity(launchIntent)
                true
            } catch (_: ActivityNotFoundException) {
                openGoogleWalletWebFallback(context)
            }
        }
        return openGoogleWalletWebFallback(context)
    }

    private fun openGoogleWalletWebFallback(context: Context): Boolean {
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(GOOGLE_WALLET_WEB_URL)).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return try {
            context.startActivity(webIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    /**
     * Checks via Google Play Services (`isReadyToPay`) whether Google Wallet / Google Pay
     * is available on this device and whether eligible payment cards are configured.
     * Note: Google's platform security forbids third-party apps from reading saved card numbers.
     */
    fun checkGooglePayReady(
        context: Context,
        onResult: (GoogleWalletDeviceStatus) -> Unit,
    ) {
        if (!isPlayServicesUsable(context)) {
            onResult(GoogleWalletDeviceStatus.UNAVAILABLE)
            return
        }
        val client = createPaymentsClient(context, WalletConstants.ENVIRONMENT_PRODUCTION)
        if (client == null) {
            onResult(GoogleWalletDeviceStatus.UNAVAILABLE)
            return
        }

        val withCardsRequest = buildIsReadyToPayRequest(existingPaymentMethodRequired = true)
        val generalRequest = buildIsReadyToPayRequest(existingPaymentMethodRequired = false)
        if (withCardsRequest == null || generalRequest == null) {
            onResult(GoogleWalletDeviceStatus.UNAVAILABLE)
            return
        }

        runCatching {
            client.isReadyToPay(withCardsRequest)
                .addOnCompleteListener { savedCardsTask ->
                    val hasSavedCards = runCatching {
                        savedCardsTask.getResult(ApiException::class.java) == true
                    }.getOrDefault(false)

                    if (hasSavedCards) {
                        onResult(GoogleWalletDeviceStatus.READY_WITH_SAVED_CARDS)
                    } else {
                        runCatching {
                            client.isReadyToPay(generalRequest)
                                .addOnCompleteListener { supportTask ->
                                    val supported = runCatching {
                                        supportTask.getResult(ApiException::class.java) == true
                                    }.getOrDefault(false)
                                    onResult(
                                        if (supported) {
                                            GoogleWalletDeviceStatus.GOOGLE_PAY_SUPPORTED_NO_CARDS
                                        } else {
                                            GoogleWalletDeviceStatus.UNAVAILABLE
                                        }
                                    )
                                }
                                .addOnFailureListener {
                                    onResult(GoogleWalletDeviceStatus.UNAVAILABLE)
                                }
                        }.onFailure {
                            onResult(GoogleWalletDeviceStatus.UNAVAILABLE)
                        }
                    }
                }
                .addOnFailureListener {
                    onResult(GoogleWalletDeviceStatus.UNAVAILABLE)
                }
        }.onFailure {
            onResult(GoogleWalletDeviceStatus.UNAVAILABLE)
        }
    }

    /**
     * Launches Google Play Services' zero-permission PaymentCardRecognition camera OCR flow.
     * The camera UI runs inside Google Play Services — Spendly never requires CAMERA permission.
     */
    fun requestPaymentCardRecognition(
        context: Context,
        onIntentSenderReady: (IntentSender) -> Unit,
        onUnavailable: (String) -> Unit,
    ) {
        if (!isPlayServicesUsable(context)) {
            onUnavailable(
                "Card camera scan isn't available on this device/emulator. Open Google Wallet or enter the last 4 digits and MM/YY below."
            )
            return
        }
        val primaryEnv = if (BuildConfig.DEBUG) {
            WalletConstants.ENVIRONMENT_TEST
        } else {
            WalletConstants.ENVIRONMENT_PRODUCTION
        }
        val fallbackEnv = if (primaryEnv == WalletConstants.ENVIRONMENT_TEST) {
            WalletConstants.ENVIRONMENT_PRODUCTION
        } else {
            WalletConstants.ENVIRONMENT_TEST
        }

        requestRecognitionWithEnvironment(
            context = context,
            environment = primaryEnv,
            onIntentSenderReady = onIntentSenderReady,
            onFailure = {
                requestRecognitionWithEnvironment(
                    context = context,
                    environment = fallbackEnv,
                    onIntentSenderReady = onIntentSenderReady,
                    onFailure = {
                        onUnavailable(
                            "Card camera scan isn't available on this device/emulator. Open Google Wallet or enter the last 4 digits and MM/YY below."
                        )
                    },
                )
            },
        )
    }

    private fun requestRecognitionWithEnvironment(
        context: Context,
        environment: Int,
        onIntentSenderReady: (IntentSender) -> Unit,
        onFailure: () -> Unit,
    ) {
        val client = createPaymentsClient(context, environment)
        if (client == null) {
            onFailure()
            return
        }

        runCatching {
            val request = PaymentCardRecognitionIntentRequest.getDefaultInstance()
            client.getPaymentCardRecognitionIntent(request)
                .addOnSuccessListener { response ->
                    val sender = runCatching {
                        response.paymentCardRecognitionPendingIntent.intentSender
                    }.getOrNull()
                    if (sender != null) {
                        onIntentSenderReady(sender)
                    } else {
                        onFailure()
                    }
                }
                .addOnFailureListener {
                    onFailure()
                }
        }.onFailure {
            onFailure()
        }
    }

    /**
     * Parses Play Services' PaymentCardRecognitionResult and immediately discards the full PAN,
     * keeping only card network, last 4 digits, expiration MM/YY, and suggested finish style.
     */
    fun parseRecognizedCardResult(data: Intent?): ScannedCardPreview? {
        if (data == null) return null
        val result = runCatching {
            PaymentCardRecognitionResult.getFromIntent(data)
        }.getOrNull() ?: return null

        val exp = result.creditCardExpirationDate
        return extractMaskedCardPreview(
            pan = result.pan,
            expiryMonth = exp?.month,
            expiryYear = exp?.year,
        )
    }

    fun extractMaskedCardPreview(
        pan: String,
        expiryMonth: Int?,
        expiryYear: Int?,
    ): ScannedCardPreview? {
        val digits = pan.filter { it.isDigit() }
        if (digits.length < 4) return null

        val network = detectCardNetworkFromBin(digits)
        val lastFour = digits.takeLast(4)
        val validThru = formatExpiryMonthYear(expiryMonth, expiryYear)
        return ScannedCardPreview(
            network = network,
            lastFour = lastFour,
            validThru = validThru,
            suggestedFinishId = suggestedFinishIdForNetwork(network),
        )
    }

    /**
     * Parses masked card hints copied from Google Wallet, bank apps, or statements
     * (e.g., "Chase Visa ••4821 12/28", "**** 8821", or "4111xxxxxxxx4821 08/29").
     * Discards full numbers immediately and keeps only network, last 4 digits, and optional MM/YY.
     */
    fun parseClipboardCardHint(clipText: String): ScannedCardPreview? {
        val raw = clipText.trim()
        if (raw.isEmpty()) return null

        // Extract MM/YY or MM/YYYY expiry if present
        val expiryMatch = Regex("""\b(0?[1-9]|1[0-2])\s*/\s*(?:20)?(\d{2})\b""").find(raw)
        val validThru = if (expiryMatch != null) {
            val mm = expiryMatch.groupValues[1].toIntOrNull()
            val yy = expiryMatch.groupValues[2].toIntOrNull()
            formatExpiryMonthYear(mm, yy)
        } else {
            ""
        }

        // Remove the matched expiry substring so MM / YY digits aren't misread as card digits
        val withoutExpiry = if (expiryMatch != null) {
            raw.removeRange(expiryMatch.range)
        } else {
            raw
        }

        // Prefer masked suffix patterns like ••4821, ** 4821, x4821, ending in 4821
        val maskedSuffix = Regex("""(?:[•*xX·]{2,}|ending\s+in\s+)(\d{4})\b""", RegexOption.IGNORE_CASE)
            .find(withoutExpiry)
            ?.groupValues
            ?.getOrNull(1)

        val contiguousDigits = withoutExpiry.filter { it.isDigit() }
        val fourDigitGroups = Regex("""\b\d{4}\b""").findAll(withoutExpiry).map { it.value }.toList()

        val lastFour = when {
            maskedSuffix != null -> maskedSuffix
            contiguousDigits.length >= 12 -> contiguousDigits.takeLast(4)
            fourDigitGroups.isNotEmpty() -> fourDigitGroups.last()
            else -> return null
        }

        val keywordNetwork = when {
            raw.contains("amex", ignoreCase = true) || raw.contains("american express", ignoreCase = true) -> "Amex"
            raw.contains("mastercard", ignoreCase = true) || raw.contains("master card", ignoreCase = true) -> "Mastercard"
            raw.contains("visa", ignoreCase = true) -> "Visa"
            raw.contains("discover", ignoreCase = true) -> "Discover"
            raw.contains("rupay", ignoreCase = true) -> "RuPay"
            raw.contains("unionpay", ignoreCase = true) -> "UnionPay"
            raw.contains("jcb", ignoreCase = true) -> "JCB"
            else -> null
        }

        val network = keywordNetwork ?: if (contiguousDigits.length >= 6) {
            detectCardNetworkFromBin(contiguousDigits)
        } else {
            "Bank"
        }

        return ScannedCardPreview(
            network = network,
            lastFour = lastFour,
            validThru = validThru,
            suggestedFinishId = suggestedFinishIdForNetwork(network),
        )
    }

    fun detectCardNetworkFromBin(panOrDigits: String): String {
        val digits = panOrDigits.filter { it.isDigit() }
        if (digits.isEmpty()) return "Bank"

        val first2 = digits.take(2).toIntOrNull()
        val first4 = digits.take(4).toIntOrNull()
        val first6 = digits.take(6).toIntOrNull()

        return when {
            digits.startsWith("4") -> "Visa"
            digits.startsWith("34") || digits.startsWith("37") -> "Amex"
            first2 != null && first2 in 51..55 -> "Mastercard"
            first4 != null && first4 in 2221..2720 -> "Mastercard"
            digits.startsWith("6521") || digits.startsWith("6522") || digits.startsWith("508") -> "RuPay"
            digits.startsWith("81") || digits.startsWith("82") -> "RuPay"
            digits.startsWith("6011") -> "Discover"
            digits.startsWith("65") -> "Discover"
            digits.length >= 3 && (digits.take(3).toIntOrNull() in 644..649) -> "Discover"
            first6 != null && first6 in 622126..622925 -> "Discover"
            digits.startsWith("60") -> "RuPay"
            digits.startsWith("62") -> "UnionPay"
            first4 != null && first4 in 3528..3589 -> "JCB"
            else -> "Bank"
        }
    }

    fun formatExpiryMonthYear(month: Int?, year: Int?): String {
        if (month == null || year == null) return ""
        if (month !in 1..12 || year <= 0) return ""
        val twoDigitYear = year % 100
        return "%02d/%02d".format(month, twoDigitYear)
    }

    fun suggestedFinishIdForNetwork(network: String): String? {
        return when (network.lowercase()) {
            "visa" -> "SAPPHIRE"
            "mastercard" -> "OBSIDIAN"
            "amex" -> "CHAMPAGNE"
            "discover" -> "CORAL"
            "rupay" -> "EMERALD"
            "unionpay" -> "CRIMSON"
            "jcb" -> "PLUM"
            else -> null
        }
    }

    private fun isPlayServicesUsable(context: Context): Boolean {
        val status = runCatching {
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
        }.getOrDefault(ConnectionResult.SERVICE_MISSING)
        return status == ConnectionResult.SUCCESS
    }

    private fun createPaymentsClient(context: Context, environment: Int): PaymentsClient? {
        val activity = findActivity(context)
        val options = Wallet.WalletOptions.Builder()
            .setEnvironment(environment)
            .build()
        return runCatching {
            if (activity != null) {
                Wallet.getPaymentsClient(activity, options)
            } else {
                Wallet.getPaymentsClient(context.applicationContext ?: context, options)
            }
        }.getOrNull()
    }

    private fun buildIsReadyToPayRequest(existingPaymentMethodRequired: Boolean): IsReadyToPayRequest? {
        return runCatching {
            val cardMethod = JSONObject().apply {
                put("type", "CARD")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("allowedAuthMethods", JSONArray(listOf("PAN_ONLY", "CRYPTOGRAM_3DS")))
                        put("allowedCardNetworks", JSONArray(listOf("AMEX", "DISCOVER", "JCB", "MASTERCARD", "VISA")))
                    },
                )
            }
            val payload = JSONObject().apply {
                put("apiVersion", 2)
                put("apiVersionMinor", 0)
                put("allowedPaymentMethods", JSONArray().put(cardMethod))
                if (existingPaymentMethodRequired) {
                    put("existingPaymentMethodRequired", true)
                }
            }
            IsReadyToPayRequest.fromJson(payload.toString())
        }.getOrNull()
    }

    private tailrec fun findActivity(context: Context): Activity? {
        return when (context) {
            is Activity -> context
            is ContextWrapper -> findActivity(context.baseContext)
            else -> null
        }
    }
}
