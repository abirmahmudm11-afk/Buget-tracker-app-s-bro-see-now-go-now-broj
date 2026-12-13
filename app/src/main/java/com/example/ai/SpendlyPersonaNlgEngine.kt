package com.example.ai

import com.example.util.MoneyFormatter
import com.example.viewmodel.SpendlyUiState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object SpendlyPersonaNlgEngine {

    data class GenerationOutput(
        val structuredReply: AiStructuredReply,
        val updatedMemory: AiConversationMemory,
    )

    fun generateReply(
        prompt: String,
        uiState: SpendlyUiState,
        persona: AiPersona,
        mood: AiConversationMood,
        language: AiResponseLanguage,
        memory: AiConversationMemory,
        snapshot: LedgerIntelligenceSnapshot = SpendlyHabitLearner.analyze(uiState),
    ): GenerationOutput {
        val nlu = SpendlyNluEngine.parse(
            prompt = prompt,
            uiState = uiState,
            snapshot = snapshot,
            memory = memory,
        )

        val useBangla = when (language) {
            AiResponseLanguage.BANGLA -> true
            AiResponseLanguage.ENGLISH -> false
            AiResponseLanguage.AUTO -> nlu.isBanglaScript || (nlu.isBanglish && persona == AiPersona.STRICT_MOM)
        }

        val replyText = composePrimaryReply(
            nlu = nlu,
            snap = snapshot,
            persona = persona,
            mood = mood,
            useBangla = useBangla,
        )

        val moodTag = composeMoodTag(persona, mood, nlu.intent, snapshot, useBangla)
        val tips = composeTips(nlu, snapshot, persona, mood, useBangla)
        val proposal = buildActionProposal(nlu, snapshot, uiState, useBangla)

        val diagnostics = AiEngineDiagnostics(
            detectedIntent = nlu.intent.label,
            confidencePercent = (nlu.confidence * 100).toInt(),
            transactionsAnalyzed = snapshot.transactionCount,
            learnedVocabSize = snapshot.learnedVocabSize,
            anomalyCount = snapshot.anomalousCategories.size,
        )

        val nextMemory = AiConversationMemory(
            lastIntent = nlu.intent,
            lastCategoryId = nlu.matchedCategoryId ?: memory.lastCategoryId,
            lastAmountMinor = nlu.extractedAmountMinor ?: memory.lastAmountMinor,
            lastTopicRoute = nlu.targetRoute ?: memory.lastTopicRoute,
            turnCount = memory.turnCount + 1,
        )

        return GenerationOutput(
            structuredReply = AiStructuredReply(
                reply = replyText,
                moodTag = moodTag,
                tips = tips,
                actionProposal = proposal,
                diagnostics = diagnostics,
            ),
            updatedMemory = nextMemory,
        )
    }

    fun generateFullAudit(
        uiState: SpendlyUiState,
        persona: AiPersona,
        mood: AiConversationMood,
        language: AiResponseLanguage,
    ): AiStructuredReply {
        val snapshot = SpendlyHabitLearner.analyze(uiState)
        val syntheticPrompt = when (language) {
            AiResponseLanguage.BANGLA -> "আমার পুরো মাসের খরচ, বাজেট, কার্ড ও সাবস্ক্রিপশন অডিট করো"
            else -> "Audit my complete monthly burn rate, cash runway, card utilization, and subscriptions"
        }
        val nlu = NluParseResult(
            rawPrompt = syntheticPrompt,
            normalizedTokens = listOf("audit", "burn", "runway", "card", "subscription"),
            intent = SpendlyAiIntent.AUDIT_BURN,
            confidence = 0.96,
            isBanglaScript = language == AiResponseLanguage.BANGLA,
            isBanglish = false,
            extractedAmountMinor = null,
            extractedCurrencyCode = snapshot.baseCurrencyCode,
            matchedCategoryId = snapshot.categoryInsights.firstOrNull()?.categoryId,
            matchedCategoryName = snapshot.categoryInsights.firstOrNull()?.categoryName,
            extractedTitle = "Monthly Cap",
            targetRoute = null,
            tutorialTopicId = null,
        )

        val useBangla = language == AiResponseLanguage.BANGLA
        val reply = composeAuditSummary(snapshot, persona, mood, useBangla)
        val moodTag = composeMoodTag(persona, mood, SpendlyAiIntent.AUDIT_BURN, snapshot, useBangla)
        val tips = composeTips(nlu, snapshot, persona, mood, useBangla)
        val proposal = buildActionProposal(nlu, snapshot, uiState, useBangla)

        return AiStructuredReply(
            reply = reply,
            moodTag = moodTag,
            tips = tips,
            actionProposal = proposal,
            diagnostics = AiEngineDiagnostics(
                detectedIntent = "Full Ledger Audit",
                confidencePercent = 98,
                transactionsAnalyzed = snapshot.transactionCount,
                learnedVocabSize = snapshot.learnedVocabSize,
                anomalyCount = snapshot.anomalousCategories.size,
            ),
        )
    }

    private fun fmt(minor: Long, code: String): String = MoneyFormatter.formatMinor(minor, code)

    private fun composePrimaryReply(
        nlu: NluParseResult,
        snap: LedgerIntelligenceSnapshot,
        persona: AiPersona,
        mood: AiConversationMood,
        useBangla: Boolean,
    ): String {
        val base = snap.baseCurrencyCode
        val name = snap.profileName.substringBefore(" ").ifBlank { "Friend" }
        val topCat = snap.categoryInsights.firstOrNull()
        val netText = fmt(snap.netBalanceBaseMinor, base)
        val expText = fmt(snap.monthlyExpenseBaseMinor, base)
        val incText = fmt(snap.monthlyIncomeBaseMinor, base)
        val flowText = fmt(abs(snap.monthlyNetCashFlowBaseMinor), base)
        val burnText = fmt(snap.recent7DayEmaBurnBaseMinor, base)

        return when (nlu.intent) {
            SpendlyAiIntent.LOG_EXPENSE -> {
                val amt = nlu.extractedAmountMinor
                if (amt != null) {
                    val amtFmt = fmt(amt, nlu.extractedCurrencyCode)
                    val catName = nlu.matchedCategoryName ?: "General"
                    if (useBangla) {
                        when (persona) {
                            AiPersona.STRICT_MOM -> "এই যে শোনো $name—$catName খাতে $amtFmt খরচ করে ফেললি?! মাসে অলরেডি $expText বেরিয়ে গেছে। নিচের বাটনে চাপ দিলে এখনি হিসাবে তুলে দিচ্ছি, কিন্তু এরপর থেকে একটু সামলে চলবি।"
                            AiPersona.BUSINESS_PARTNER -> "নোটেড $name: $catName খাতে $amtFmt খরচ ডিটেক্ট হয়েছে। তোমার ডেইলি বার্ন এখন $burnText/দিন। এক ট্যাপে লেজারে সেভ করে নাও।"
                            AiPersona.BEST_FRIEND -> "ওকে দোস্ত, $catName-এ $amtFmt খরচের হিসাব রেডি! এ মাসে মোট খরচ $expText। নিচের বাটন চাপলেই লগ হয়ে যাবে।"
                            AiPersona.WEALTH_COACH -> "$catName ক্যাটাগরিতে $amtFmt রেকর্ড করার জন্য প্রস্তুত। লগ করার আগে দেখে নাও তোমার মোট মাসিক খরচ $expText।"
                        }
                    } else {
                        when (persona) {
                            AiPersona.STRICT_MOM -> "$name! Another $amtFmt on $catName?! You've already spent $expText this month. Tap below so I can log it properly—and slow down!"
                            AiPersona.BUSINESS_PARTNER -> "Captured $amtFmt for $catName (${nlu.extractedTitle}). Your 7-day EMA burn rate is $burnText/day. Tap below to commit it to the ledger."
                            AiPersona.BEST_FRIEND -> "Got it $name—$amtFmt on $catName is queued up! You're at $expText spent so far this month. Hit execute below to save it."
                            AiPersona.WEALTH_COACH -> "Ready to log $amtFmt under $catName. Tracking every entry keeps your 50/30/20 allocation accurate (monthly spend: $expText)."
                        }
                    }
                } else {
                    if (useBangla) {
                        "তুমি কত টাকা খরচ করেছো সেটা বলো (যেমন: 'কফিতে ২৫০ টাকা খরচ করছি'), আমি এক ট্যাপে লগ করার বাটন বানিয়ে দিচ্ছি।"
                    } else {
                        "Tell me the amount (for example, 'Spent $14 on coffee'), and I'll auto-categorize it and give you a 1-tap log button."
                    }
                }
            }

            SpendlyAiIntent.LOG_INCOME -> {
                val amt = nlu.extractedAmountMinor
                if (amt != null) {
                    val amtFmt = fmt(amt, nlu.extractedCurrencyCode)
                    val catName = nlu.matchedCategoryName ?: "Income"
                    if (useBangla) {
                        when (persona) {
                            AiPersona.STRICT_MOM -> "আলহামদুলিল্লাহ, $catName থেকে $amtFmt ঢুকেছে! নিচে চাপ দিয়ে খাতায় যোগ কর, আর এখনই অকারণে উড়িয়ে দিস না।"
                            AiPersona.BUSINESS_PARTNER -> "দারুণ $name—$catName থেকে $amtFmt ক্যাশ-ইন। আগে লগ করো, তারপর এর অন্তত ২০% সেভিংসে লক করে রাখো।"
                            AiPersona.BEST_FRIEND -> "বস! $amtFmt আয় ($catName)! নিচের বাটনে ট্যাপ করে ব্যালেন্স বাড়িয়ে নাও—আজ একটু খুশি হওয়া যায়!"
                            AiPersona.WEALTH_COACH -> "অসাধারণ! $catName থেকে $amtFmt লগ করার জন্য রেডি। আয় ঢুকলেই আগে সেভিংস সরিয়ে রাখা সেরা অভ্যাস।"
                        }
                    } else {
                        when (persona) {
                            AiPersona.STRICT_MOM -> "Bless you, $name—$amtFmt coming in from $catName! Log it below right away and promise me you won't spend it all on takeout."
                            AiPersona.BUSINESS_PARTNER -> "Strong top-line addition: +$amtFmt ($catName). Commit it below to update your monthly margin (currently ${snap.savingsRatePercent}%)."
                            AiPersona.BEST_FRIEND -> "Let's go $name! +$amtFmt from $catName! Tap below to add it to your wallet balance!"
                            AiPersona.WEALTH_COACH -> "Great momentum—+$amtFmt ($catName) is ready to record. Consider allocating at least 20% straight to savings."
                        }
                    }
                } else {
                    if (useBangla) "কত টাকা আয় হয়েছে বলো (যেমন: 'বেতন ৫০,০০০ টাকা পেয়েছি'), আমি সরাসরি লগ করে দিচ্ছি।" else "Share the income amount (e.g., 'Received $2400 salary'), and I'll prepare the 1-tap entry."
                }
            }

            SpendlyAiIntent.CREATE_BUDGET -> {
                val targetAmt = nlu.extractedAmountMinor ?: buildBudgetRecommendationMinor(snap.monthlyExpenseBaseMinor, snap.monthlyIncomeBaseMinor)
                val targetFmt = fmt(targetAmt, nlu.extractedCurrencyCode)
                val catName = nlu.matchedCategoryName ?: "Monthly Overall"
                if (useBangla) {
                    when (persona) {
                        AiPersona.STRICT_MOM -> "হ্যাঁ, এই তো চাই! $catName-এর জন্য $targetFmt লিমিট বেঁধে দিচ্ছি। এই সীমা পার হলেই কিন্তু অ্যাপ তোমাকে সতর্ক করবে!"
                        else -> "$catName-এর জন্য $targetFmt বাজেট ক্যাপ ক্যালকুলেট করেছি। নিচের বাটনে চাপলেই ৮৫% ও ১০০% অ্যালার্ট অটোমেটিক অন হয়ে যাবে।"
                    }
                } else {
                    when (persona) {
                        AiPersona.STRICT_MOM -> "Good! From today, $catName is strictly capped at $targetFmt. Cross 85% and you'll hear about it immediately!"
                        else -> "I've calibrated a $targetFmt monthly cap for $catName based on your ledger flow ($expText spent vs $incText earned). Execute below to activate 85%/100% alerts."
                    }
                }
            }

            SpendlyAiIntent.CREATE_SUBSCRIPTION -> {
                val targetAmt = nlu.extractedAmountMinor ?: 1_200L
                val targetFmt = fmt(targetAmt, nlu.extractedCurrencyCode)
                if (useBangla) {
                    "${nlu.extractedTitle} সাবস্ক্রিপশন ($targetFmt/মাস) ট্র্যাক করার জন্য প্রস্তুত। বর্তমান মাসিক সাবস্ক্রিপশন খরচ ${fmt(snap.monthlySubBurnBaseMinor, base)}।"
                } else {
                    "Ready to track ${nlu.extractedTitle} at $targetFmt/month so renewals never surprise your balance. Your current recurring burn is ${fmt(snap.monthlySubBurnBaseMinor, base)}/mo."
                }
            }

            SpendlyAiIntent.RUNWAY_FORECAST -> {
                val runway = snap.cashRunwayDays
                val projectedFmt = fmt(snap.projectedEomSpendBaseMinor, base)
                if (useBangla) {
                    val runwayMsg = if (runway != null) "প্রায় $runway দিন" else "পর্যাপ্ত (বর্তমান খরচ শূন্য)"
                    when (persona) {
                        AiPersona.BUSINESS_PARTNER -> "সিএফও ফোরকাস্ট: মোট তরল অ্যাসেট ${fmt(snap.totalAssetsBaseMinor, base)}, ৭-দিনের ডেইলি বার্ন $burnText/দিন। এই হারে ক্যাশ রানওয়ে $runwayMsg এবং মাস শেষে সম্ভাব্য খরচ $projectedFmt।"
                        AiPersona.STRICT_MOM -> "হিসাব করে দেখলাম—প্রতিদিন $burnText করে খরচ করলে হাতে থাকা টাকা $runwayMsg চলবে! মাস শেষে খরচ দাঁড়াবে $projectedFmt। এখনই হাত গুটাও।"
                        else -> "তোমার এখনকার অ্যাসেট ${fmt(snap.totalAssetsBaseMinor, base)} আর গড় খরচ $burnText/দিন। তাতে রানওয়ে $runwayMsg, আর মাস শেষে মোট খরচ হতে পারে $projectedFmt।"
                    }
                } else {
                    val runwayMsg = if (runway != null) "$runway days" else "open-ended (no daily burn yet)"
                    when (persona) {
                        AiPersona.BUSINESS_PARTNER -> "Cash Runway: $runwayMsg across ${fmt(snap.totalAssetsBaseMinor, base)} in liquid assets at a 7-day weighted burn of $burnText/day. Month-end projected spend: $projectedFmt."
                        AiPersona.STRICT_MOM -> "Listen $name: at $burnText/day, your money only lasts $runwayMsg and your month-end spend will hit $projectedFmt. Slow down right now!"
                        AiPersona.BEST_FRIEND -> "Real numbers $name—at $burnText/day you've got roughly $runwayMsg of runway, trending toward $projectedFmt by month end."
                        AiPersona.WEALTH_COACH -> "At your current pace ($burnText/day), your liquid assets provide $runwayMsg of runway. Aiming for 90–180 days builds true peace of mind."
                    }
                }
            }

            SpendlyAiIntent.CARD_UTILIZATION -> {
                val cardsCount = snap.activeAccountCount
                val creditDue = fmt(snap.creditOutstandingBaseMinor, base)
                val util = snap.creditUtilizationPercent
                val hotCard = snap.highestUtilizationCardName
                if (useBangla) {
                    if (cardsCount == 0) {
                        "তোমার এখনো কোনো কার্ড বা অ্যাকাউন্ট যোগ করা নেই। 'কার্ড ও ওয়ালেট' পেজ থেকে Google Wallet বা ব্যাংক কার্ড যোগ করলে আমি পুরো লিমিট আর ইউটিলাইজেশন হিসাব করে দেবো।"
                    } else {
                        "তোমার $cardsCount টি অ্যাক্টিভ কার্ড/অ্যাকাউন্ট আছে। ক্রেডিট বকেয়া $creditDue (ইউটিলাইজেশন $util%)" +
                            (hotCard?.let { "—সবচেয়ে বেশি চাপ '$it' (${snap.highestUtilizationCardPct}%)" } ?: "") +
                            "। সুস্থ স্কোরের জন্য ৩০%-এর নিচে রাখো।"
                    }
                } else {
                    if (cardsCount == 0) {
                        "You don't have any cards or accounts added yet. Open Accounts & Cards to import or quick-add your Visa, Mastercard, or Bank accounts safely."
                    } else {
                        "Across your $cardsCount active accounts, credit outstanding is $creditDue ($util% overall utilization" +
                            (hotCard?.let { ", highest on $it at ${snap.highestUtilizationCardPct}%" } ?: "") +
                            "). Keeping utilization under 30% protects your credit score and interest bill."
                    }
                }
            }

            SpendlyAiIntent.SUBSCRIPTION_REVIEW -> {
                val monthlySub = fmt(snap.monthlySubBurnBaseMinor, base)
                val yearlySub = fmt(snap.yearlySubBurnBaseMinor, base)
                val topSub = snap.topCostlySubscription
                if (useBangla) {
                    if (snap.subscriptionCount == 0) {
                        "তোমার কোনো সাবস্ক্রিপশন এখনো ট্র্যাক করা নেই। Netflix, Spotify বা Wi-Fi বিল যোগ করলে আমি প্রতি মাসে কত খরচ হচ্ছে তা ধরে দেবো।"
                    } else {
                        "মোট ${snap.activeSubscriptionCount}টি অ্যাক্টিভ সাবস্ক্রিপশনে মাসে যাচ্ছে $monthlySub (বছরে $yearlySub)!" +
                            (topSub?.let { " সবচেয়ে ব্যয়বহুল: ${it.name} (${fmt(it.monthlyBurnBaseMinor, base)}/মাস)।" } ?: "") +
                            if (persona == AiPersona.STRICT_MOM) " যেগুলো কম ইউজ করিস আজই পজ কর!" else " অপ্রয়োজনীয় প্ল্যানগুলো পজ করলে বছরে বড় সেভিংস হবে।"
                    }
                } else {
                    if (snap.subscriptionCount == 0) {
                        "No recurring bills tracked yet. Add Netflix, Spotify, ChatGPT, or Fiber under Subscriptions so I can monitor renewal spikes."
                    } else {
                        "You have ${snap.activeSubscriptionCount} active subscriptions burning $monthlySub/month ($yearlySub/year)" +
                            (topSub?.let { ". Top item: ${it.name} at ${fmt(it.monthlyBurnBaseMinor, base)}/mo" } ?: "") +
                            when (persona) {
                                AiPersona.STRICT_MOM -> ". If you aren't using every single one weekly, pause it today!"
                                AiPersona.BUSINESS_PARTNER -> ". Auditing the bottom-ROI subscription frees immediate monthly operating cash."
                                else -> ". Review Subscriptions to pause anything idle before the next renewal."
                            }
                    }
                }
            }

            SpendlyAiIntent.SAVINGS_PLAN -> {
                val needsPct = snap.needsSharePercent
                val wantsPct = snap.wantsSharePercent
                val savePct = snap.savingsSharePercent
                val targetSave = fmt((snap.monthlyIncomeBaseMinor * 0.20).roundToLong(), base)
                if (useBangla) {
                    "তোমার লাইভ ৫০/৩০/২০ রেশিও বিশ্লেষণ: প্রয়োজনীয় (Needs) $needsPct%, শখ/বাইরের খরচ (Wants) $wantsPct%, সঞ্চয় (Savings) $savePct%। " +
                        (if (snap.monthlyIncomeBaseMinor > 0L) "মাসিক আয় $incText অনুযায়ী প্রতি মাসে অন্তত $targetSave (২০%) আলাদা রাখাই সেরা টার্গেট।" else "মাসিক আয় লগ করলে সঠিক ২০% সেভিংস টার্গেট হিসেব করে দিতে পারবো।")
                } else {
                    "Your live 50/30/20 split is $needsPct% Needs / $wantsPct% Wants / $savePct% Savings (current savings margin: ${snap.savingsRatePercent}%). " +
                        if (snap.monthlyIncomeBaseMinor > 0L) {
                            "On $incText income, locking away $targetSave/month hits the 20% wealth target."
                        } else {
                            "Log your monthly income so I can compute your exact 20% savings target in $base."
                        }
                }
            }

            SpendlyAiIntent.CATEGORY_DIAGNOSIS -> {
                if (topCat == null) {
                    if (useBangla) "এই মাসে এখনো কোনো খরচের এন্ট্রি নেই। কিছু খরচ যোগ করলেই কোন খাতে কত শতাংশ যাচ্ছে তা বের করে দেবো।"
                    else "No expense entries recorded for this period yet. Log a few transactions and I'll pinpoint your top spending drivers."
                } else {
                    val topAmt = fmt(topCat.spentMinor, base)
                    val anomalyNote = if (snap.anomalousCategories.isNotEmpty()) {
                        if (useBangla) " ⚠️ পরিসংখ্যানে এটি অস্বাভাবিক স্পাইক (Z-score ${"%.1f".format(Locale.US, topCat.zScore)})!"
                        else " ⚠️ Statistical spike detected (Z-score ${"%.1f".format(Locale.US, topCat.zScore)})!"
                    } else ""
                    if (useBangla) {
                        when (persona) {
                            AiPersona.STRICT_MOM -> "দেখ তো কাণ্ড! তোর খরচের ${topCat.sharePercent}% একাই খেয়ে নিচ্ছে '${topCat.categoryName}' ($topAmt)!$anomalyNote আজকে থেকেই এই খাতে লাগাম টান।"
                            else -> "এ মাসে সবচেয়ে বেশি খরচ '${topCat.categoryName}' খাতে: $topAmt (মোট খরচের ${topCat.sharePercent}%, ${topCat.transactionCount}টি লেনদেন)।$anomalyNote"
                        }
                    } else {
                        when (persona) {
                            AiPersona.STRICT_MOM -> "Look at this $name! '${topCat.categoryName}' alone ate ${topCat.sharePercent}% of your spending ($topAmt across ${topCat.transactionCount} entries)!$anomalyNote"
                            else -> "Your #1 spend driver is ${topCat.categoryName} at $topAmt (${topCat.sharePercent}% of monthly outflow across ${topCat.transactionCount} transactions).$anomalyNote"
                        }
                    }
                }
            }

            SpendlyAiIntent.AFFORDABILITY_CHECK -> {
                val reqAmt = nlu.extractedAmountMinor ?: (snap.averageDailyBurnBaseMinor.coerceAtLeast(2_000L))
                val reqFmt = fmt(reqAmt, nlu.extractedCurrencyCode)
                val safe = snap.netBalanceBaseMinor > reqAmt * 3 && snap.monthlyNetCashFlowBaseMinor >= 0L
                if (useBangla) {
                    when {
                        safe && persona == AiPersona.STRICT_MOM -> "হুম, তোমার নেট ব্যালেন্স $netText আর ক্যাশফ্লো পজিটিভ (+$flowText), তাই $reqFmt-র ট্রিট নেওয়া যায়—কিন্তু লিমিটের মধ্যে থেকো!"
                        safe -> "হ্যাঁ, সেফ! তোমার নেট ব্যালেন্স $netText এবং মাসিক সারপ্লাস +$flowText—তাই $reqFmt খরচ করলেও বাজেট ভাঙবে না।"
                        persona == AiPersona.STRICT_MOM -> "এখন একদমই না! এমনিতেই মাসিক খরচ $expText আর নেট ব্যালেন্স $netText। আগে জরুরি খরচ সামলাও, তারপর $reqFmt!"
                        else -> "সাবধান—তোমার মাসিক ক্যাশফ্লো এখন টাইট ($incText আয় vs $expText খরচ)। $reqFmt খরচ করার আগে অন্তত কয়েকটি আনএসেনশিয়াল খরচ কমানো বুদ্ধিমানের হবে।"
                    }
                } else {
                    when {
                        safe && persona == AiPersona.STRICT_MOM -> "Well, your net balance is $netText with +$flowText monthly surplus, so I'll allow a $reqFmt treat—just don't make it a daily habit!"
                        safe -> "Green light, $name! With $netText net balance and +$flowText monthly cash flow, a $reqFmt treat fits comfortably."
                        persona == AiPersona.STRICT_MOM -> "No way right now! You've already spent $expText against $incText income. Wait until your cashflow recovers before spending $reqFmt!"
                        else -> "Hold off if you can: cashflow is tight ($incText in vs $expText out). Deferring $reqFmt keeps your runway healthy."
                    }
                }
            }

            SpendlyAiIntent.TUTORIAL_HELP -> {
                val topic = spendlyInteractiveTutorials.firstOrNull { it.id == nlu.tutorialTopicId }
                    ?: spendlyInteractiveTutorials.first()
                val numberedSteps = topic.steps.mapIndexed { idx, step -> "${idx + 1}. $step" }.joinToString("\n")
                if (useBangla) {
                    "${persona.displayName} গাইড — ${topic.title}:\n$numberedSteps"
                } else {
                    "${persona.displayName} Walkthrough — ${topic.title}:\n$numberedSteps"
                }
            }

            SpendlyAiIntent.OPEN_SCREEN -> {
                val route = nlu.targetRoute ?: "home"
                if (useBangla) "ঠিক আছে, নিচের বাটনে চাপলেই আমি তোমাকে '$route' স্ক্রিনে নিয়ে যাচ্ছি।"
                else "Ready—tap the action button below to jump straight to $route."
            }

            SpendlyAiIntent.AUDIT_BURN -> composeAuditSummary(snap, persona, mood, useBangla)

            SpendlyAiIntent.GENERAL_CHAT -> {
                val greeting = if (useBangla) {
                    when (persona) {
                        AiPersona.STRICT_MOM -> "বলো বাবা $name! তোমার অ্যাকাউন্টের অবস্থা আমার চোখের সামনেই—নেট ব্যালেন্স $netText, এ মাসে খরচ $expText। কী জিজ্ঞেস করবি বল?"
                        AiPersona.BUSINESS_PARTNER -> "হ্যালো $name। লাইভ পি-অ্যান্ড-এল তৈরি: নেট $netText, আয় $incText, খরচ $expText। কোন অংশটা অপ্টিমাইজ করবো?"
                        AiPersona.BEST_FRIEND -> "কী অবস্থা দোস্ত $name! তোমার লাইভ ব্যালেন্স $netText আর এ মাসে খরচ $expText। খরচ লগ করবি নাকি অডিট?"
                        AiPersona.WEALTH_COACH -> "স্বাগতম $name। তোমার ৫০/৩০/২০ রেশিও ও ব্যালেন্স ($netText) লাইভ সিঙ্ক করা আছে। কীভাবে সাহায্য করতে পারি?"
                    }
                } else {
                    when (persona) {
                        AiPersona.STRICT_MOM -> "Yes $name, I'm right here watching your ledger! Net balance is $netText and you've spent $expText this month. What's on your mind?"
                        AiPersona.BUSINESS_PARTNER -> "CFO Desk ready, $name. Live net: $netText | Monthly In: $incText | Out: $expText | Sub burn: ${fmt(snap.monthlySubBurnBaseMinor, base)}. Where should we focus?"
                        AiPersona.BEST_FRIEND -> "Hey $name! Got your live numbers right here—$netText net balance and $expText spent this month. Wanna log something or check leaks?"
                        AiPersona.WEALTH_COACH -> "Welcome back, $name. Your net position is $netText with a ${snap.savingsRatePercent}% savings rate this month. How would you like to plan next?"
                    }
                }
                if (mood == AiConversationMood.STRATEGY_DEEP && snap.categoryInsights.isNotEmpty()) {
                    greeting + "\n" + (if (useBangla) "শীর্ষ ক্যাটাগরি: ${topCat?.categoryName} (${topCat?.sharePercent}%)।" else "Top category: ${topCat?.categoryName} (${topCat?.sharePercent}%).")
                } else {
                    greeting
                }
            }
        }
    }

    private fun composeAuditSummary(
        snap: LedgerIntelligenceSnapshot,
        persona: AiPersona,
        mood: AiConversationMood,
        useBangla: Boolean,
    ): String {
        val base = snap.baseCurrencyCode
        val net = fmt(snap.netBalanceBaseMinor, base)
        val inc = fmt(snap.monthlyIncomeBaseMinor, base)
        val exp = fmt(snap.monthlyExpenseBaseMinor, base)
        val sub = fmt(snap.monthlySubBurnBaseMinor, base)
        val burn = fmt(snap.recent7DayEmaBurnBaseMinor, base)
        val topCat = snap.categoryInsights.firstOrNull()
        val overspent = snap.monthlyNetCashFlowBaseMinor < 0L || snap.overspentBudgetNames.isNotEmpty()

        return if (useBangla) {
            buildString {
                when (persona) {
                    AiPersona.STRICT_MOM -> append(
                        if (overspent) "এ কী অবস্থা করেছিস?! আয় $inc আর খরচ $exp—হিসাব তো লাল হয়ে আছে! "
                        else "ভালো আছিস মোটামুটি—নেট ব্যালেন্স $net, আয় $inc আর খরচ $exp। ",
                    )
                    AiPersona.BUSINESS_PARTNER -> append("লাইভ অডিট রিপোর্ট: নেট $net | আয় $inc | খরচ $exp | সেভিংস মার্জিন ${snap.savingsRatePercent}% | সাবস্ক্রিপশন বার্ন $sub/মাস। ")
                    AiPersona.BEST_FRIEND -> append("সত্যি কথা বলি দোস্ত—নেট ব্যালেন্স $net, মাসে আসছে $inc আর বের হচ্ছে $exp। ")
                    AiPersona.WEALTH_COACH -> append("হেলথ অডিট: নেট $net, ৫০/৩০/২০ split (${snap.needsSharePercent}/${snap.wantsSharePercent}/${snap.savingsSharePercent}%), সাবস্ক্রিপশন বার্ন $sub/মাস। ")
                }
                if (topCat != null) {
                    append("সবচেয়ে বড় খরচ '${topCat.categoryName}' (${fmt(topCat.spentMinor, base)}, ${topCat.sharePercent}%)। ")
                }
                if (snap.overallBudgetUsedPercent == null) {
                    append("এখনো কোনো মাসিক বাজেট ক্যাপ সেট করা হয়নি—নিচের বাটন থেকে এখনি সেট করে নাও।")
                } else {
                    append("ডেইলি বার্ন রেট: $burn/দিন (বাজেট ব্যবহার ${snap.overallBudgetUsedPercent}%)।")
                }
            }
        } else {
            buildString {
                when (persona) {
                    AiPersona.STRICT_MOM -> append(
                        if (overspent) "Look at this ledger! $exp spent against $inc income—spending is running hot! "
                        else "Keeping a close eye on you: Net balance is $net ($inc in vs $exp out). ",
                    )
                    AiPersona.BUSINESS_PARTNER -> append("P&L Audit: Net $net | Inflow $inc | Outflow $exp | Margin ${snap.savingsRatePercent}% | Recurring drag $sub/mo. ")
                    AiPersona.BEST_FRIEND -> append("Real talk: You're sitting at $net net, pulling in $inc and spending $exp this month ($sub/mo on subscriptions). ")
                    AiPersona.WEALTH_COACH -> append("Financial Checkup: Net $net | 50/30/20 split is ${snap.needsSharePercent}%/${snap.wantsSharePercent}%/${snap.savingsSharePercent}% | Burn $burn/day. ")
                }
                if (topCat != null) {
                    append("Biggest leak driver: ${topCat.categoryName} at ${fmt(topCat.spentMinor, base)} (${topCat.sharePercent}%). ")
                }
                if (snap.overspentBudgetNames.isNotEmpty()) {
                    append("Overspent budgets: ${snap.overspentBudgetNames.joinToString(", ")}. ")
                } else if (snap.overallBudgetUsedPercent == null) {
                    append("Missing safety net: no overall monthly budget is set yet—tap below to lock one in.")
                } else {
                    append("Overall monthly budget is ${snap.overallBudgetUsedPercent}% used with ${snap.daysRemainingInMonth} days left.")
                }
                if (mood == AiConversationMood.STRICT_ROAST && snap.creditUtilizationPercent >= 30) {
                    append(" Also cut card utilization (${snap.creditUtilizationPercent}%) below 30% immediately.")
                }
            }
        }
    }

    private fun composeMoodTag(
        persona: AiPersona,
        mood: AiConversationMood,
        intent: SpendlyAiIntent,
        snap: LedgerIntelligenceSnapshot,
        useBangla: Boolean,
    ): String {
        if (mood == AiConversationMood.TUTOR_GUIDE || intent == SpendlyAiIntent.TUTORIAL_HELP) {
            return if (useBangla) "অ্যাপ টিউটর" else "App Tutor"
        }
        return when (persona) {
            AiPersona.STRICT_MOM -> when {
                snap.monthlyNetCashFlowBaseMinor < 0L || snap.overspentBudgetNames.isNotEmpty() -> if (useBangla) "মায়ের কড়া বকা" else "Tough Mom"
                snap.savingsRatePercent >= 20 -> if (useBangla) "গর্বিত মা" else "Proud Mom"
                else -> if (useBangla) "সতর্ক মা" else "Watchful Mom"
            }
            AiPersona.BUSINESS_PARTNER -> if (mood == AiConversationMood.STRATEGY_DEEP) "CFO Deep Dive" else "CFO Desk"
            AiPersona.BEST_FRIEND -> if (mood == AiConversationMood.STRICT_ROAST) "Real Talk Roast" else "Buddy Check"
            AiPersona.WEALTH_COACH -> "50/30/20 Coach"
        }
    }

    private fun composeTips(
        nlu: NluParseResult,
        snap: LedgerIntelligenceSnapshot,
        persona: AiPersona,
        mood: AiConversationMood,
        useBangla: Boolean,
    ): List<String> {
        val base = snap.baseCurrencyCode
        val tips = mutableListOf<String>()

        val topCat = snap.categoryInsights.firstOrNull()
        if (topCat != null) {
            tips += if (useBangla) {
                "${topCat.categoryName} খাতে ${fmt(topCat.spentMinor, base)} (${topCat.sharePercent}%)—এখানে ১৫% কমালেই ${fmt((topCat.spentMinor * 0.15).roundToLong(), base)} বাঁচবে।"
            } else {
                "Top category ${topCat.categoryName} is ${fmt(topCat.spentMinor, base)} (${topCat.sharePercent}%)—trimming 15% saves ${fmt((topCat.spentMinor * 0.15).roundToLong(), base)}/mo."
            }
        }

        if (snap.monthlySubBurnBaseMinor > 0L) {
            tips += if (useBangla) {
                "সাবস্ক্রিপশন বার্ন ${fmt(snap.monthlySubBurnBaseMinor, base)}/মাস (${fmt(snap.yearlySubBurnBaseMinor, base)}/বছর)।"
            } else {
                "Subscriptions cost ${fmt(snap.monthlySubBurnBaseMinor, base)}/mo (${fmt(snap.yearlySubBurnBaseMinor, base)}/yr); pause any unused service."
            }
        }

        if (snap.creditUtilizationPercent > 25 && snap.highestUtilizationCardName != null) {
            tips += if (useBangla) {
                "'${snap.highestUtilizationCardName}' কার্ডের ব্যবহার ${snap.highestUtilizationCardPct}%—৩০%-এর নিচে নামালে সুদ বাঁচবে।"
            } else {
                "${snap.highestUtilizationCardName} utilization is ${snap.highestUtilizationCardPct}%—pay down below 30% to avoid high APR."
            }
        } else if (snap.overallBudgetUsedPercent == null) {
            val recFmt = fmt(buildBudgetRecommendationMinor(snap.monthlyExpenseBaseMinor, snap.monthlyIncomeBaseMinor), base)
            tips += if (useBangla) {
                "মাসিক $recFmt বাজেট সেট করলে ৮৫% খরচে অটোমেটিক অ্যালার্ট পাবেন।"
            } else {
                "Set a $recFmt monthly budget to enable automatic 85% and 100% overspend alerts."
            }
        }

        if (tips.isEmpty()) {
            tips += if (useBangla) {
                "দ্রুত ব্যালেন্স দেখতে এবং খরচ লিখতে 'Quick Log' বা এখানে সরাসরি অঙ্ক লিখে পাঠান।"
            } else {
                "Type any expense like 'Spent $12 on lunch' anytime to auto-categorize and log in 1 tap."
            }
        }

        if (mood == AiConversationMood.STRATEGY_DEEP && snap.cashRunwayDays != null) {
            tips += if (useBangla) {
                "বর্তমান ৭-দিনের ইএমএ বার্ন ${fmt(snap.recent7DayEmaBurnBaseMinor, base)}/দিন (রানওয়ে ~${snap.cashRunwayDays} দিন)।"
            } else {
                "7-day weighted burn is ${fmt(snap.recent7DayEmaBurnBaseMinor, base)}/day (~${snap.cashRunwayDays} days runway)."
            }
        }

        return tips.distinct().take(3)
    }

    private fun buildActionProposal(
        nlu: NluParseResult,
        snap: LedgerIntelligenceSnapshot,
        uiState: SpendlyUiState,
        useBangla: Boolean,
    ): AiActionProposal? {
        val base = snap.baseCurrencyCode
        return when (nlu.intent) {
            SpendlyAiIntent.LOG_EXPENSE -> {
                val amt = nlu.extractedAmountMinor ?: return null
                val catId = nlu.matchedCategoryId ?: uiState.categories.firstOrNull { it.isActive }?.id ?: "cat_dining"
                AiActionProposal(
                    actionType = AiActionType.LOG_EXPENSE,
                    buttonLabel = if (useBangla) "খরচ লগ (${fmt(amt, nlu.extractedCurrencyCode)})" else "Log ${fmt(amt, nlu.extractedCurrencyCode)}",
                    title = nlu.extractedTitle,
                    amountMinor = amt,
                    currencyCode = nlu.extractedCurrencyCode,
                    categoryId = catId,
                )
            }
            SpendlyAiIntent.LOG_INCOME -> {
                val amt = nlu.extractedAmountMinor ?: return null
                val catId = nlu.matchedCategoryId ?: "cat_salary"
                AiActionProposal(
                    actionType = AiActionType.LOG_INCOME,
                    buttonLabel = if (useBangla) "আয় লগ (${fmt(amt, nlu.extractedCurrencyCode)})" else "Add ${fmt(amt, nlu.extractedCurrencyCode)}",
                    title = nlu.extractedTitle,
                    amountMinor = amt,
                    currencyCode = nlu.extractedCurrencyCode,
                    categoryId = catId,
                )
            }
            SpendlyAiIntent.CREATE_BUDGET -> {
                val amt = nlu.extractedAmountMinor ?: buildBudgetRecommendationMinor(snap.monthlyExpenseBaseMinor, snap.monthlyIncomeBaseMinor)
                val catId = nlu.matchedCategoryId?.takeIf { id ->
                    uiState.categoryById(id)?.type == com.example.model.TransactionType.EXPENSE
                } ?: ""
                AiActionProposal(
                    actionType = AiActionType.CREATE_BUDGET,
                    buttonLabel = if (useBangla) "বাজেট সেট (${fmt(amt, nlu.extractedCurrencyCode)})" else "Set ${fmt(amt, nlu.extractedCurrencyCode)} Cap",
                    title = nlu.matchedCategoryName?.let { "$it Cap" } ?: "Monthly Budget",
                    amountMinor = amt,
                    currencyCode = nlu.extractedCurrencyCode,
                    categoryId = catId,
                )
            }
            SpendlyAiIntent.CREATE_SUBSCRIPTION -> {
                val amt = nlu.extractedAmountMinor ?: return null
                AiActionProposal(
                    actionType = AiActionType.CREATE_SUBSCRIPTION,
                    buttonLabel = if (useBangla) "সাবস্ক্রিপশন ট্র্যাক" else "Track ${nlu.extractedTitle}",
                    title = nlu.extractedTitle,
                    amountMinor = amt,
                    currencyCode = nlu.extractedCurrencyCode,
                    categoryId = "cat_utilities",
                )
            }
            SpendlyAiIntent.AUDIT_BURN, SpendlyAiIntent.SAVINGS_PLAN -> {
                if (snap.overallBudgetUsedPercent == null) {
                    val recAmt = buildBudgetRecommendationMinor(snap.monthlyExpenseBaseMinor, snap.monthlyIncomeBaseMinor)
                    AiActionProposal(
                        actionType = AiActionType.CREATE_BUDGET,
                        buttonLabel = if (useBangla) "বাজেট চালু (${fmt(recAmt, base)})" else "Set ${fmt(recAmt, base)} Cap",
                        title = "Monthly Guardrail",
                        amountMinor = recAmt,
                        currencyCode = base,
                        categoryId = "",
                    )
                } else {
                    AiActionProposal(
                        actionType = AiActionType.OPEN_SCREEN,
                        buttonLabel = if (useBangla) "বাজেট দেখুন" else "Open Budgets",
                        title = "Monthly Budgets & Alerts",
                        targetRoute = "budgets",
                    )
                }
            }
            SpendlyAiIntent.CARD_UTILIZATION -> AiActionProposal(
                actionType = AiActionType.OPEN_SCREEN,
                buttonLabel = if (useBangla) "কার্ড ও ওয়ালেট" else "Open Cards",
                title = "Accounts & Google Wallet Cards",
                targetRoute = "accounts",
            )
            SpendlyAiIntent.SUBSCRIPTION_REVIEW -> AiActionProposal(
                actionType = AiActionType.OPEN_SCREEN,
                buttonLabel = if (useBangla) "সাবস্ক্রিপশন দেখুন" else "Manage Subs",
                title = "Subscriptions & Bills",
                targetRoute = "subscriptions",
            )
            SpendlyAiIntent.CATEGORY_DIAGNOSIS -> AiActionProposal(
                actionType = AiActionType.OPEN_SCREEN,
                buttonLabel = if (useBangla) "রিপোর্ট দেখুন" else "Open Reports",
                title = "Category Analytics",
                targetRoute = "reports",
            )
            SpendlyAiIntent.TUTORIAL_HELP -> {
                val topic = spendlyInteractiveTutorials.firstOrNull { it.id == nlu.tutorialTopicId }
                    ?: spendlyInteractiveTutorials.first()
                if (topic.destinationRoute == "ai_coach") null else AiActionProposal(
                    actionType = AiActionType.OPEN_SCREEN,
                    buttonLabel = topic.destinationLabel,
                    title = topic.title,
                    targetRoute = topic.destinationRoute,
                )
            }
            SpendlyAiIntent.OPEN_SCREEN -> {
                val route = nlu.targetRoute ?: return null
                AiActionProposal(
                    actionType = AiActionType.OPEN_SCREEN,
                    buttonLabel = "Open ${route.replace("_", " ").replaceFirstChar { it.uppercase() }}",
                    title = "Navigate to $route",
                    targetRoute = route,
                )
            }
            SpendlyAiIntent.RUNWAY_FORECAST, SpendlyAiIntent.AFFORDABILITY_CHECK, SpendlyAiIntent.GENERAL_CHAT -> null
        }
    }
}
