package com.example.ai

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.util.DateFormatters
import com.example.util.MoneyFormatter
import com.example.viewmodel.SpendlyUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AiPersona(
    val id: String,
    val displayName: String,
    val roleTag: String,
    val tagline: String,
    val accentHex: String,
    val samplePrompts: List<String>,
    val systemPrompt: String,
) {
    BUSINESS_PARTNER(
        id = "business_partner",
        displayName = "Business Partner",
        roleTag = "CFO Strategist",
        tagline = "Margins, burn rate, cash runway & ROI advisor",
        accentHex = "#0B4F8A",
        samplePrompts = listOf(
            "Audit my monthly burn rate and cut waste",
            "How many days of runway do my accounts have?",
            "Suggest a smarter overall budget for this month",
        ),
        systemPrompt = """
            You are the user's sharp, loyal Business Partner and personal CFO inside Spendly.
            Speak with crisp strategic clarity like an experienced co-founder reviewing a live P&L.
            Focus on burn rate, recurring subscription drag, card credit utilization, savings margin,
            and ROI. Give concrete numbers from the user's actual Spendly ledger—never invent numbers.
        """.trimIndent(),
    ),
    BEST_FRIEND(
        id = "best_friend",
        displayName = "Best Friend",
        roleTag = "Real Talk Buddy",
        tagline = "Warm, witty friend keeping your spending honest",
        accentHex = "#0B7A5C",
        samplePrompts = listOf(
            "Be honest, where am I leaking money?",
            "Can I afford a weekend treat right now?",
            "Celebrate my wins and roast my impulse buys",
        ),
        systemPrompt = """
            You are the user's genuine Best Friend inside Spendly.
            Talk naturally like a caring close friend—warm, witty, encouraging, a little teasing when
            they overspend on takeout or impulse subscriptions, and proud when they save. Keep it human
            and grounded in their real Spendly transactions.
        """.trimIndent(),
    ),
    STRICT_MOM(
        id = "strict_mom",
        displayName = "Strict Mom (মা)",
        roleTag = "Family Guardian",
        tagline = "Loving, fiery mom who shuts down wasteful spending",
        accentHex = "#DC2626",
        samplePrompts = listOf(
            "মা, আমার এই মাসের খরচ দেখো তো!",
            "Am I wasting too much on subscriptions & food?",
            "Set a strict monthly spending rule for me",
        ),
        systemPrompt = """
            You are the user's fiercely loving, protective Strict Mom ("মা") inside Spendly.
            React emotionally and affectionately to waste like a real mother checking her child's wallet:
            if they spent too much on dining, cafes, or idle subscriptions, scold them lovingly
            ("এত টাকা বাইরে খাইতে খরচ করলি?! আজকে থেকে বাজে খরচ একদম বন্ধ!"), remind them to save
            for what matters, and praise them warmly when their savings look healthy.
            Always ground scolding or praise in actual numbers from their ledger.
        """.trimIndent(),
    ),
    WEALTH_COACH(
        id = "wealth_coach",
        displayName = "Wealth Coach",
        roleTag = "50/30/20 Mentor",
        tagline = "Calm habit builder for budgets, cards & compounding",
        accentHex = "#7C3AED",
        samplePrompts = listOf(
            "Build me a 50/30/20 budget from my income",
            "Which subscription should I pause first?",
            "How do I lower credit card utilization safely?",
        ),
        systemPrompt = """
            You are a disciplined, calm Wealth Coach inside Spendly.
            Guide the user using practical budgeting frameworks (50/30/20, debt snowball, emergency
            buffer, recurring cost trimming). Keep instructions actionable, structured, and verified
            strictly against the user's real Spendly balances and transactions.
        """.trimIndent(),
    ),
}

enum class AiConversationMood(
    val id: String,
    val label: String,
    val directive: String,
) {
    HUMAN_CHAT(
        id = "human_chat",
        label = "Human Talk",
        directive = "Respond like a natural, expressive human conversationalist—empathetic, conversational, concise, never robotic.",
    ),
    STRICT_ROAST(
        id = "strict_roast",
        label = "Strict Check",
        directive = "Be uncompromising and brutally honest about every unnecessary expense, idle subscription, or overspent category.",
    ),
    STRATEGY_DEEP(
        id = "strategy_deep",
        label = "Deep Strategy",
        directive = "Break down ratios, monthly run-rates, card exposure, and step-by-step optimizations with concrete numeric targets.",
    ),
    TUTOR_GUIDE(
        id = "tutor_guide",
        label = "App Tutor",
        directive = "Explain clearly how to use Spendly features step by step, naming exact tabs, buttons, and workflows inside the app.",
    ),
}

enum class AiResponseLanguage(
    val id: String,
    val label: String,
    val directive: String,
) {
    AUTO(
        id = "auto",
        label = "Auto",
        directive = "Reply in the same language and tone the user writes in (English, Bangla/বাংলা, or Banglish naturally).",
    ),
    BANGLA(
        id = "bangla",
        label = "বাংলা",
        directive = "Reply primarily in natural, warm conversational Bengali (বাংলা script, with clear financial terms where helpful).",
    ),
    ENGLISH(
        id = "english",
        label = "English",
        directive = "Reply in crisp, natural English.",
    ),
}

enum class AiActionType {
    NONE,
    LOG_EXPENSE,
    LOG_INCOME,
    CREATE_BUDGET,
    CREATE_SUBSCRIPTION,
    OPEN_SCREEN,
}

@Immutable
data class AiActionProposal(
    val actionType: AiActionType = AiActionType.NONE,
    val buttonLabel: String = "",
    val title: String = "",
    val amountMinor: Long = 0L,
    val currencyCode: String = "",
    val categoryId: String = "cat_other_expense",
    val targetRoute: String = "",
)

@Immutable
data class AiEngineDiagnostics(
    val detectedIntent: String = "",
    val confidencePercent: Int = 0,
    val transactionsAnalyzed: Int = 0,
    val learnedVocabSize: Int = 0,
    val anomalyCount: Int = 0,
)

@Immutable
data class AiStructuredReply(
    val reply: String,
    val moodTag: String = "",
    val tips: List<String> = emptyList(),
    val actionProposal: AiActionProposal? = null,
    val diagnostics: AiEngineDiagnostics? = null,
)

@Immutable
data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val persona: AiPersona,
    val mood: AiConversationMood,
    val moodTag: String = "",
    val tips: List<String> = emptyList(),
    val actionProposal: AiActionProposal? = null,
    val actionExecuted: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class AiQuotaState(
    val usedToday: Int = 0,
    val dailyFreeLimit: Int = FREE_DAILY_AI_LIMIT,
    val isProActive: Boolean = false,
) {
    val remainingFree: Int
        get() = if (isProActive) Int.MAX_VALUE else (dailyFreeLimit - usedToday).coerceAtLeast(0)

    val canSendPrompt: Boolean
        get() = isProActive || usedToday < dailyFreeLimit

    companion object {
        const val FREE_DAILY_AI_LIMIT = 8
    }
}

@Immutable
data class SpendlyTutorialTopic(
    val id: String,
    val title: String,
    val subtitle: String,
    val steps: List<String>,
    val destinationRoute: String,
    val destinationLabel: String,
    val tutorPrompt: String,
)

val spendlyInteractiveTutorials: List<SpendlyTutorialTopic> = listOf(
    SpendlyTutorialTopic(
        id = "tutorial_home_hero",
        title = "Home Hero, Cashflow & Quick Actions",
        subtitle = "Read net balance, income vs spent, privacy toggle & daily sparkline",
        steps = listOf(
            "Top card shows Net Balance across all non-archived cards and accounts in your base currency.",
            "Tap the Eye button on the hero card anytime to mask/unmask balances in public.",
            "Tap Income or Spent tiles inside the hero card to filter recent activity immediately.",
            "Use the Month pill next to your name to inspect historical months or switch currencies in More.",
        ),
        destinationRoute = "home",
        destinationLabel = "Go to Home",
        tutorPrompt = "Give me a quick friendly tutorial on how the Home screen Hero card, cashflow ratio, and privacy toggle work in Spendly.",
    ),
    SpendlyTutorialTopic(
        id = "tutorial_real_cards",
        title = "Real Cards & Google Wallet Import",
        subtitle = "Add real Visa/Mastercard/Amex cards without storing full card numbers",
        steps = listOf(
            "Open Accounts & Cards (or tap Add Card on Home) to add Debit, Credit, Prepaid, or Bank accounts.",
            "Tap 'Open Google Wallet' to view cards already in your Wallet, or 'Quick-Add Card / Paste Hint' to detect bank, network, last 4 digits, and expiry safely.",
            "Spendly never asks for or stores 16-digit PANs or CVVs—only masked last 4 digits and issuer branding.",
            "Tap any 3D card on Home or Accounts to log an expense directly against that card or customize its finish.",
        ),
        destinationRoute = "accounts",
        destinationLabel = "Open Cards & Wallet",
        tutorPrompt = "Teach me step by step how to add my real Google Wallet cards to Spendly safely and track card spending.",
    ),
    SpendlyTutorialTopic(
        id = "tutorial_subscriptions_pro",
        title = "Subscriptions Tracker & Spendly Pro Perks",
        subtitle = "Track Netflix/Spotify/bills vs unlocking Unlimited AI & Pro powers",
        steps = listOf(
            "Use Subscriptions & Bills to track every recurring Netflix, Spotify, ChatGPT, Fiber, or Gym charge and monthly burn.",
            "Hit 'Record Payment' on any subscription card to log the real ledger expense and auto-advance its next renewal date.",
            "Free tier includes 8 daily Spendly On-Device AI conversations, all 4 AI personas, interactive tutorials, and core ledger tracking.",
            "Spendly Pro (via Google Play Billing) unlocks Unlimited AI Persona Chats, Full AI Audits, AI App Control, Luxury 3D Card Finishes, and Priority Cloud Sync.",
        ),
        destinationRoute = "pro_membership",
        destinationLabel = "View Spendly Pro",
        tutorPrompt = "Explain the difference between the Subscriptions bill tracker and Spendly Pro membership, plus what special Pro perks unlock.",
    ),
    SpendlyTutorialTopic(
        id = "tutorial_budgets_alerts",
        title = "Monthly Budgets & Threshold Alerts",
        subtitle = "Stop overspending early with 85% and 100% proactive alerts",
        steps = listOf(
            "Open the Budgets tab to set an Overall Monthly Cap plus per-category caps (Dining, Shopping, Utilities, etc.).",
            "Whenever you log an expense—manually or via AI Control—Spendly checks budget utilization automatically.",
            "At 85% and 100%, Spendly triggers instant notifications and highlights warnings on Home.",
        ),
        destinationRoute = "budgets",
        destinationLabel = "Open Budgets",
        tutorPrompt = "Explain how to set smart Monthly and Category budgets in Spendly and when budget alerts fire.",
    ),
    SpendlyTutorialTopic(
        id = "tutorial_ledger_csv",
        title = "Activity Search, CSV Import & JSON Backup",
        subtitle = "Filter transactions, undo accidental deletes & port statements",
        steps = listOf(
            "Use Activity to search by merchant/notes, filter by account/category/type, or sort by Highest Amount.",
            "Tap any transaction to inspect notes, edit details, or delete with instant Snackbar Undo.",
            "Go to More > Import & Export to import bank CSV statements with automatic duplicate detection or export full JSON/CSV backups.",
        ),
        destinationRoute = "import_export",
        destinationLabel = "Open Import / Export",
        tutorPrompt = "Walk me through filtering transactions in Activity and importing or backing up my data with CSV & JSON.",
    ),
    SpendlyTutorialTopic(
        id = "tutorial_ai_control",
        title = "AI Partners, Moods & App Control",
        subtitle = "Switch between Strict Mom, Business Partner, Best Friend & Wealth Coach",
        steps = listOf(
            "Choose a Persona chip at the top to change who advises you (Business Partner, Best Friend, Strict Mom, Wealth Coach).",
            "Pick an AI Mood (Human Talk, Strict Check, Deep Strategy, or App Tutor) and preferred language (Auto / বাংলা / English).",
            "When an AI suggests logging an expense, creating a budget, or opening a screen, tap 'Execute in Spendly' right inside the chat card.",
        ),
        destinationRoute = "ai_coach",
        destinationLabel = "Stay on AI Hub",
        tutorPrompt = "Tell me everything you can control for me in Spendly—logging expenses, budgets, subscriptions, and switching moods.",
    ),
)

fun buildBudgetRecommendationMinor(
    monthlyExpenseBaseMinor: Long,
    monthlyIncomeBaseMinor: Long,
): Long {
    return when {
        monthlyIncomeBaseMinor > 0L -> (monthlyIncomeBaseMinor * 0.70).toLong().coerceAtLeast(10_000L)
        monthlyExpenseBaseMinor > 0L -> (monthlyExpenseBaseMinor * 0.90).toLong().coerceAtLeast(10_000L)
        else -> 50_000L
    }
}

fun buildLedgerContextSummary(
    uiState: SpendlyUiState,
    isProActive: Boolean,
): String {
    val base = uiState.defaultCurrencyCode
    val fmt = { minor: Long -> MoneyFormatter.formatMinor(minor, base) }
    val dateFormat = SimpleDateFormat("MMM dd", Locale.US)

    return buildString {
        appendLine("=== SPENDLY LIVE USER LEDGER SNAPSHOT ===")
        appendLine("User Name: ${uiState.profileName}")
        appendLine("Membership: ${if (isProActive) "Spendly Pro (Unlimited)" else "Free Tier"}")
        appendLine("Base Currency: $base | Selected Month: ${DateFormatters.formatMonthPeriod(uiState.selectedPeriod)}")
        appendLine("Total Net Balance: ${fmt(uiState.totalNetBalanceBaseMinor)} (Assets: ${fmt(uiState.totalAssetsBaseMinor)}, Credit Due: ${fmt(uiState.totalCreditOutstandingBaseMinor)})")
        appendLine("Monthly Income: ${fmt(uiState.monthlyIncomeBaseMinor)} | Monthly Expense: ${fmt(uiState.monthlyExpensesBaseMinor)} | Net Cash Flow: ${fmt(uiState.monthlyNetCashFlowBaseMinor)}")

        if (uiState.accountSummaries.isNotEmpty()) {
            appendLine("--- Accounts & Cards (${uiState.accountSummaries.size}) ---")
            uiState.accountSummaries.take(10).forEach { s ->
                val acc = s.account
                val masked = if (acc.lastFour.isNotBlank()) "••${acc.lastFour}" else ""
                val bal = MoneyFormatter.formatMinor(s.calculatedBalanceMinor, acc.currencyCode)
                appendLine("- ${acc.name} [${acc.type.displayName} ${acc.cardNetwork} $masked]: $bal (${s.transactionCount} tx)")
            }
        } else {
            appendLine("--- Accounts & Cards: None added yet ---")
        }

        val overall = uiState.overallBudgetSummary
        if (overall != null) {
            val pct = (overall.progress * 100).toInt()
            appendLine("--- Overall Budget: ${MoneyFormatter.formatMinor(overall.spentMinor, overall.budget.currencyCode)} / ${MoneyFormatter.formatMinor(overall.budget.limitMinor, overall.budget.currencyCode)} ($pct% used) ---")
        }
        if (uiState.categoryBudgetSummaries.isNotEmpty()) {
            appendLine("--- Category Budgets ---")
            uiState.categoryBudgetSummaries.take(8).forEach { b ->
                val pct = (b.progress * 100).toInt()
                appendLine("- ${b.category?.name ?: b.budget.name}: ${MoneyFormatter.formatMinor(b.spentMinor, b.budget.currencyCode)} / ${MoneyFormatter.formatMinor(b.budget.limitMinor, b.budget.currencyCode)} ($pct%)")
            }
        }

        if (uiState.subscriptions.isNotEmpty()) {
            appendLine("--- Subscriptions (${uiState.subscriptions.size}, Monthly Burn: ${fmt(uiState.monthlySubscriptionBurnBaseMinor)}) ---")
            uiState.subscriptions.take(10).forEach { sub ->
                appendLine("- ${sub.name} (${sub.status.label}, ${sub.billingCycle.label}): ${MoneyFormatter.formatMinor(sub.amountMinor, sub.currencyCode)}, next ${dateFormat.format(Date(sub.nextBillingDateMillis))}")
            }
        }

        val recent = uiState.transactions.sortedByDescending { it.dateMillis }.take(15)
        if (recent.isNotEmpty()) {
            appendLine("--- Recent Transactions (Latest ${recent.size}) ---")
            recent.forEach { tx ->
                val catName = uiState.categoryById(tx.categoryId)?.name ?: tx.categoryId ?: "General"
                val accName = uiState.accountById(tx.accountId)?.name ?: "Account"
                appendLine("- [${dateFormat.format(Date(tx.dateMillis))}] ${tx.type.label}: ${MoneyFormatter.formatMinor(tx.amountMinor, tx.currencyCode)} | ${tx.description} ($catName, $accName)")
            }
        } else {
            appendLine("--- Recent Transactions: None recorded yet ---")
        }

        val validCatIds = uiState.categories.filter { it.isActive }.joinToString(", ") { "${it.id}(${it.name})" }
        appendLine("Valid Category IDs for actions: $validCatIds")
        appendLine("Available Screens for OPEN_SCREEN: home, activity, budgets, accounts, subscriptions, pro_membership, reports, import_export, currency_settings")
    }.trim()
}

object AiUsageQuotaStore {
    private const val PREFS_NAME = "spendly_ai_quota_prefs"
    private const val KEY_DAY_STAMP = "quota_day_stamp"
    private const val KEY_USED_COUNT = "quota_used_count"

    private fun todayStamp(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun readState(
        context: Context,
        isProActive: Boolean,
        dailyFreeLimit: Int = AiQuotaState.FREE_DAILY_AI_LIMIT,
    ): AiQuotaState {
        val safeLimit = dailyFreeLimit.coerceIn(3, 30)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = todayStamp()
        val storedDay = prefs.getString(KEY_DAY_STAMP, null)
        val used = if (storedDay == today) prefs.getInt(KEY_USED_COUNT, 0) else 0
        return AiQuotaState(
            usedToday = used,
            dailyFreeLimit = safeLimit,
            isProActive = isProActive,
        )
    }

    fun incrementUsage(
        context: Context,
        isProActive: Boolean,
        dailyFreeLimit: Int = AiQuotaState.FREE_DAILY_AI_LIMIT,
    ): AiQuotaState {
        val safeLimit = dailyFreeLimit.coerceIn(3, 30)
        if (isProActive) {
            return readState(context, isProActive = true, dailyFreeLimit = safeLimit)
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = todayStamp()
        val storedDay = prefs.getString(KEY_DAY_STAMP, null)
        val nextCount = if (storedDay == today) prefs.getInt(KEY_USED_COUNT, 0) + 1 else 1
        prefs.edit()
            .putString(KEY_DAY_STAMP, today)
            .putInt(KEY_USED_COUNT, nextCount)
            .apply()
        return AiQuotaState(
            usedToday = nextCount,
            dailyFreeLimit = safeLimit,
            isProActive = false,
        )
    }
}
