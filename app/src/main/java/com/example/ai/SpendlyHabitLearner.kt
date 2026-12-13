package com.example.ai

import androidx.compose.runtime.Immutable
import com.example.model.AccountType
import com.example.model.CategoryRecord
import com.example.model.SubscriptionStatus
import com.example.model.TransactionType
import com.example.viewmodel.SpendlyUiState
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt

@Immutable
data class CategoryInsight(
    val categoryId: String,
    val categoryName: String,
    val spentMinor: Long,
    val sharePercent: Int,
    val zScore: Double,
    val transactionCount: Int,
)

@Immutable
data class SubscriptionInsight(
    val name: String,
    val monthlyBurnBaseMinor: Long,
    val status: SubscriptionStatus,
    val cycleLabel: String,
)

@Immutable
data class CategoryPrediction(
    val categoryId: String,
    val categoryName: String,
    val confidence: Double,
    val learnedFromHistory: Boolean,
)

@Immutable
data class LedgerIntelligenceSnapshot(
    val profileName: String,
    val baseCurrencyCode: String,
    val activeAccountCount: Int,
    val transactionCount: Int,
    val monthlyTransactionCount: Int,
    val subscriptionCount: Int,
    val activeSubscriptionCount: Int,
    val dayOfMonth: Int,
    val daysInMonth: Int,
    val daysRemainingInMonth: Int,
    val netBalanceBaseMinor: Long,
    val totalAssetsBaseMinor: Long,
    val creditOutstandingBaseMinor: Long,
    val monthlyIncomeBaseMinor: Long,
    val monthlyExpenseBaseMinor: Long,
    val monthlyNetCashFlowBaseMinor: Long,
    val savingsRatePercent: Int,
    val averageDailyBurnBaseMinor: Long,
    val recent7DayEmaBurnBaseMinor: Long,
    val projectedEomSpendBaseMinor: Long,
    val projectedEomSurplusBaseMinor: Long,
    val cashRunwayDays: Int?,
    val totalCreditLimitBaseMinor: Long,
    val creditUtilizationPercent: Int,
    val highestUtilizationCardName: String?,
    val highestUtilizationCardPct: Int,
    val monthlySubBurnBaseMinor: Long,
    val yearlySubBurnBaseMinor: Long,
    val topCostlySubscription: SubscriptionInsight?,
    val needsSharePercent: Int,
    val wantsSharePercent: Int,
    val savingsSharePercent: Int,
    val categoryInsights: List<CategoryInsight>,
    val anomalousCategories: List<CategoryInsight>,
    val overallBudgetUsedPercent: Int?,
    val overallBudgetLimitBaseMinor: Long?,
    val overspentBudgetNames: List<String>,
    val nearLimitBudgetNames: List<String>,
    val learnedVocabSize: Int,
    private val tokenCategoryCounts: Map<String, Map<String, Int>>,
    private val categoryTotals: Map<String, Int>,
) {
    fun predictCategory(
        tokens: List<String>,
        categories: List<CategoryRecord>,
        targetType: TransactionType,
    ): CategoryPrediction {
        val candidates = categories.filter { it.isActive && it.type == targetType }
        if (candidates.isEmpty()) {
            val fallbackId = if (targetType == TransactionType.INCOME) "cat_salary" else "cat_dining"
            return CategoryPrediction(
                categoryId = fallbackId,
                categoryName = if (targetType == TransactionType.INCOME) "Salary" else "General",
                confidence = 0.25,
                learnedFromHistory = false,
            )
        }

        val totalPriorSamples = candidates.sumOf { categoryTotals[it.id] ?: 0 }.coerceAtLeast(1)
        val vocabSize = max(learnedVocabSize, 1)
        var bestCategory = candidates.first()
        var bestScore = Double.NEGATIVE_INFINITY
        var secondScore = Double.NEGATIVE_INFINITY
        var matchedLearnedHits = 0

        for (cat in candidates) {
            val catCount = categoryTotals[cat.id] ?: 0
            val priorProb = ln((catCount + 1.0) / (totalPriorSamples + candidates.size))
            val catTokenMap = tokenCategoryCounts[cat.id].orEmpty()
            val totalWordsInCat = catTokenMap.values.sum()

            var logLikelihood = priorProb
            var hitsForCat = 0
            val catNameTokens = cat.name.lowercase().split(Regex("[^a-z0-9\\u0980-\\u09FF]+")).filter { it.length >= 2 }

            for (tok in tokens) {
                val learnedFreq = catTokenMap[tok] ?: 0
                val nameBoost = if (catNameTokens.any { it == tok || tok.contains(it) || it.contains(tok) }) 4 else 0
                if (learnedFreq > 0) hitsForCat++
                val smoothed = (learnedFreq + nameBoost + 0.5) / (totalWordsInCat + vocabSize * 0.5)
                logLikelihood += ln(smoothed)
            }

            if (logLikelihood > bestScore) {
                secondScore = bestScore
                bestScore = logLikelihood
                bestCategory = cat
                matchedLearnedHits = hitsForCat
            } else if (logLikelihood > secondScore) {
                secondScore = logLikelihood
            }
        }

        val margin = if (secondScore.isFinite()) (bestScore - secondScore).coerceIn(0.0, 5.0) else 1.0
        val confidence = (0.45 + (margin / 5.0) * 0.50).coerceIn(0.45, 0.96)

        return CategoryPrediction(
            categoryId = bestCategory.id,
            categoryName = bestCategory.name,
            confidence = confidence,
            learnedFromHistory = matchedLearnedHits > 0,
        )
    }
}

object SpendlyHabitLearner {

    private val NEEDS_CATEGORY_IDS = setOf(
        "cat_groceries",
        "cat_housing",
        "cat_utilities",
        "cat_health",
        "cat_transport",
    )

    private val WANTS_CATEGORY_IDS = setOf(
        "cat_dining",
        "cat_shopping",
        "cat_travel",
    )

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "from", "this", "that", "today", "yesterday",
        "just", "paid", "spent", "bill", "payment", "expense", "income", "taka", "usd", "bdt",
    )

    fun analyze(
        uiState: SpendlyUiState,
        nowMillis: Long = System.currentTimeMillis(),
    ): LedgerIntelligenceSnapshot {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(28)
        val daysRemaining = (daysInMonth - dayOfMonth).coerceAtLeast(0)

        // 1. Train online Naive Bayes model from user's entire historical transaction corpus
        val tokenCategoryCounts = mutableMapOf<String, MutableMap<String, Int>>()
        val categoryTotals = mutableMapOf<String, Int>()
        val vocabulary = HashSet<String>()

        for (tx in uiState.transactions) {
            val catId = tx.categoryId ?: continue
            val textBlob = "${tx.description} ${tx.merchant} ${tx.notes}"
            val tokens = extractTrainingTokens(textBlob)
            if (tokens.isEmpty()) continue
            categoryTotals[catId] = (categoryTotals[catId] ?: 0) + 1
            val wordMap = tokenCategoryCounts.getOrPut(catId) { mutableMapOf() }
            for (tok in tokens) {
                wordMap[tok] = (wordMap[tok] ?: 0) + 1
                vocabulary.add(tok)
            }
        }

        // 2. Category Spend Breakdown + Statistical Z-Score Anomaly Detection
        val catSpendMap = mutableMapOf<String, Long>()
        val catTxCountMap = mutableMapOf<String, Int>()
        var needsMinor = 0L
        var wantsMinor = 0L

        for (tx in uiState.monthlyTransactions) {
            if (tx.type != TransactionType.EXPENSE) continue
            val baseAmt = uiState.convertToBase(tx.amountMinor, tx.currencyCode) ?: tx.amountMinor
            val catId = tx.categoryId ?: "cat_other_expense"
            catSpendMap[catId] = (catSpendMap[catId] ?: 0L) + baseAmt
            catTxCountMap[catId] = (catTxCountMap[catId] ?: 0) + 1

            when {
                catId in NEEDS_CATEGORY_IDS -> needsMinor += baseAmt
                catId in WANTS_CATEGORY_IDS -> wantsMinor += baseAmt
                else -> wantsMinor += baseAmt
            }
        }

        val totalMonthlyExpense = uiState.monthlyExpensesBaseMinor
        val categoryValues = catSpendMap.values.map { it.toDouble() }
        val meanSpend = if (categoryValues.isNotEmpty()) categoryValues.average() else 0.0
        val stdDevSpend = if (categoryValues.size >= 2) {
            val variance = categoryValues.sumOf { (it - meanSpend) * (it - meanSpend) } / categoryValues.size
            sqrt(variance)
        } else {
            0.0
        }

        val categoryInsights = catSpendMap.entries
            .sortedByDescending { it.value }
            .map { (catId, spent) ->
                val catName = uiState.categoryById(catId)?.name ?: catId.removePrefix("cat_").replaceFirstChar { it.uppercase() }
                val share = if (totalMonthlyExpense > 0L) ((spent * 100.0) / totalMonthlyExpense).roundToInt() else 0
                val zScore = if (stdDevSpend > 1.0) (spent.toDouble() - meanSpend) / stdDevSpend else 0.0
                CategoryInsight(
                    categoryId = catId,
                    categoryName = catName,
                    spentMinor = spent,
                    sharePercent = share,
                    zScore = zScore,
                    transactionCount = catTxCountMap[catId] ?: 0,
                )
            }

        val anomalousCategories = categoryInsights.filter { it.zScore >= 0.85 || it.sharePercent >= 42 }

        // 3. Burn Rate, 7-day EMA, End-of-Month Forecast & Cash Runway
        val avgDailyBurn = if (totalMonthlyExpense > 0L) {
            (totalMonthlyExpense.toDouble() / dayOfMonth.toDouble()).roundToLong()
        } else {
            0L
        }

        val emaDailyBurn = computeRecent7DayEmaBurn(uiState, nowMillis)
        val blendedDailyBurn = when {
            emaDailyBurn > 0L && avgDailyBurn > 0L -> ((emaDailyBurn * 0.6) + (avgDailyBurn * 0.4)).roundToLong()
            emaDailyBurn > 0L -> emaDailyBurn
            else -> avgDailyBurn
        }

        val projectedEomSpend = totalMonthlyExpense + (blendedDailyBurn * daysRemaining)
        val projectedEomSurplus = uiState.monthlyIncomeBaseMinor - projectedEomSpend

        val runwayDays = if (blendedDailyBurn > 0L && uiState.totalAssetsBaseMinor > 0L) {
            (uiState.totalAssetsBaseMinor / blendedDailyBurn).toInt().coerceAtLeast(1)
        } else {
            null
        }

        // 4. Savings Rate & 50/30/20 Breakdown
        val income = uiState.monthlyIncomeBaseMinor
        val netFlow = uiState.monthlyNetCashFlowBaseMinor
        val savingsRate = if (income > 0L) ((netFlow * 100.0) / income).roundToInt() else 0

        val allocationDenominator = (needsMinor + wantsMinor + max(0L, netFlow)).coerceAtLeast(1L)
        val needsPct = ((needsMinor * 100.0) / allocationDenominator).roundToInt()
        val wantsPct = ((wantsMinor * 100.0) / allocationDenominator).roundToInt()
        val savingsPct = (100 - needsPct - wantsPct).coerceAtLeast(0)

        // 5. Credit Card Utilization Analysis
        var totalLimitBase = 0L
        var totalUsedCreditBase = 0L
        var highestCardName: String? = null
        var highestCardPct = 0

        for (summary in uiState.accountSummaries) {
            val acc = summary.account
            if (acc.type == AccountType.CREDIT_CARD && !acc.isArchived) {
                val limit = acc.creditLimitMinor ?: 0L
                val limitBase = if (limit > 0L) uiState.convertToBase(limit, acc.currencyCode) ?: limit else 0L
                val usedBase = (summary.convertedBaseMinor ?: summary.calculatedBalanceMinor).coerceAtLeast(0L)
                if (limitBase > 0L) {
                    totalLimitBase += limitBase
                    totalUsedCreditBase += usedBase
                    val pct = ((usedBase * 100.0) / limitBase).roundToInt()
                    if (pct >= highestCardPct) {
                        highestCardPct = pct
                        highestCardName = acc.name
                    }
                }
            }
        }
        val overallCreditUtilPct = if (totalLimitBase > 0L) {
            ((totalUsedCreditBase * 100.0) / totalLimitBase).roundToInt()
        } else {
            0
        }

        // 6. Subscription Drag Analysis
        val subInsights = uiState.subscriptions.map { sub ->
            val converted = uiState.convertToBase(sub.amountMinor, sub.currencyCode) ?: sub.amountMinor
            val monthlyEq = (converted * sub.billingCycle.monthlyMultiplier).roundToLong()
            SubscriptionInsight(
                name = sub.name,
                monthlyBurnBaseMinor = monthlyEq,
                status = sub.status,
                cycleLabel = sub.billingCycle.label,
            )
        }.sortedByDescending { it.monthlyBurnBaseMinor }

        val topActiveSub = subInsights.firstOrNull { it.status == SubscriptionStatus.ACTIVE }
            ?: subInsights.firstOrNull()

        // 7. Budget Pressure Check
        val overallBudget = uiState.overallBudgetSummary
        val overallBudgetPct = overallBudget?.let { (it.progress * 100f).roundToInt() }
        val overallBudgetLimitBase = overallBudget?.let {
            uiState.convertToBase(it.budget.limitMinor, it.budget.currencyCode) ?: it.budget.limitMinor
        }

        val allBudgets = listOfNotNull(overallBudget) + uiState.categoryBudgetSummaries
        val overspentNames = allBudgets.filter { it.isOverspent }.map { it.category?.name ?: it.budget.name }
        val nearLimitNames = allBudgets.filter { it.isNearLimit }.map { it.category?.name ?: it.budget.name }

        return LedgerIntelligenceSnapshot(
            profileName = uiState.profileName,
            baseCurrencyCode = uiState.defaultCurrencyCode,
            activeAccountCount = uiState.activeAccounts.size,
            transactionCount = uiState.transactions.size,
            monthlyTransactionCount = uiState.monthlyTransactions.size,
            subscriptionCount = uiState.subscriptions.size,
            activeSubscriptionCount = uiState.subscriptions.count { it.status == SubscriptionStatus.ACTIVE },
            dayOfMonth = dayOfMonth,
            daysInMonth = daysInMonth,
            daysRemainingInMonth = daysRemaining,
            netBalanceBaseMinor = uiState.totalNetBalanceBaseMinor,
            totalAssetsBaseMinor = uiState.totalAssetsBaseMinor,
            creditOutstandingBaseMinor = uiState.totalCreditOutstandingBaseMinor,
            monthlyIncomeBaseMinor = income,
            monthlyExpenseBaseMinor = totalMonthlyExpense,
            monthlyNetCashFlowBaseMinor = netFlow,
            savingsRatePercent = savingsRate,
            averageDailyBurnBaseMinor = avgDailyBurn,
            recent7DayEmaBurnBaseMinor = blendedDailyBurn,
            projectedEomSpendBaseMinor = projectedEomSpend,
            projectedEomSurplusBaseMinor = projectedEomSurplus,
            cashRunwayDays = runwayDays,
            totalCreditLimitBaseMinor = totalLimitBase,
            creditUtilizationPercent = overallCreditUtilPct,
            highestUtilizationCardName = highestCardName,
            highestUtilizationCardPct = highestCardPct,
            monthlySubBurnBaseMinor = uiState.monthlySubscriptionBurnBaseMinor,
            yearlySubBurnBaseMinor = uiState.yearlySubscriptionBurnBaseMinor,
            topCostlySubscription = topActiveSub,
            needsSharePercent = needsPct,
            wantsSharePercent = wantsPct,
            savingsSharePercent = savingsPct,
            categoryInsights = categoryInsights,
            anomalousCategories = anomalousCategories,
            overallBudgetUsedPercent = overallBudgetPct,
            overallBudgetLimitBaseMinor = overallBudgetLimitBase,
            overspentBudgetNames = overspentNames,
            nearLimitBudgetNames = nearLimitNames,
            learnedVocabSize = vocabulary.size,
            tokenCategoryCounts = tokenCategoryCounts,
            categoryTotals = categoryTotals,
        )
    }

    private fun computeRecent7DayEmaBurn(
        uiState: SpendlyUiState,
        nowMillis: Long,
    ): Long {
        val dayMs = 86_400_000L
        val dailyTotals = LongArray(7)
        for (tx in uiState.transactions) {
            if (tx.type != TransactionType.EXPENSE) continue
            val daysAgo = ((nowMillis - tx.dateMillis) / dayMs).toInt()
            if (daysAgo in 0..6) {
                val base = uiState.convertToBase(tx.amountMinor, tx.currencyCode) ?: tx.amountMinor
                val idx = 6 - daysAgo // 0 = 6 days ago, 6 = today
                dailyTotals[idx] += base
            }
        }
        val activeDays = dailyTotals.count { it > 0L }
        if (activeDays == 0) return 0L
        val alpha = 0.35
        var ema = dailyTotals[0].toDouble()
        for (i in 1..6) {
            ema = alpha * dailyTotals[i].toDouble() + (1.0 - alpha) * ema
        }
        return ema.roundToLong().coerceAtLeast(0L)
    }

    private fun extractTrainingTokens(text: String): List<String> {
        val normalized = normalizeBengaliDigits(text.lowercase())
        return normalized.split(Regex("[^a-z0-9\\u0980-\\u09FF]+"))
            .filter { it.length >= 2 && it !in STOP_WORDS }
    }

    fun normalizeBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '\u09E6'..'\u09EF' -> sb.append(('0'.code + (ch.code - '\u09E6'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
