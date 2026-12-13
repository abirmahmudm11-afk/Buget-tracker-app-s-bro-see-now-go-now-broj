package com.example

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiPersona
import com.example.ai.AiQuotaState
import com.example.ai.SpendlyAiUiState
import com.example.billing.BillingConnectionStatus
import com.example.billing.ProEntitlementUiState
import com.example.billing.ProNudgeStore
import com.example.billing.ProPlanOffer
import com.example.billing.SpendlyBillingProducts
import com.example.data.GuestLedgerStore
import com.example.data.SpendlyRepository
import com.example.model.AccountRecord
import com.example.model.AccountSummary
import com.example.model.AccountType
import com.example.model.AdminPolicy
import com.example.model.BillingCycle
import com.example.model.PublicAppConfig
import com.example.notifications.SpendlyNotificationHelper
import com.example.notifications.SpendlyReminderReceiver
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProMembershipScreen
import com.example.ui.theme.SpendlyTheme
import com.example.ui.theme.ThemeMode
import com.example.util.ConversionResult
import com.example.util.CsvUtils
import com.example.util.MoneyFormatter
import com.example.util.popularWalletCardPresets
import com.example.viewmodel.SpendlyUiState
import com.example.viewmodel.advanceBillingDate
import java.util.Calendar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpendlyAdversarialAndAuditTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        GuestLedgerStore.resetForTests(context)
        context.getSharedPreferences("spendly_notification_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        ProNudgeStore.resetForTests(context)
    }

    @Test
    fun notificationKillSwitch_disablesAlarmsReceiverAndPostedAlerts() {
        SpendlyNotificationHelper.createChannels(context)
        SpendlyNotificationHelper.syncPreferences(
            context = context,
            budgetAlertsEnabled = false,
            weeklyDigestEnabled = false,
            dailyReminderEnabled = false,
        )

        assertFalse(SpendlyNotificationHelper.isBudgetAlertsEnabled(context))
        assertFalse(SpendlyNotificationHelper.isWeeklyDigestEnabled(context))
        assertFalse(SpendlyNotificationHelper.isDailyReminderEnabled(context))

        val receiver = SpendlyReminderReceiver()
        receiver.onReceive(context, Intent(context, SpendlyReminderReceiver::class.java))

        val manager = context.getSystemService(NotificationManager::class.java)
        val shadowNm = shadowOf(manager)
        assertNull(shadowNm.getNotification(9002))

        val budgetPosted = SpendlyNotificationHelper.showBudgetAlertNotification(
            context = context,
            title = "Over limit",
            body = "Should stay silenced",
            notificationId = 8123,
        )
        assertFalse(budgetPosted)
        assertNull(shadowNm.getNotification(8123))
    }

    @Test
    fun proNudgeStore_capsAtConfigured3Or4AndSilencesInProMode() {
        assertTrue(ProNudgeStore.shouldShowAiReminder(context, isProActive = false, maxReminders = 3))
        repeat(3) {
            ProNudgeStore.recordReminderDismissed(context, maxReminders = 3)
        }
        assertFalse(ProNudgeStore.shouldShowAiReminder(context, isProActive = false, maxReminders = 3))
        assertEquals(0, ProNudgeStore.remainingReminders(context, maxReminders = 3))

        ProNudgeStore.resetForTests(context)
        repeat(3) {
            assertTrue(ProNudgeStore.shouldShowAiReminder(context, isProActive = false, maxReminders = 4))
            ProNudgeStore.recordReminderDismissed(context, maxReminders = 4)
        }
        assertTrue(ProNudgeStore.shouldShowAiReminder(context, isProActive = false, maxReminders = 4))
        ProNudgeStore.recordReminderDismissed(context, maxReminders = 4)
        assertFalse(ProNudgeStore.shouldShowAiReminder(context, isProActive = false, maxReminders = 4))

        ProNudgeStore.resetForTests(context)
        assertFalse(ProNudgeStore.shouldShowAiReminder(context, isProActive = true, maxReminders = 4))

        val (_, momEn) = ProNudgeStore.buildPersonaNudgeCopy(AiPersona.STRICT_MOM, 0, 4, isBangla = false)
        val (_, momBn) = ProNudgeStore.buildPersonaNudgeCopy(AiPersona.STRICT_MOM, 1, 4, isBangla = true)
        assertFalse(momEn.contains("Desi", ignoreCase = true))
        assertTrue(momEn.contains("Strict Mom"))
        assertTrue(momBn.contains("মা"))
    }

    @Test
    fun adversarialInputs_moneyParsingCsvInjectionAndMonthEndBilling() {
        val badAmounts = listOf(
            "", " ", "NaN", "Infinity", "-50", "1e12", "9999999999999",
            "12.345", "12..3", "$100", "abc", "10.000",
        )
        badAmounts.forEach { bad ->
            assertNull("Expected null for '$bad'", MoneyFormatter.parseMajorToMinor(bad, "USD"))
        }

        // Exact BigDecimal scaling (zero float precision drift)
        assertEquals(1999L, MoneyFormatter.parseMajorToMinor("19.99", "USD"))
        assertEquals(29L, MoneyFormatter.parseMajorToMinor("0.29", "USD"))
        assertEquals(5000L, MoneyFormatter.parseMajorToMinor("5000", "JPY"))
        assertNull(MoneyFormatter.parseMajorToMinor("10.5", "JPY"))

        // CSV formula injection defense
        assertEquals("\"'=CMD|'calc'!A0\"", CsvUtils.escapeCsvField("=CMD|'calc'!A0"))
        assertEquals("\"'+SUM(A1:A2)\"", CsvUtils.escapeCsvField("+SUM(A1:A2)"))
        assertEquals("\"'-1+1\"", CsvUtils.escapeCsvField("-1+1"))
        assertEquals("\"'@IMPORTXML()\"", CsvUtils.escapeCsvField("@IMPORTXML()"))
        assertEquals("\"'=1,2\"", CsvUtils.escapeCsvField("=1,2"))

        // Missing FX rate honesty
        assertTrue(MoneyFormatter.convertMinor(10_000L, "TRY", "USD") is ConversionResult.Unavailable)

        // Billing date month-end anchor preservation (Jan 31 -> Feb 28 -> Mar 31 / Apr 30)
        val jan31 = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 31, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val afterFeb = advanceBillingDate(jan31, BillingCycle.MONTHLY, nowMillis = jan31 + 10_000L)
        val cal = Calendar.getInstance().apply { timeInMillis = afterFeb }
        assertEquals(Calendar.FEBRUARY, cal.get(Calendar.MONTH))
        assertEquals(28, cal.get(Calendar.DAY_OF_MONTH))

        val apr1 = Calendar.getInstance().apply {
            set(2026, Calendar.APRIL, 1, 0, 0, 0)
        }.timeInMillis
        val afterApr = advanceBillingDate(jan31, BillingCycle.MONTHLY, nowMillis = apr1)
        val cal2 = Calendar.getInstance().apply { timeInMillis = afterApr }
        assertEquals(Calendar.APRIL, cal2.get(Calendar.MONTH))
        assertEquals(30, cal2.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun adminAuthorization_blocksSpoofingGuestAndUnverifiedAccounts() {
        assertFalse(AdminPolicy.isAuthorizedAdmin(null, isEmailVerified = true, isGuestMode = false))
        assertFalse(AdminPolicy.isAuthorizedAdmin("abirmahmudm11@gmail.com", isEmailVerified = false, isGuestMode = false))
        assertFalse(AdminPolicy.isAuthorizedAdmin("abirmahmudm11@gmail.com", isEmailVerified = true, isGuestMode = true))
        assertFalse(AdminPolicy.isAuthorizedAdmin("attacker@example.com", isEmailVerified = true, isGuestMode = false))
        assertFalse(AdminPolicy.isAuthorizedAdmin("toya121212x@gmail.com", isEmailVerified = true, isGuestMode = false))

        assertTrue(AdminPolicy.isAuthorizedAdmin("  ABIRMAHMUDM11@GMAIL.COM  ", isEmailVerified = true, isGuestMode = false))
        assertTrue(
            AdminPolicy.isAuthorizedAdmin(
                email = "co.admin@example.com",
                isEmailVerified = true,
                isGuestMode = false,
                dynamicAdminEmails = listOf(AdminPolicy.PRIMARY_ADMIN_EMAIL, "co.admin@example.com"),
            )
        )
    }

    @Test
    fun guestPreviewStore_seedsGlobalPreviewWorkspaceAndClearsCleanly() = runBlocking {
        val repo = SpendlyRepository(context = context, isGuestMode = true)
        val guestUid = GuestLedgerStore.GUEST_UID
        val profile = repo.observeUserProfile(guestUid).first()!!
        val accounts = repo.observeAccounts(guestUid).first()
        val transactions = repo.observeTransactions(guestUid).first()
        val budgets = repo.observeBudgets(guestUid).first()
        val subscriptions = repo.observeSubscriptions(guestUid).first()

        assertTrue(profile.onboardingComplete)
        assertTrue(profile.isPreviewDataActive)
        assertEquals(3, accounts.size)
        assertEquals(6, transactions.size)
        assertEquals(2, budgets.size)
        assertEquals(3, subscriptions.size)

        // Ensure global presets contain zero country-locked strings
        assertFalse(popularWalletCardPresets.any {
            it.id == "brac" || it.issuerName.contains("BRAC", ignoreCase = true)
        })
        assertFalse(AiPersona.STRICT_MOM.displayName.contains("Desi", ignoreCase = true))

        val wipeResult = repo.clearAllLedgerRecords(
            accountIds = accounts.map { it.id },
            transactionIds = transactions.map { it.id },
            budgetIds = budgets.map { it.id },
            subscriptionIds = subscriptions.map { it.id },
        )
        assertTrue(wipeResult.isSuccess)
        assertEquals(0, repo.observeAccounts(guestUid).first().size)
        assertEquals(0, repo.observeTransactions(guestUid).first().size)
        assertFalse(repo.observeUserProfile(guestUid).first()!!.isPreviewDataActive)

        val restoreResult = repo.restoreGuestPreviewWorkspace()
        assertTrue(restoreResult.isSuccess)
        assertEquals(3, repo.observeAccounts(guestUid).first().size)
        assertTrue(repo.observeUserProfile(guestUid).first()!!.isPreviewDataActive)
    }

    @Test
    fun appleProPaywall_rendersCloseXWithoutFreeComparisonCard() {
        var dismissed = false
        composeTestRule.setContent {
            SpendlyTheme(themeMode = ThemeMode.DARK) {
                ProMembershipScreen(
                    proState = ProEntitlementUiState(
                        connectionStatus = BillingConnectionStatus.READY,
                        isProActive = false,
                        availablePlans = listOf(
                            ProPlanOffer(
                                productId = SpendlyBillingProducts.PRO_YEARLY,
                                basePlanId = "yearly-base",
                                title = "Spendly Pro Annual",
                                subtitle = "Automatic yearly renewal",
                                billingPeriodLabel = "per year",
                                formattedPrice = "$29.99",
                                offerToken = "tok_y",
                                isFromPlayStore = true,
                            )
                        ),
                    ),
                    onNavigateBack = { dismissed = true },
                    onSubscribe = {},
                    onRefreshPurchases = {},
                    onManageInPlayStore = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pro_dismiss_button").assertIsDisplayed().performClick()
        assertTrue(dismissed)

        composeTestRule.onAllNodesWithTag("pro_tier_comparison_card").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("FREE TIER").assertCountEquals(0)
        composeTestRule.onNodeWithTag("pro_membership_list").performScrollToNode(hasTestTag("pro_subscribe_button"))
        composeTestRule.onNodeWithTag("pro_subscribe_button").assertIsDisplayed()
    }

    @Test
    fun homeAndAiCoach_nudgeDismissCapAndTabletDarkModeRender() {
        var clearedPreview by mutableStateOf(false)
        val sampleState = SpendlyUiState(
            isLoading = false,
            profileName = "Guest Preview",
            defaultCurrencyCode = "USD",
            themeMode = ThemeMode.DARK,
            isPreviewDataActive = true,
            publicAppConfig = PublicAppConfig(proReminderMaxCount = 3),
            accountSummaries = listOf(
                AccountSummary(
                    account = AccountRecord(
                        id = "acc_1",
                        name = "Sapphire Card",
                        type = AccountType.CREDIT_CARD,
                        institutionName = "Chase",
                        cardNetwork = "VISA",
                        lastFour = "4242",
                        currencyCode = "USD",
                        openingBalanceMinor = 120_000L,
                    ),
                    calculatedBalanceMinor = 120_000L,
                    convertedBaseMinor = 120_000L,
                    transactionCount = 2,
                )
            ),
        )

        composeTestRule.setContent {
            SpendlyTheme(themeMode = ThemeMode.DARK) {
                Box(modifier = Modifier.width(900.dp).height(900.dp)) {
                    HomeScreen(
                        uiState = sampleState.copy(isPreviewDataActive = !clearedPreview),
                        onSelectPeriod = {},
                        onSelectHomeFilter = {},
                        onToggleTheme = {},
                        onTogglePrivacy = {},
                        onOpenSettings = {},
                        onAddExpense = {},
                        onAddIncome = {},
                        onAddTransfer = {},
                        onQuickLogExpense = { _, _, _, _, _ -> },
                        onViewAllTransactions = {},
                        onManageAccounts = {},
                        onOpenReports = {},
                        onOpenAccountDetail = {},
                        onOpenBudgets = {},
                        onOpenTransactionDetail = {},
                        isProActive = false,
                        onClearPreviewData = { clearedPreview = true },
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_preview_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_ai_pro_nudge").performScrollTo().assertIsDisplayed()

        repeat(3) {
            composeTestRule.onNodeWithTag("home_ai_pro_nudge_dismiss").performScrollTo().performClick()
            composeTestRule.waitForIdle()
        }
        composeTestRule.onAllNodesWithTag("home_ai_pro_nudge").assertCountEquals(0)

        composeTestRule.onNodeWithTag("home_clear_preview_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(clearedPreview)
    }

    @Test
    fun adminConsole_publishesExpandedConfigWithAiQuotaAndNudgeCap() {
        var savedConfig: PublicAppConfig? = null
        val adminUiState = SpendlyUiState(
            isLoading = false,
            userEmail = AdminPolicy.PRIMARY_ADMIN_EMAIL,
            isAdmin = true,
            publicAppConfig = PublicAppConfig(freeDailyAiLimit = 8, proReminderMaxCount = 4),
        )
        composeTestRule.setContent {
            SpendlyTheme(themeMode = ThemeMode.LIGHT) {
                AdminConsoleScreen(
                    uiState = adminUiState,
                    onNavigateBack = {},
                    onSavePublicAppConfig = { savedConfig = it },
                    onSaveAdminConfig = {},
                    onClearPersonalLedger = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_console_list").performScrollToNode(hasTestTag("admin_ai_limit_inc"))
        composeTestRule.onNodeWithTag("admin_ai_limit_inc").performClick()
        composeTestRule.onNodeWithTag("admin_nudge_cap_3").performClick()
        composeTestRule.onNodeWithTag("admin_console_list").performScrollToNode(hasTestTag("admin_save_public_button"))
        composeTestRule.onNodeWithTag("admin_save_public_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(9, savedConfig?.freeDailyAiLimit)
        assertEquals(3, savedConfig?.proReminderMaxCount)
        assertTrue(savedConfig?.walletBridgeEnabled == true)
        assertTrue(savedConfig?.subscriptionsFeatureEnabled == true)
    }

    @Test
    fun aiCoachScreen_displaysPersonaNudgeAndStrictMomWithoutDesiText() {
        composeTestRule.setContent {
            SpendlyTheme(themeMode = ThemeMode.DARK) {
                AiCoachScreen(
                    ledgerState = SpendlyUiState(
                        isLoading = false,
                        publicAppConfig = PublicAppConfig(proReminderMaxCount = 4),
                    ),
                    aiState = SpendlyAiUiState(
                        selectedPersona = AiPersona.STRICT_MOM,
                        quotaState = AiQuotaState(dailyFreeLimit = 8, usedToday = 0, isProActive = false),
                    ),
                    isProActive = false,
                    onNavigateBack = {},
                    onSelectPersona = {},
                    onSelectMood = {},
                    onSelectLanguage = {},
                    onSendPrompt = {},
                    onRetryLastPrompt = {},
                    onClearHistory = {},
                    onRunLedgerAudit = {},
                    onAskTutorial = {},
                    onOpenDestination = {},
                    onExecuteAction = { _, _ -> },
                    onOpenProMembership = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_pro_nudge_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Strict Mom (মা)").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Desi Mom (মা)").assertCountEquals(0)

        composeTestRule.onNodeWithTag("ai_pro_nudge_dismiss").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("AI Reminder 2 of 4").assertIsDisplayed()
    }
}
