package com.example.ai

import androidx.compose.runtime.Immutable
import com.example.model.CategoryRecord
import com.example.model.TransactionType
import com.example.viewmodel.SpendlyUiState
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.math.sqrt

enum class SpendlyAiIntent(val label: String) {
    LOG_EXPENSE("Log Expense"),
    LOG_INCOME("Log Income"),
    CREATE_BUDGET("Create Budget"),
    CREATE_SUBSCRIPTION("Track Subscription"),
    AUDIT_BURN("Burn & Leak Audit"),
    CARD_UTILIZATION("Card & Wallet Analysis"),
    SUBSCRIPTION_REVIEW("Subscription Review"),
    RUNWAY_FORECAST("Runway & Forecast"),
    SAVINGS_PLAN("50/30/20 Savings Plan"),
    CATEGORY_DIAGNOSIS("Category Diagnosis"),
    AFFORDABILITY_CHECK("Affordability Check"),
    TUTORIAL_HELP("App Tutorial"),
    OPEN_SCREEN("Navigate App"),
    GENERAL_CHAT("Financial Chat"),
}

@Immutable
data class AiConversationMemory(
    val lastIntent: SpendlyAiIntent? = null,
    val lastCategoryId: String? = null,
    val lastAmountMinor: Long? = null,
    val lastTopicRoute: String? = null,
    val turnCount: Int = 0,
)

@Immutable
data class NluParseResult(
    val rawPrompt: String,
    val normalizedTokens: List<String>,
    val intent: SpendlyAiIntent,
    val confidence: Double,
    val isBanglaScript: Boolean,
    val isBanglish: Boolean,
    val extractedAmountMinor: Long?,
    val extractedCurrencyCode: String,
    val matchedCategoryId: String?,
    val matchedCategoryName: String?,
    val extractedTitle: String,
    val targetRoute: String?,
    val tutorialTopicId: String?,
)

object SpendlyNluEngine {

    private val TOKEN_SPLIT_REGEX = Regex("[^a-z0-9\\u0980-\\u09FF]+")
    private val AMOUNT_REGEX = Regex(
        "(?:[$৳€£₹]|usd|bdt|taka|tk|টাকা|eur|gbp|inr)?\\s*(\\d+(?:[.,]\\d{1,2})?)\\s*(k|thousand|হাজার)?\\s*(?:[$৳€£₹]|usd|bdt|taka|tk|টাকা|eur|gbp|inr)?",
        RegexOption.IGNORE_CASE,
    )

    private val BANGLA_UNICODE_RANGE = '\u0980'..'\u09FF'

    private val BANGLISH_MARKERS = setOf(
        "khoroch", "kharcha", "taka", "tk", "amar", "ami", "koto", "keno", "ekhon",
        "khabar", "khaite", "khete", "kinlam", "kinte", "parbo", "baje", "ma", "maa",
        "bondho", "hobe", "lagbe", "ache", "nai", "dekho", "koro", "bolo", "shono",
        "hisab", "bajet", "beton", "ay", "bye", "bhai", "dost", "bondhu",
    )

    // Weighted term prototypes for each intent (TF-IDF / Cosine Similarity scorer)
    private val INTENT_PROTOTYPES: Map<SpendlyAiIntent, Map<String, Double>> = mapOf(
        SpendlyAiIntent.LOG_EXPENSE to mapOf(
            "spent" to 2.8, "spend" to 2.2, "paid" to 2.6, "bought" to 2.8, "log" to 2.3,
            "add" to 1.6, "record" to 2.2, "coffee" to 2.0, "lunch" to 2.1, "dinner" to 2.1,
            "uber" to 2.0, "groceries" to 2.0, "khoroch" to 3.0, "kharcha" to 3.0,
            "kinlam" to 3.0, "khailam" to 2.8, "dilam" to 2.6, "খরচ" to 3.0, "কিনলাম" to 3.0,
            "খাইলাম" to 2.8, "দিলাম" to 2.6, "লাঞ্চ" to 2.4, "কফি" to 2.4,
        ),
        SpendlyAiIntent.LOG_INCOME to mapOf(
            "earned" to 3.0, "received" to 2.8, "income" to 2.8, "salary" to 3.0, "freelance" to 2.6,
            "bonus" to 2.6, "payout" to 2.6, "deposit" to 2.4, "client" to 1.9, "beton" to 3.2,
            "peyechi" to 2.9, "paichi" to 2.9, "বেতন" to 3.2, "আয়" to 3.0, "পেয়েছি" to 2.9,
            "পাইছি" to 2.9, "বোনাস" to 2.6,
        ),
        SpendlyAiIntent.CREATE_BUDGET to mapOf(
            "budget" to 3.0, "cap" to 2.8, "limit" to 2.7, "set" to 2.1, "create" to 2.1,
            "rule" to 2.2, "strict" to 1.8, "allowance" to 2.4, "bajet" to 3.0,
            "বাজেট" to 3.2, "লিমিট" to 3.0, "সীমা" to 2.8, "নিয়ম" to 2.3,
        ),
        SpendlyAiIntent.CREATE_SUBSCRIPTION to mapOf(
            "track" to 2.2, "add" to 1.7, "subscription" to 2.7, "recurring" to 2.5,
            "netflix" to 2.6, "spotify" to 2.6, "chatgpt" to 2.5, "youtube" to 2.4,
            "icloud" to 2.4, "gym" to 2.3, "fiber" to 2.2, "সাবস্ক্রিপশন" to 2.7,
        ),
        SpendlyAiIntent.AUDIT_BURN to mapOf(
            "audit" to 3.2, "leak" to 3.0, "leaking" to 3.0, "waste" to 2.9, "wasting" to 2.9,
            "roast" to 3.0, "scold" to 3.0, "honest" to 2.4, "check" to 2.0, "wins" to 2.2,
            "celebrate" to 2.4, "impulse" to 2.6, "দেখো" to 2.6, "বাজে" to 2.7, "নষ্ট" to 2.9,
            "অডিট" to 3.2, "dekho" to 2.6, "khorch" to 2.4,
        ),
        SpendlyAiIntent.CARD_UTILIZATION to mapOf(
            "card" to 2.9, "cards" to 2.9, "credit" to 2.8, "utilization" to 3.4, "debit" to 2.7,
            "wallet" to 2.6, "visa" to 2.6, "mastercard" to 2.6, "amex" to 2.6, "debt" to 2.5,
            "কার্ড" to 3.0, "ক্রেডিট" to 2.9, "ওয়ালেট" to 2.8,
        ),
        SpendlyAiIntent.SUBSCRIPTION_REVIEW to mapOf(
            "subscription" to 2.9, "subscriptions" to 3.0, "pause" to 3.0, "cancel" to 3.0,
            "renewal" to 2.8, "membership" to 2.3, "pro" to 1.8, "which" to 1.5,
            "সাবস্ক্রিপশন" to 3.0, "বাতিল" to 2.8, "রিনিউ" to 2.6,
        ),
        SpendlyAiIntent.RUNWAY_FORECAST to mapOf(
            "runway" to 3.5, "days" to 2.5, "last" to 2.1, "survive" to 2.8, "forecast" to 3.2,
            "burn" to 2.6, "rate" to 2.2, "end" to 1.9, "month" to 1.7, "balance" to 2.1,
            "কতদিন" to 3.4, "চলবে" to 3.2, "ব্যালেন্স" to 2.6, "হিসাব" to 2.5,
        ),
        SpendlyAiIntent.SAVINGS_PLAN to mapOf(
            "50" to 2.6, "30" to 2.4, "20" to 2.4, "save" to 2.9, "saving" to 3.0,
            "savings" to 3.0, "plan" to 2.5, "goal" to 2.6, "emergency" to 3.0, "buffer" to 2.8,
            "invest" to 2.5, "সঞ্চয়" to 3.2, "জমা" to 2.9, "সেভ" to 2.9, "পরিকল্পনা" to 2.6,
        ),
        SpendlyAiIntent.CATEGORY_DIAGNOSIS to mapOf(
            "where" to 2.4, "category" to 3.0, "categories" to 3.0, "food" to 2.3,
            "dining" to 2.5, "shopping" to 2.4, "travel" to 2.2, "groceries" to 2.3,
            "most" to 2.1, "biggest" to 2.3, "কোথায়" to 3.0, "খাওয়া" to 2.6, "খাবারে" to 2.7,
        ),
        SpendlyAiIntent.AFFORDABILITY_CHECK to mapOf(
            "afford" to 3.5, "treat" to 3.0, "weekend" to 2.7, "should" to 1.8, "buy" to 2.2,
            "okay" to 1.9, "safe" to 2.0, "সাধ্য" to 3.2, "পারবো" to 2.9, "কিনতে" to 2.6,
            "parbo" to 2.8, "kinte" to 2.5,
        ),
        SpendlyAiIntent.TUTORIAL_HELP to mapOf(
            "tutorial" to 3.4, "how" to 2.3, "explain" to 3.0, "teach" to 3.1, "guide" to 3.0,
            "work" to 2.0, "works" to 2.2, "step" to 2.3, "difference" to 2.5, "control" to 2.5,
            "feature" to 2.2, "hero" to 2.6, "csv" to 2.8, "json" to 2.8, "alert" to 2.3,
            "কীভাবে" to 3.1, "টিউটোরিয়াল" to 3.4, "শেখাও" to 3.2, "বোঝাও" to 3.0,
        ),
        SpendlyAiIntent.OPEN_SCREEN to mapOf(
            "open" to 3.3, "go" to 2.3, "show" to 2.2, "navigate" to 3.2, "jump" to 2.9,
            "screen" to 2.5, "page" to 2.4, "খোলো" to 3.2, "যাও" to 2.9, "দেখাও" to 2.4,
        ),
        SpendlyAiIntent.GENERAL_CHAT to mapOf(
            "hi" to 2.2, "hello" to 2.2, "hey" to 2.1, "thanks" to 2.4, "thank" to 2.4,
            "ok" to 1.8, "good" to 1.7, "হ্যালো" to 2.5, "কেমন" to 2.6, "ধন্যবাদ" to 2.6,
            "মা" to 2.0, "bro" to 2.0, "partner" to 2.0,
        ),
    )

    private val EXPENSE_CATEGORY_LEXICON: Map<String, List<String>> = mapOf(
        "cat_dining" to listOf("coffee", "cafe", "starbucks", "lunch", "dinner", "breakfast", "restaurant", "burger", "pizza", "tea", "chai", "biryani", "takeout", "food", "dining", "eat", "কফি", "চা", "লাঞ্চ", "ডিনার", "খাবার", "খাওয়া", "রেস্টুরেন্ট", "বাইরে"),
        "cat_groceries" to listOf("grocery", "groceries", "supermarket", "vegetables", "milk", "rice", "bread", "market", "bazar", "shwapno", "walmart", "aldi", "costco", "বাজার", "চাল", "ডাল", "সবজি", "মুদি"),
        "cat_transport" to listOf("uber", "pathao", "lyft", "taxi", "cab", "bus", "train", "metro", "fuel", "gas", "petrol", "rickshaw", "parking", "toll", "ভাড়া", "উবার", "পাঠাও", "বাস", "রিকশা", "তেল"),
        "cat_housing" to listOf("rent", "mortgage", "apartment", "house", "flat", "landlord", "বাসা", "ভাড়া", "বাড়ি"),
        "cat_utilities" to listOf("electric", "electricity", "wifi", "internet", "fiber", "water", "bill", "phone", "recharge", "mobile", "netflix", "spotify", "icloud", "chatgpt", "বিদ্যুৎ", "বিল", "ইন্টারনেট", "ওয়াইফাই", "রিচার্জ"),
        "cat_shopping" to listOf("shirt", "shoes", "clothes", "amazon", "daraz", "shopping", "mall", "gadget", "headphones", "watch", "gift", "শপিং", "জামা", "জুতা", "গিফট"),
        "cat_health" to listOf("doctor", "medicine", "pharmacy", "hospital", "clinic", "gym", "fitness", "health", "ডাক্তার", "ওষুধ", "হাসপাতাল", "জিম"),
        "cat_travel" to listOf("flight", "hotel", "airbnb", "trip", "vacation", "travel", "ticket", "resort", "ভ্রমণ", "টিকিট", "হোটেল", "ফ্লাইট"),
    )

    private val INCOME_CATEGORY_LEXICON: Map<String, List<String>> = mapOf(
        "cat_salary" to listOf("salary", "paycheck", "payroll", "monthly", "beton", "বেতন", "মাসিক"),
        "cat_freelance" to listOf("freelance", "client", "project", "gig", "contract", "fiverr", "upwork", "ফ্রিল্যান্স", "প্রজেক্ট", "ক্লায়েন্ট"),
        "cat_interest" to listOf("interest", "dividend", "profit", "yield", "bank", "সুদ", "লভ্যাংশ", "মুনাফা"),
    )

    private val ROUTE_KEYWORDS: List<Pair<List<String>, String>> = listOf(
        listOf("budget", "budgets", "বাজেট") to "budgets",
        listOf("subscription", "subscriptions", "সাবস্ক্রিপশন") to "subscriptions",
        listOf("account", "accounts", "card", "cards", "wallet", "কার্ড", "ওয়ালেট") to "accounts",
        listOf("activity", "transactions", "history", "লেনদেন") to "activity",
        listOf("report", "reports", "analytics", "chart", "রিপোর্ট") to "reports",
        listOf("pro", "membership", "upgrade", "billing", "প্রো") to "pro_membership",
        listOf("csv", "json", "import", "export", "backup") to "import_export",
        listOf("currency", "fx", "rate", "কারেন্সি") to "currency_settings",
        listOf("home", "dashboard", "হোম") to "home",
    )

    fun parse(
        prompt: String,
        uiState: SpendlyUiState,
        snapshot: LedgerIntelligenceSnapshot,
        memory: AiConversationMemory,
    ): NluParseResult {
        val digitNormalized = SpendlyHabitLearner.normalizeBengaliDigits(prompt.trim())
        val lower = digitNormalized.lowercase()
        val tokens = lower.split(TOKEN_SPLIT_REGEX).filter { it.isNotBlank() }

        val isBanglaScript = prompt.any { it in BANGLA_UNICODE_RANGE }
        val isBanglish = !isBanglaScript && tokens.any { it in BANGLISH_MARKERS }

        val amountResult = extractAmountAndCurrency(digitNormalized, uiState.defaultCurrencyCode)

        // Score all intents via TF-IDF Cosine Similarity + contextual structural priors
        val intentScores = mutableMapOf<SpendlyAiIntent, Double>()
        val tokenFreq = tokens.groupingBy { it }.eachCount()
        val docNorm = sqrt(tokenFreq.values.sumOf { (it * it).toDouble() }).coerceAtLeast(1.0)

        for ((intent, prototype) in INTENT_PROTOTYPES) {
            var dot = 0.0
            var protoNormSq = 0.0
            for ((term, weight) in prototype) {
                protoNormSq += weight * weight
                val tf = tokenFreq[term] ?: 0
                if (tf > 0) {
                    dot += tf * weight
                } else if (tokens.any { it.startsWith(term) && term.length >= 3 }) {
                    dot += 0.70 * weight
                }
            }
            val cosine = dot / (docNorm * sqrt(protoNormSq).coerceAtLeast(1.0))
            intentScores[intent] = cosine
        }

        // Structural heuristics to boost genuine intent disambiguation
        val hasAmount = amountResult.amountMinor != null && amountResult.amountMinor > 0L
        if (hasAmount) {
            intentScores[SpendlyAiIntent.LOG_EXPENSE] = (intentScores[SpendlyAiIntent.LOG_EXPENSE] ?: 0.0) + 0.18
            if (tokens.any { it in setOf("budget", "cap", "limit", "bajet", "বাজেট", "লিমিট") }) {
                intentScores[SpendlyAiIntent.CREATE_BUDGET] = (intentScores[SpendlyAiIntent.CREATE_BUDGET] ?: 0.0) + 0.45
            }
            if (tokens.any { it in setOf("salary", "earned", "income", "freelance", "received", "bonus", "বেতন", "আয়", "পাইছি", "পেয়েছি", "beton") }) {
                intentScores[SpendlyAiIntent.LOG_INCOME] = (intentScores[SpendlyAiIntent.LOG_INCOME] ?: 0.0) + 0.50
            }
            if (tokens.any { it in setOf("subscription", "netflix", "spotify", "icloud", "chatgpt", "monthly", "সাবস্ক্রিপশন") } &&
                tokens.none { it in setOf("pause", "cancel", "wasting", "waste") }
            ) {
                intentScores[SpendlyAiIntent.CREATE_SUBSCRIPTION] = (intentScores[SpendlyAiIntent.CREATE_SUBSCRIPTION] ?: 0.0) + 0.42
            }
        }

        // If user asks "Can I afford a coffee/treat?" don't misclassify as LOG_EXPENSE
        if (tokens.any { it in setOf("afford", "can", "should", "parbo", "পারবো", "সাধ্য") }) {
            intentScores[SpendlyAiIntent.AFFORDABILITY_CHECK] = (intentScores[SpendlyAiIntent.AFFORDABILITY_CHECK] ?: 0.0) + 0.40
        }

        // If prompt clearly asks "how does ... work" / "teach me" / "tutorial"
        if (lower.contains("how ") || lower.contains("tutorial") || lower.contains("teach me") ||
            lower.contains("explain ") || lower.contains("কীভাবে") || lower.contains("টিউটোরিয়াল")
        ) {
            intentScores[SpendlyAiIntent.TUTORIAL_HELP] = (intentScores[SpendlyAiIntent.TUTORIAL_HELP] ?: 0.0) + 0.35
        }

        // Multi-turn memory continuity for short follow-ups ("why?", "more", "what about that?", "আরেকটু বলো")
        if (tokens.size <= 3 && memory.lastIntent != null && intentScores.values.maxOrNull().let { (it ?: 0.0) < 0.22 }) {
            intentScores[memory.lastIntent] = 0.38
        }

        val ranked = intentScores.entries.sortedByDescending { it.value }
        val topIntent = ranked.firstOrNull()?.key ?: SpendlyAiIntent.GENERAL_CHAT
        val topScore = ranked.firstOrNull()?.value ?: 0.0
        val resolvedIntent = if (topScore < 0.10) SpendlyAiIntent.GENERAL_CHAT else topIntent
        val confidence = ((topScore * 1.45).coerceIn(0.32, 0.98))

        // Extract category using explicit lexicon + Naive Bayes habit learner from user's own history
        val txType = if (resolvedIntent == SpendlyAiIntent.LOG_INCOME) TransactionType.INCOME else TransactionType.EXPENSE
        val (catId, catName) = resolveCategory(
            tokens = tokens,
            categories = uiState.categories,
            snapshot = snapshot,
            targetType = txType,
            fallbackCatId = memory.lastCategoryId,
        )

        val extractedTitle = extractTitle(
            prompt = prompt,
            intent = resolvedIntent,
            categoryName = catName ?: "Expense",
        )

        val route = detectTargetRoute(tokens, resolvedIntent)
        val tutorialId = detectTutorialTopicId(tokens, resolvedIntent)

        return NluParseResult(
            rawPrompt = prompt,
            normalizedTokens = tokens,
            intent = resolvedIntent,
            confidence = confidence,
            isBanglaScript = isBanglaScript,
            isBanglish = isBanglish,
            extractedAmountMinor = amountResult.amountMinor,
            extractedCurrencyCode = amountResult.currencyCode,
            matchedCategoryId = catId,
            matchedCategoryName = catName,
            extractedTitle = extractedTitle,
            targetRoute = route,
            tutorialTopicId = tutorialId,
        )
    }

    private data class AmountCurrencyExtract(
        val amountMinor: Long?,
        val currencyCode: String,
    )

    private fun extractAmountAndCurrency(
        text: String,
        defaultCurrency: String,
    ): AmountCurrencyExtract {
        val lower = text.lowercase()
        val currency = when {
            lower.contains("৳") || lower.contains("bdt") || lower.contains("taka") || lower.contains("টাকা") || Regex("\\btk\\b").containsMatchIn(lower) -> "BDT"
            lower.contains("$") || lower.contains("usd") || lower.contains("dollar") -> "USD"
            lower.contains("€") || lower.contains("eur") -> "EUR"
            lower.contains("£") || lower.contains("gbp") -> "GBP"
            lower.contains("₹") || lower.contains("inr") || lower.contains("rupee") -> "INR"
            else -> defaultCurrency
        }

        // Avoid matching "50/30/20" budget ratio numbers as monetary spend
        val sanitized = text.replace(Regex("50\\s*/\\s*30\\s*/\\s*20"), " ")
        val match = AMOUNT_REGEX.find(sanitized) ?: return AmountCurrencyExtract(null, currency)
        val numStr = match.groupValues[1].replace(",", ".")
        val multiplierWord = match.groupValues[2].lowercase()
        val parsed = numStr.toDoubleOrNull() ?: return AmountCurrencyExtract(null, currency)
        val scaled = if (multiplierWord == "k" || multiplierWord == "thousand" || multiplierWord == "হাজার") {
            parsed * 1000.0
        } else {
            parsed
        }
        val minor = (scaled * 100.0).roundToLong().coerceAtLeast(0L)
        return AmountCurrencyExtract(if (minor > 0L) minor else null, currency)
    }

    private fun resolveCategory(
        tokens: List<String>,
        categories: List<CategoryRecord>,
        snapshot: LedgerIntelligenceSnapshot,
        targetType: TransactionType,
        fallbackCatId: String?,
    ): Pair<String?, String?> {
        val lexicon = if (targetType == TransactionType.INCOME) INCOME_CATEGORY_LEXICON else EXPENSE_CATEGORY_LEXICON
        var bestLexId: String? = null
        var bestHits = 0

        for ((catId, keywords) in lexicon) {
            val hits = tokens.count { tok ->
                keywords.any { kw ->
                    tok == kw || (kw.length >= 3 && tok.startsWith(kw)) || (kw.length >= 5 && tok.contains(kw))
                }
            }
            if (hits > bestHits) {
                bestHits = hits
                bestLexId = catId
            }
        }

        if (bestLexId != null) {
            val matchedCat = categories.firstOrNull { it.id == bestLexId && it.isActive }
            if (matchedCat != null) {
                return matchedCat.id to matchedCat.name
            }
        }

        // Fall back to the on-device Naive Bayes model trained from user's own transactions
        val nbPrediction = snapshot.predictCategory(tokens, categories, targetType)
        if (nbPrediction.learnedFromHistory || tokens.size >= 2) {
            return nbPrediction.categoryId to nbPrediction.categoryName
        }

        if (fallbackCatId != null) {
            val memCat = categories.firstOrNull { it.id == fallbackCatId && it.type == targetType }
            if (memCat != null) return memCat.id to memCat.name
        }

        val firstMatching = categories.firstOrNull { it.isActive && it.type == targetType }
        return firstMatching?.id to firstMatching?.name
    }

    private fun extractTitle(
        prompt: String,
        intent: SpendlyAiIntent,
        categoryName: String,
    ): String {
        val knownMerchants = listOf(
            "Starbucks", "Coffee", "Lunch", "Dinner", "Breakfast", "Uber", "Pathao",
            "Netflix", "Spotify", "ChatGPT", "YouTube", "iCloud", "Amazon", "Groceries",
            "Bazar", "Salary", "Freelance", "Rent", "Internet", "Wifi", "Gym",
            "কফি", "লাঞ্চ", "ডিনার", "বাজার", "বেতন", "রেন্ট", "ভাড়া",
        )
        val lower = prompt.lowercase()
        val matchedMerchant = knownMerchants.firstOrNull { lower.contains(it.lowercase()) }
        if (matchedMerchant != null) {
            return matchedMerchant.replaceFirstChar { it.uppercase() }
        }
        return when (intent) {
            SpendlyAiIntent.LOG_EXPENSE -> "$categoryName Expense"
            SpendlyAiIntent.LOG_INCOME -> "$categoryName Income"
            SpendlyAiIntent.CREATE_BUDGET -> "$categoryName Budget"
            SpendlyAiIntent.CREATE_SUBSCRIPTION -> "Monthly Subscription"
            else -> categoryName
        }
    }

    private fun detectTargetRoute(tokens: List<String>, intent: SpendlyAiIntent): String? {
        for ((keywords, route) in ROUTE_KEYWORDS) {
            if (tokens.any { tok -> keywords.contains(tok) }) {
                return route
            }
        }
        return when (intent) {
            SpendlyAiIntent.CARD_UTILIZATION -> "accounts"
            SpendlyAiIntent.SUBSCRIPTION_REVIEW -> "subscriptions"
            SpendlyAiIntent.CREATE_BUDGET -> "budgets"
            SpendlyAiIntent.CATEGORY_DIAGNOSIS -> "reports"
            else -> null
        }
    }

    private fun detectTutorialTopicId(tokens: List<String>, intent: SpendlyAiIntent): String? {
        if (intent != SpendlyAiIntent.TUTORIAL_HELP) return null
        return when {
            tokens.any { it in setOf("hero", "cashflow", "privacy", "sparkline") } -> "tutorial_home_hero"
            tokens.any { it in setOf("wallet", "card", "cards", "visa", "mastercard") } -> "tutorial_real_cards"
            tokens.any { it in setOf("pro", "membership", "subscription", "subscriptions", "difference") } -> "tutorial_subscriptions_pro"
            tokens.any { it in setOf("budget", "budgets", "alert", "alerts") } -> "tutorial_budgets_alerts"
            tokens.any { it in setOf("csv", "json", "import", "export", "activity", "backup") } -> "tutorial_ledger_csv"
            else -> "tutorial_ai_control"
        }
    }
}
