package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiActionType
import com.example.ai.AiConversationMemory
import com.example.ai.AiConversationMood
import com.example.ai.AiPersona
import com.example.ai.AiQuotaState
import com.example.ai.AiResponseLanguage
import com.example.ai.AiUsageQuotaStore
import com.example.ai.SpendlyAiIntent
import com.example.ai.SpendlyHabitLearner
import com.example.ai.SpendlyNluEngine
import com.example.ai.SpendlyPersonaNlgEngine
import com.example.ai.buildLedgerContextSummary
import com.example.ai.spendlyInteractiveTutorials
import com.example.model.AccountRecord
import com.example.model.AccountType
import com.example.model.BillingCycle
import com.example.model.MonthPeriod
import com.example.model.SubscriptionRecord
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.model.UserProfileRecord
import com.example.util.GoogleWalletHelper
import com.example.util.popularWalletCardPresets
import com.example.viewmodel.computeSpendlyUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Spendly", appName)
  }

  @Test
  fun `parseClipboardCardHint extracts masked last4 expiry and network without storing full PAN`() {
    val visaHint = GoogleWalletHelper.parseClipboardCardHint("Chase Visa ••4821 12/28")
    assertNotNull(visaHint)
    assertEquals("Visa", visaHint!!.network)
    assertEquals("4821", visaHint.lastFour)
    assertEquals("12/28", visaHint.validThru)

    val mcHint = GoogleWalletHelper.parseClipboardCardHint("Mastercard **** 8821 exp 08/2029")
    assertNotNull(mcHint)
    assertEquals("Mastercard", mcHint!!.network)
    assertEquals("8821", mcHint.lastFour)
    assertEquals("08/29", mcHint.validThru)

    val binHint = GoogleWalletHelper.parseClipboardCardHint("4111222233339910 04/27")
    assertNotNull(binHint)
    assertEquals("Visa", binHint!!.network)
    assertEquals("9910", binHint.lastFour)
    assertEquals("04/27", binHint.validThru)

    assertNull(GoogleWalletHelper.parseClipboardCardHint("Just normal text without digits"))
    assertTrue(popularWalletCardPresets.isNotEmpty())
  }

  @Test
  fun `custom SpendlyNluEngine parses English Bangla and Banglish intents and entities accurately`() {
    val period = MonthPeriod.current()
    val state = computeSpendlyUiState(
      profile = UserProfileRecord(profileName = "Abir", defaultCurrencyCode = "BDT"),
      accounts = emptyList(),
      transactions = emptyList(),
      budgets = emptyList(),
      remoteCategories = emptyList(),
      subscriptions = emptyList(),
      selectedPeriod = period,
    )
    val snapshot = SpendlyHabitLearner.analyze(state)
    val memory = AiConversationMemory()

    // 1. Bengali expense with Bengali digits
    val bnExpense = SpendlyNluEngine.parse(
      prompt = "আজকে কফিতে ২৫০ টাকা খরচ করছি",
      uiState = state,
      snapshot = snapshot,
      memory = memory,
    )
    assertEquals(SpendlyAiIntent.LOG_EXPENSE, bnExpense.intent)
    assertTrue(bnExpense.isBanglaScript)
    assertEquals(25_000L, bnExpense.extractedAmountMinor)
    assertEquals("BDT", bnExpense.extractedCurrencyCode)
    assertEquals("cat_dining", bnExpense.matchedCategoryId)

    // 2. English budget creation with currency
    val enBudget = SpendlyNluEngine.parse(
      prompt = "Set a 500 USD dining budget cap",
      uiState = state,
      snapshot = snapshot,
      memory = memory,
    )
    assertEquals(SpendlyAiIntent.CREATE_BUDGET, enBudget.intent)
    assertEquals(50_000L, enBudget.extractedAmountMinor)
    assertEquals("USD", enBudget.extractedCurrencyCode)
    assertEquals("cat_dining", enBudget.matchedCategoryId)

    // 3. Income intent
    val incomeParse = SpendlyNluEngine.parse(
      prompt = "Received $2400 freelance payout",
      uiState = state,
      snapshot = snapshot,
      memory = memory,
    )
    assertEquals(SpendlyAiIntent.LOG_INCOME, incomeParse.intent)
    assertEquals(240_000L, incomeParse.extractedAmountMinor)
    assertEquals("USD", incomeParse.extractedCurrencyCode)
    assertEquals("cat_freelance", incomeParse.matchedCategoryId)

    // 4. Open screen intent
    val navParse = SpendlyNluEngine.parse(
      prompt = "Open budgets screen",
      uiState = state,
      snapshot = snapshot,
      memory = memory,
    )
    assertEquals(SpendlyAiIntent.OPEN_SCREEN, navParse.intent)
    assertEquals("budgets", navParse.targetRoute)
  }

  @Test
  fun `custom SpendlyHabitLearner computes Naive Bayes history learning Z-scores runway and credit utilization`() {
    val period = MonthPeriod.current()
    val now = System.currentTimeMillis()
    val state = computeSpendlyUiState(
      profile = UserProfileRecord(profileName = "Abir", defaultCurrencyCode = "USD"),
      accounts = listOf(
        AccountRecord(
          id = "acc_checking",
          name = "Main Checking",
          type = AccountType.BANK_ACCOUNT,
          currencyCode = "USD",
          openingBalanceMinor = 500_000L, // $5000
        ),
        AccountRecord(
          id = "acc_visa",
          name = "Chase Sapphire",
          type = AccountType.CREDIT_CARD,
          cardNetwork = "Visa",
          lastFour = "4821",
          currencyCode = "USD",
          openingBalanceMinor = 120_000L, // $1200 due
          creditLimitMinor = 200_000L, // $2000 limit -> 60% util
        ),
      ),
      transactions = listOf(
        TransactionRecord(
          id = "tx_inc",
          type = TransactionType.INCOME,
          amountMinor = 400_000L,
          currencyCode = "USD",
          accountId = "acc_checking",
          categoryId = "cat_salary",
          description = "Monthly Salary",
          dateMillis = now - 86_400_000L,
        ),
        TransactionRecord(
          id = "tx_dining_1",
          type = TransactionType.EXPENSE,
          amountMinor = 80_000L,
          currencyCode = "USD",
          accountId = "acc_visa",
          categoryId = "cat_dining",
          description = "Artisan Espresso Roast Bar",
          dateMillis = now - 86_400_000L,
        ),
        TransactionRecord(
          id = "tx_groceries",
          type = TransactionType.EXPENSE,
          amountMinor = 15_000L,
          currencyCode = "USD",
          accountId = "acc_checking",
          categoryId = "cat_groceries",
          description = "Fresh Market Produce",
          dateMillis = now - 2 * 86_400_000L,
        ),
        TransactionRecord(
          id = "tx_transport",
          type = TransactionType.EXPENSE,
          amountMinor = 5_000L,
          currencyCode = "USD",
          accountId = "acc_checking",
          categoryId = "cat_transport",
          description = "Metro Pass",
          dateMillis = now - 2 * 86_400_000L,
        ),
      ),
      budgets = emptyList(),
      remoteCategories = emptyList(),
      subscriptions = listOf(
        SubscriptionRecord(
          id = "sub_netflix",
          name = "Netflix 4K",
          amountMinor = 2_299L,
          currencyCode = "USD",
          billingCycle = BillingCycle.MONTHLY,
          nextBillingDateMillis = now + 5 * 86_400_000L,
        ),
      ),
      selectedPeriod = period,
    )

    val intel = SpendlyHabitLearner.analyze(state, nowMillis = now)
    assertTrue(intel.learnedVocabSize >= 6)
    assertEquals("cat_dining", intel.categoryInsights.first().categoryId)
    assertTrue(intel.anomalousCategories.any { it.categoryId == "cat_dining" })
    assertNotNull(intel.cashRunwayDays)
    assertEquals("Chase Sapphire", intel.highestUtilizationCardName)
    assertTrue(intel.creditUtilizationPercent >= 50)
    assertEquals("Netflix 4K", intel.topCostlySubscription?.name)

    // Verify Naive Bayes learned "espresso" from transaction history -> predicts cat_dining
    val prediction = intel.predictCategory(
      tokens = listOf("espresso", "bar"),
      categories = state.categories,
      targetType = TransactionType.EXPENSE,
    )
    assertEquals("cat_dining", prediction.categoryId)
    assertTrue(prediction.learnedFromHistory)
  }

  @Test
  fun `custom SpendlyPersonaNlgEngine produces distinct persona voices action proposals and Bangla replies`() {
    val period = MonthPeriod.current()
    val state = computeSpendlyUiState(
      profile = UserProfileRecord(profileName = "Abir", defaultCurrencyCode = "USD"),
      accounts = listOf(
        AccountRecord(
          id = "acc_1",
          name = "Main Checking",
          type = AccountType.BANK_ACCOUNT,
          currencyCode = "USD",
          openingBalanceMinor = 250_000L,
        ),
      ),
      transactions = listOf(
        TransactionRecord(
          id = "tx_1",
          type = TransactionType.EXPENSE,
          amountMinor = 45_000L,
          currencyCode = "USD",
          accountId = "acc_1",
          categoryId = "cat_dining",
          description = "Dining Out",
          dateMillis = System.currentTimeMillis(),
        ),
      ),
      budgets = emptyList(),
      remoteCategories = emptyList(),
      subscriptions = emptyList(),
      selectedPeriod = period,
    )

    val momOut = SpendlyPersonaNlgEngine.generateReply(
      prompt = "Spent $18 on coffee",
      uiState = state,
      persona = AiPersona.STRICT_MOM,
      mood = AiConversationMood.STRICT_ROAST,
      language = AiResponseLanguage.ENGLISH,
      memory = AiConversationMemory(),
    )
    val cfoOut = SpendlyPersonaNlgEngine.generateReply(
      prompt = "Spent $18 on coffee",
      uiState = state,
      persona = AiPersona.BUSINESS_PARTNER,
      mood = AiConversationMood.STRATEGY_DEEP,
      language = AiResponseLanguage.ENGLISH,
      memory = AiConversationMemory(),
    )

    assertNotEquals(momOut.structuredReply.reply, cfoOut.structuredReply.reply)
    assertNotNull(momOut.structuredReply.actionProposal)
    assertEquals(AiActionType.LOG_EXPENSE, momOut.structuredReply.actionProposal?.actionType)
    assertEquals(1_800L, momOut.structuredReply.actionProposal?.amountMinor)
    assertEquals("cat_dining", momOut.structuredReply.actionProposal?.categoryId)

    val bnAudit = SpendlyPersonaNlgEngine.generateFullAudit(
      uiState = state,
      persona = AiPersona.STRICT_MOM,
      mood = AiConversationMood.STRICT_ROAST,
      language = AiResponseLanguage.BANGLA,
    )
    assertTrue(bnAudit.reply.isNotBlank())
    assertTrue(bnAudit.tips.isNotEmpty())
    assertNotNull(bnAudit.actionProposal)
  }

  @Test
  fun `buildLedgerContextSummary includes real balances and handles empty ledger safely`() {
    val period = MonthPeriod.current()
    val emptyState = computeSpendlyUiState(
      profile = UserProfileRecord(profileName = "Abir", defaultCurrencyCode = "BDT"),
      accounts = emptyList(),
      transactions = emptyList(),
      budgets = emptyList(),
      remoteCategories = emptyList(),
      subscriptions = emptyList(),
      selectedPeriod = period,
    )
    val emptySummary = buildLedgerContextSummary(emptyState, isProActive = false)
    assertTrue(emptySummary.contains("Abir"))
    assertTrue(emptySummary.contains("None added yet"))
    assertTrue(emptySummary.contains("Free Tier"))

    val populatedState = computeSpendlyUiState(
      profile = UserProfileRecord(profileName = "Abir", defaultCurrencyCode = "USD"),
      accounts = listOf(
        AccountRecord(
          id = "acc_1",
          name = "Chase Sapphire",
          type = AccountType.CREDIT_CARD,
          cardNetwork = "Visa",
          lastFour = "4821",
          currencyCode = "USD",
        ),
      ),
      transactions = listOf(
        TransactionRecord(
          id = "tx_1",
          type = TransactionType.EXPENSE,
          amountMinor = 2500L,
          currencyCode = "USD",
          accountId = "acc_1",
          categoryId = "cat_dining",
          description = "Lunch Bowl",
          dateMillis = System.currentTimeMillis(),
        ),
      ),
      budgets = emptyList(),
      remoteCategories = emptyList(),
      subscriptions = emptyList(),
      selectedPeriod = period,
    )
    val populatedSummary = buildLedgerContextSummary(populatedState, isProActive = true)
    assertTrue(populatedSummary.contains("Chase Sapphire"))
    assertTrue(populatedSummary.contains("4821"))
    assertTrue(populatedSummary.contains("Lunch Bowl"))
    assertTrue(populatedSummary.contains("Spendly Pro"))
  }

  @Test
  fun `AiUsageQuotaStore tracks free limit and unlocks unlimited for Pro`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("spendly_ai_quota_prefs", Context.MODE_PRIVATE).edit().clear().commit()

    var freeState = AiUsageQuotaStore.readState(context, isProActive = false)
    assertEquals(AiQuotaState.FREE_DAILY_AI_LIMIT, freeState.remainingFree)
    assertTrue(freeState.canSendPrompt)

    repeat(AiQuotaState.FREE_DAILY_AI_LIMIT) {
      freeState = AiUsageQuotaStore.incrementUsage(context, isProActive = false)
    }
    assertEquals(0, freeState.remainingFree)
    assertFalse(freeState.canSendPrompt)

    val proState = AiUsageQuotaStore.readState(context, isProActive = true)
    assertTrue(proState.canSendPrompt)
    assertEquals(Int.MAX_VALUE, proState.remainingFree)

    assertEquals(4, AiPersona.entries.size)
    assertEquals(4, AiConversationMood.entries.size)
    assertTrue(spendlyInteractiveTutorials.size >= 6)
  }
}
