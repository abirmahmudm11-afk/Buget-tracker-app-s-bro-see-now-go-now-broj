package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.model.AccountRecord
import com.example.model.AccountType
import com.example.model.AdminConfigRecord
import com.example.model.AdminPolicy
import com.example.model.BillingCycle
import com.example.model.BudgetRecord
import com.example.model.BudgetScope
import com.example.model.HomeTransactionFilter
import com.example.model.MonthPeriod
import com.example.model.PublicAppConfig
import com.example.model.SubscriptionRecord
import com.example.model.SubscriptionStatus
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.model.UserProfileRecord
import com.example.ui.components.QuickExpenseModalSheet
import com.example.ui.screens.AccountDetailScreen
import com.example.ui.screens.AccountFormSheet
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AddTransactionScreen
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImportExportScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.OnboardingScreen
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.example.billing.BillingConnectionStatus
import com.example.billing.ProEntitlementUiState
import com.example.billing.ProPlanOffer
import com.example.billing.SpendlyBillingProducts
import com.example.model.ReportPeriod
import com.example.ai.AiActionProposal
import com.example.ai.AiActionType
import com.example.ai.AiChatMessage
import com.example.ai.AiConversationMood
import com.example.ai.AiGenerationState
import com.example.ai.AiPersona
import com.example.ai.AiQuotaState
import com.example.ai.SpendlyAiUiState
import com.example.ui.components.SpendlyBottomNavigationBar
import com.example.ui.components.SpendlyTopTab
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.ProMembershipScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsDetailScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.theme.SpendlyTheme
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.SpendlyUiState
import com.example.viewmodel.computeSpendlyUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpendlyUiFlowsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleUiState(
        currencyCode: String = "USD",
        accounts: List<AccountRecord> = listOf(
            AccountRecord(
                id = "acc_checking",
                name = "Summit Checking",
                type = AccountType.BANK_ACCOUNT,
                institutionName = "Summit",
                currencyCode = currencyCode,
                openingBalanceMinor = 250_000L,
            ),
            AccountRecord(
                id = "acc_jpy",
                name = "Tokyo Travel Card",
                type = AccountType.DEBIT_CARD,
                institutionName = "MUFG",
                lastFour = "4412",
                currencyCode = "JPY",
                openingBalanceMinor = 50_000L,
            ),
        ),
        transactions: List<TransactionRecord> = listOf(
            TransactionRecord(
                id = "tx_1",
                type = TransactionType.EXPENSE,
                amountMinor = 2_450L,
                currencyCode = currencyCode,
                accountId = "acc_checking",
                categoryId = "cat_groceries",
                description = "Organic Market",
                merchant = "Whole Foods",
                dateMillis = System.currentTimeMillis(),
            ),
        ),
        budgets: List<BudgetRecord> = emptyList(),
        subscriptions: List<SubscriptionRecord> = emptyList(),
        userEmail: String = "",
        isEmailVerified: Boolean = false,
        isGuestMode: Boolean = false,
        adminConfig: AdminConfigRecord? = null,
    ): SpendlyUiState {
        return computeSpendlyUiState(
            profile = UserProfileRecord(
                userId = "user_test",
                profileName = "Alex Morgan",
                defaultCurrencyCode = currencyCode,
                onboardingComplete = true,
            ),
            accounts = accounts,
            transactions = transactions,
            budgets = budgets,
            subscriptions = subscriptions,
            adminConfig = adminConfig,
            userEmail = userEmail,
            isEmailVerified = isEmailVerified,
            isGuestMode = isGuestMode,
            selectedPeriod = MonthPeriod.current(),
        )
    }

    @Test
    fun authScreen_rendersCapabilitiesAndDismissesErrorBanner() {
        var guestEntered = false
        composeTestRule.setContent {
            SpendlyTheme {
                AuthScreen(
                    onAuthSuccess = {},
                    onContinueAsGuest = { guestEntered = true },
                    enableAutoSignIn = false,
                    initialError = "Sign-in was cancelled. Tap Continue with Google to retry.",
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("auth_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("guest_sign_in_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_error_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sign-in was cancelled. Tap Continue with Google to retry.").assertIsDisplayed()

        composeTestRule.onNodeWithTag("auth_error_dismiss").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("auth_error_banner").assertDoesNotExist()

        composeTestRule.onNodeWithTag("guest_sign_in_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(guestEntered)
    }

    @Test
    fun onboardingScreen_switchesLanguageAndConfirmsCleanLedger() {
        var capturedCurrency = ""
        var capturedLanguage = ""

        composeTestRule.setContent {
            SpendlyTheme {
                OnboardingScreen(
                    initialCurrencyCode = "USD",
                    initialLanguage = "English",
                    onGetStarted = { cur, lang ->
                        capturedCurrency = cur
                        capturedLanguage = lang
                    },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("onboarding_sample_switch").assertDoesNotExist()
        composeTestRule.onNodeWithTag("onboarding_language_selector").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_lang_option_1").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("onboarding_get_started").performClick()
        composeTestRule.waitForIdle()

        assertEquals("USD", capturedCurrency)
        assertEquals("বাংলা (Bangla)", capturedLanguage)
    }

    @Test
    fun homeScreen_togglesPrivacyAndSwitchesFilters() {
        var privacyToggled = false
        var selectedFilter: HomeTransactionFilter? = null

        composeTestRule.setContent {
            SpendlyTheme {
                HomeScreen(
                    uiState = sampleUiState(),
                    onSelectPeriod = {},
                    onSelectHomeFilter = { selectedFilter = it },
                    onToggleTheme = {},
                    onTogglePrivacy = { privacyToggled = true },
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
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_privacy_toggle").performClick()
        composeTestRule.onNodeWithTag("home_filter_expense").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(privacyToggled)
        assertEquals(HomeTransactionFilter.EXPENSE, selectedFilter)
    }

    @Test
    fun quickExpenseModalSheet_validatesBlankAmountAndSubmitsQuickChip() {
        var savedMinor: Long? = null
        var savedNote: String? = null

        composeTestRule.setContent {
            SpendlyTheme {
                QuickExpenseModalSheet(
                    uiState = sampleUiState(),
                    onDismiss = {},
                    onSaveExpense = { amountMinor, _, _, _, note ->
                        savedMinor = amountMinor
                        savedNote = note
                    },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_expense_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Enter an amount greater than zero").assertIsDisplayed()
        assertEquals(null, savedMinor)

        composeTestRule.onNodeWithTag("quick_expense_chip_10").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("quick_expense_note_input").performScrollTo().performTextInput("Espresso")
        composeTestRule.onNodeWithTag("quick_expense_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(1000L, savedMinor)
        assertEquals("Espresso", savedNote)
    }

    @Test
    fun addTransactionScreen_validatesBlankSubmitAndSubmitsJpyQuickChip() {
        var savedAmountMinor: Long? = null
        var savedCurrency: String? = null
        var savedDesc: String? = null

        composeTestRule.setContent {
            SpendlyTheme {
                AddTransactionScreen(
                    uiState = sampleUiState(),
                    initialType = TransactionType.EXPENSE,
                    initialAccountId = "acc_checking",
                    editingTransaction = null,
                    onNavigateBack = {},
                    onCreateAccountFirst = {},
                    onSaveTransaction = { _, _, amountMinor, currencyCode, _, _, _, description, _, _, _ ->
                        savedAmountMinor = amountMinor
                        savedCurrency = currencyCode
                        savedDesc = description
                    },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("save_transaction_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Enter an amount greater than zero").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add a short description").assertIsDisplayed()
        assertEquals(null, savedAmountMinor)

        composeTestRule.onNodeWithTag("pick_acc_acc_jpy").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tx_quick_chip_10").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("tx_amount_input").assertTextContains("10")
        composeTestRule.onNodeWithTag("tx_description_input").performScrollTo().performTextInput("Shinjuku Ramen")
        composeTestRule.onNodeWithTag("save_transaction_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(10L, savedAmountMinor)
        assertEquals("JPY", savedCurrency)
        assertEquals("Shinjuku Ramen", savedDesc)
    }

    @Test
    fun budgetsScreen_editingJpyBudgetDisplaysWholeNumberAndDeletesCleanly() {
        val period = MonthPeriod.current()
        val jpyBudget = BudgetRecord(
            id = "bud_jpy",
            name = "Tokyo Overall",
            scope = BudgetScope.OVERALL,
            categoryId = null,
            limitMinor = 50_000L,
            currencyCode = "JPY",
            year = period.year,
            month = period.month,
        )
        var deletedId: String? = null

        composeTestRule.setContent {
            SpendlyTheme {
                BudgetsScreen(
                    uiState = sampleUiState(currencyCode = "JPY", budgets = listOf(jpyBudget)),
                    onSelectPeriod = {},
                    onSaveBudget = { _, _, _, _, _, _, _ -> },
                    onDeleteBudget = { deletedId = it },
                    onOpenTransactionDetail = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("budget_card_bud_jpy").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("budget_limit_input").assertTextContains("50000")
        composeTestRule.onNodeWithTag("budget_remove_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("bud_jpy", deletedId)
    }

    @Test
    fun accountDetailScreen_deleteConfirmNavigatesBackExactlyOnce() {
        var state by mutableStateOf(sampleUiState())
        var navigateBackCount = 0

        composeTestRule.setContent {
            SpendlyTheme {
                AccountDetailScreen(
                    accountId = "acc_checking",
                    uiState = state,
                    onNavigateBack = { navigateBackCount++ },
                    onSaveAccount = { id, _, _, _, _, _, _, _, _, _ -> id ?: "acc_checking" },
                    onToggleArchive = {},
                    onDeleteAccount = { deletedId ->
                        state = computeSpendlyUiState(
                            profile = UserProfileRecord(defaultCurrencyCode = "USD", onboardingComplete = true),
                            accounts = state.accounts.filterNot { it.id == deletedId },
                            transactions = emptyList(),
                            budgets = emptyList(),
                        )
                    },
                    onRecordTransactionForAccount = {},
                    onOpenTransactionDetail = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("account_detail_delete").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("account_delete_confirm_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, navigateBackCount)
    }

    @Test
    fun accountFormSheet_validatesNicknameAndLastFourDigits() {
        var saveCalled = false

        composeTestRule.setContent {
            SpendlyTheme {
                AccountFormSheet(
                    initialCurrency = "USD",
                    editingAccount = null,
                    onDismiss = {},
                    onSave = { _, _, _, _, _, _, _, _, _ ->
                        saveCalled = true
                        "acc_new"
                    },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("account_last_four_input").performScrollTo().performTextInput("12")
        composeTestRule.onNodeWithTag("save_account_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Enter an account name").assertIsDisplayed()
        composeTestRule.onNodeWithText("Enter exactly 4 digits or leave blank").assertIsDisplayed()
        assertFalse(saveCalled)
    }

    @Test
    fun categoriesScreen_rejectsDuplicateCategoryName() {
        var addedCategoryName: String? = null

        composeTestRule.setContent {
            SpendlyTheme {
                CategoriesScreen(
                    uiState = sampleUiState(),
                    onNavigateBack = {},
                    onAddCategory = { name, _, _ -> addedCategoryName = name },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("cat_add_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cat_name_input").performTextInput("Groceries")
        composeTestRule.onNodeWithTag("cat_save_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("A expense category named \"Groceries\" already exists").assertIsDisplayed()
        assertEquals(null, addedCategoryName)
    }

    @Test
    fun importExportScreen_previewsCsvCountsAndBackStepReturnsToStepOne() {
        val sampleCsv = """
            Date,Description,Amount,Type
            2026-11-18,Blue Bottle Coffee,6.75,Expense
            2026-11-17,City Metro Transit Pass,34.00,Expense
            2026-11-15,Bi-weekly Payroll Deposit,4850.00,Income
            2026-11-14,Invalid Zero Entry,0.00,Expense
        """.trimIndent()

        composeTestRule.setContent {
            SpendlyTheme {
                ImportExportScreen(
                    uiState = sampleUiState(),
                    onNavigateBack = {},
                    isDuplicateCandidate = { _, _, _, _ -> false },
                    onCommitCsvImport = { _, _, _ -> 3 },
                    initialCsvText = sampleCsv,
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("csv_preview_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Preview: 3 ready • 0 duplicate(s) skipped • 1 error(s)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("csv_back_step_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("csv_preview_button").assertIsDisplayed()
    }

    @Test
    fun settingsProfile_rejectsBlankNameAndSignOutConfirms() {
        var savedName: String? = null
        var navigatedBack = false
        var signedOut = false

        composeTestRule.setContent {
            SpendlyTheme {
                SettingsDetailScreen(
                    section = "profile",
                    uiState = sampleUiState(),
                    onNavigateBack = { navigatedBack = true },
                    onSetThemeMode = {},
                    onSetLanguage = {},
                    onUpdatePreferences = { name, _, _, _ -> savedName = name },
                    onSignOut = { signedOut = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_name_input").performTextClearance()
        composeTestRule.onNodeWithTag("profile_save_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Enter a display name").assertIsDisplayed()
        assertEquals(null, savedName)
        assertFalse(navigatedBack)

        composeTestRule.onNodeWithTag("profile_sign_out_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sign_out_confirm_button").performClick()
        composeTestRule.waitForIdle()

        assertTrue(signedOut)
    }

    @Test
    fun moreScreen_signOutDialogInvokesCallbackAndHidesAdminForNonAdmin() {
        var signedOut = false

        composeTestRule.setContent {
            SpendlyTheme {
                MoreScreen(
                    uiState = sampleUiState(
                        userEmail = "regular@example.com",
                        isEmailVerified = true,
                        isGuestMode = false,
                    ),
                    onNavigateAccounts = {},
                    onNavigateReports = {},
                    onNavigateCategories = {},
                    onNavigateImportExport = {},
                    onNavigateCurrency = {},
                    onNavigateSettingsDetail = {},
                    onSignOut = { signedOut = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("more_preview_data_switch").assertDoesNotExist()
        composeTestRule.onNodeWithTag("more_admin_console").assertDoesNotExist()

        composeTestRule.onNodeWithTag("more_sign_out").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("more_sign_out_confirm").performClick()
        composeTestRule.waitForIdle()

        assertTrue(signedOut)
    }

    @Test
    fun moreScreen_showsAdminConsoleForVerifiedPrimaryAdmin() {
        var adminOpened = false

        composeTestRule.setContent {
            SpendlyTheme {
                MoreScreen(
                    uiState = sampleUiState(
                        userEmail = AdminPolicy.PRIMARY_ADMIN_EMAIL,
                        isEmailVerified = true,
                        isGuestMode = false,
                    ),
                    onNavigateAccounts = {},
                    onNavigateReports = {},
                    onNavigateCategories = {},
                    onNavigateImportExport = {},
                    onNavigateCurrency = {},
                    onNavigateSettingsDetail = {},
                    onNavigateAdmin = { adminOpened = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("more_admin_console").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(adminOpened)
    }

    @Test
    fun subscriptionsScreen_validatesFormAndLogsPayment() {
        var savedName: String? = null
        var savedMinor: Long? = null
        var paidSubId: String? = null

        val existingSub = SubscriptionRecord(
            id = "sub_cloud",
            name = "Cloud Drive",
            merchant = "Workspace",
            amountMinor = 999L,
            currencyCode = "USD",
            billingCycle = BillingCycle.MONTHLY,
            nextBillingDateMillis = System.currentTimeMillis() + 86_400_000L,
            accountId = "acc_checking",
            status = SubscriptionStatus.ACTIVE,
        )

        composeTestRule.setContent {
            SpendlyTheme {
                SubscriptionsScreen(
                    uiState = sampleUiState(subscriptions = listOf(existingSub)),
                    onNavigateBack = {},
                    onSaveSubscription = { _, name, _, amountMinor, _, _, _, _, _, _, _, _, _ ->
                        savedName = name
                        savedMinor = amountMinor
                    },
                    onToggleStatus = {},
                    onRecordPayment = { paidSubId = it },
                    onDeleteSubscription = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("sub_pay_sub_cloud").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("sub_cloud", paidSubId)

        composeTestRule.onNodeWithTag("subscriptions_add_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("sub_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Enter a subscription name").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Enter an amount greater than zero").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("sub_name_input").performScrollTo().performTextInput("Music Plus")
        composeTestRule.onNodeWithTag("sub_amount_input").performScrollTo().performTextInput("12.50")
        composeTestRule.onNodeWithTag("sub_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("Music Plus", savedName)
        assertEquals(1250L, savedMinor)
    }

    @Test
    fun subscriptionsScreen_quickAddPresetPrefillsAndSaves() {
        var savedName: String? = null
        var savedMinor: Long? = null

        composeTestRule.setContent {
            SpendlyTheme {
                SubscriptionsScreen(
                    uiState = sampleUiState(),
                    onNavigateBack = {},
                    onSaveSubscription = { _, name, _, amountMinor, _, _, _, _, _, _, _, _, _ ->
                        savedName = name
                        savedMinor = amountMinor
                    },
                    onToggleStatus = {},
                    onRecordPayment = {},
                    onDeleteSubscription = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("subscriptions_list")
            .performScrollToNode(hasTestTag("sub_templates_section"))
        composeTestRule.onNodeWithTag("sub_template_spotify").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("sub_name_input").assertTextContains("Spotify")
        composeTestRule.onNodeWithTag("sub_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("Spotify", savedName)
        assertEquals(1199L, savedMinor)
    }

    @Test
    fun adminConsoleScreen_blocksUnauthorizedAndPublishesForVerifiedAdmin() {
        var isAdminState by mutableStateOf(false)
        var publishedConfig: PublicAppConfig? = null

        composeTestRule.setContent {
            SpendlyTheme {
                AdminConsoleScreen(
                    uiState = if (isAdminState) {
                        sampleUiState(
                            userEmail = AdminPolicy.PRIMARY_ADMIN_EMAIL,
                            isEmailVerified = true,
                            isGuestMode = false,
                        )
                    } else {
                        sampleUiState(
                            userEmail = "guest@example.com",
                            isEmailVerified = true,
                            isGuestMode = true,
                        )
                    },
                    onNavigateBack = {},
                    onSavePublicAppConfig = { publishedConfig = it },
                    onSaveAdminConfig = {},
                    onClearPersonalLedger = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_access_denied").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_public_config_card").assertDoesNotExist()

        isAdminState = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_operator_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_announcement_title_input").performScrollTo().performTextInput("Maintenance Notice")
        composeTestRule.onNodeWithTag("admin_console_list").performScrollToNode(hasTestTag("admin_save_public_button"))
        composeTestRule.onNodeWithTag("admin_save_public_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Maintenance Notice", publishedConfig?.announcementTitle)
    }

    @Test
    fun proMembershipScreen_displaysLivePlayPlansAndHandlesSubscribeAndRestore() {
        var subscribedProductId: String? = null
        var restoreClicked = false
        var manageClicked = false

        val livePlans = listOf(
            ProPlanOffer(
                productId = SpendlyBillingProducts.PRO_YEARLY,
                basePlanId = "annual-base",
                offerToken = "offer_tok_yearly",
                title = "Spendly Pro Annual",
                subtitle = "Auto-renews yearly via Google Play",
                billingPeriodLabel = "per year",
                formattedPrice = "$39.99",
                freeTrialLabel = "Free trial included",
                isFromPlayStore = true,
            ),
            ProPlanOffer(
                productId = SpendlyBillingProducts.PRO_MONTHLY,
                basePlanId = "monthly-base",
                offerToken = "offer_tok_monthly",
                title = "Spendly Pro Monthly",
                subtitle = "Auto-renews monthly via Google Play",
                billingPeriodLabel = "per month",
                formattedPrice = "$4.99",
                isFromPlayStore = true,
            ),
        )

        composeTestRule.setContent {
            SpendlyTheme {
                ProMembershipScreen(
                    proState = ProEntitlementUiState(
                        connectionStatus = BillingConnectionStatus.READY,
                        isProActive = false,
                        availablePlans = livePlans,
                    ),
                    onNavigateBack = {},
                    onSubscribe = { subscribedProductId = it.productId },
                    onRefreshPurchases = { restoreClicked = true },
                    onManageInPlayStore = { manageClicked = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pro_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pro_membership_list")
            .performScrollToNode(hasTestTag("pro_plan_${SpendlyBillingProducts.PRO_MONTHLY}"))
        composeTestRule.onNodeWithTag("pro_plan_${SpendlyBillingProducts.PRO_MONTHLY}").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pro_membership_list")
            .performScrollToNode(hasTestTag("pro_subscribe_button"))
        composeTestRule.onNodeWithTag("pro_subscribe_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(SpendlyBillingProducts.PRO_MONTHLY, subscribedProductId)

        composeTestRule.onNodeWithTag("pro_restore_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(restoreClicked)

        composeTestRule.onNodeWithTag("pro_membership_list")
            .performScrollToNode(hasTestTag("pro_footer_manage_play"))
        composeTestRule.onNodeWithTag("pro_footer_manage_play").performClick()
        composeTestRule.waitForIdle()
        assertTrue(manageClicked)
    }

    @Test
    fun proMembershipScreen_switchesBetweenUnavailableAndActiveProStates() {
        var isPro by mutableStateOf(false)
        var retryClicked = false

        composeTestRule.setContent {
            SpendlyTheme {
                ProMembershipScreen(
                    proState = if (isPro) {
                        ProEntitlementUiState(
                            connectionStatus = BillingConnectionStatus.READY,
                            isProActive = true,
                            activeProductId = SpendlyBillingProducts.PRO_YEARLY,
                            isAutoRenewing = true,
                            orderId = "GPA.3333-4137-0319-36762",
                        )
                    } else {
                        ProEntitlementUiState(
                            connectionStatus = BillingConnectionStatus.UNAVAILABLE,
                            isProActive = false,
                        )
                    },
                    onNavigateBack = {},
                    onSubscribe = {},
                    onRefreshPurchases = { retryClicked = true },
                    onManageInPlayStore = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pro_membership_list")
            .performScrollToNode(hasTestTag("pro_unavailable_banner"))
        composeTestRule.onNodeWithTag("pro_unavailable_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pro_membership_list")
            .performScrollToNode(hasTestTag("pro_retry_billing_button"))
        composeTestRule.onNodeWithTag("pro_retry_billing_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(retryClicked)

        isPro = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pro_membership_list").performScrollToIndex(0)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("PRO ACTIVE").assertIsDisplayed()
        composeTestRule.onNodeWithText("GPA.3333-4137-0319-36762").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pro_manage_play_button").assertIsDisplayed()
    }

    @Test
    fun homeScreen_opensProMembershipFromMastheadBadge() {
        var homeProOpened = false

        composeTestRule.setContent {
            SpendlyTheme {
                HomeScreen(
                    uiState = sampleUiState(),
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
                    onOpenProMembership = { homeProOpened = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_pro_badge").performClick()
        composeTestRule.waitForIdle()
        assertTrue(homeProOpened)
    }

    @Test
    fun moreScreen_opensProMembershipFromMembershipRow() {
        var moreProOpened = false

        composeTestRule.setContent {
            SpendlyTheme {
                MoreScreen(
                    uiState = sampleUiState(),
                    onNavigateAccounts = {},
                    onNavigateReports = {},
                    onNavigateCategories = {},
                    onNavigateImportExport = {},
                    onNavigateCurrency = {},
                    onNavigateSettingsDetail = {},
                    onNavigateProMembership = { moreProOpened = true },
                    isProActive = true,
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("more_pro_membership").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(moreProOpened)
    }

    @Test
    fun accountFormSheet_createsRealCardWithPresetLastFourAndValidThru() {
        var capturedName = ""
        var capturedType: AccountType? = null
        var capturedNetwork = ""
        var capturedLastFour = ""
        var capturedBalanceMinor = 0L

        composeTestRule.setContent {
            SpendlyTheme {
                AccountFormSheet(
                    initialCurrency = "USD",
                    editingAccount = null,
                    onDismiss = {},
                    onSave = { name, type, _, network, lastFour, _, openingMinor, _, _ ->
                        capturedName = name
                        capturedType = type
                        capturedNetwork = network
                        capturedLastFour = lastFour
                        capturedBalanceMinor = openingMinor
                        "acc_real_mc"
                    },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("card_setup_preset_mc_credit").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("account_name_input").performScrollTo().performTextInput("Platinum Everyday")
        composeTestRule.onNodeWithTag("account_last_four_input").performScrollTo().performTextInput("8821")
        composeTestRule.onNodeWithTag("account_valid_thru_input").performScrollTo().performTextInput("0829")
        composeTestRule.onNodeWithTag("account_opening_balance_input").performScrollTo().performTextClearance()
        composeTestRule.onNodeWithTag("account_opening_balance_input").performScrollTo().performTextInput("125.50")
        composeTestRule.onNodeWithTag("save_account_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("Platinum Everyday", capturedName)
        assertEquals(AccountType.CREDIT_CARD, capturedType)
        assertEquals("Mastercard", capturedNetwork)
        assertEquals("8821", capturedLastFour)
        assertEquals(12_550L, capturedBalanceMinor)
    }

    @Test
    fun homeScreen_logsExpenseDirectlyFromSelectedWalletCard() {
        var loggedAccountId: String? = null
        var loggedMinor: Long? = null

        composeTestRule.setContent {
            SpendlyTheme {
                HomeScreen(
                    uiState = sampleUiState(),
                    onSelectPeriod = {},
                    onSelectHomeFilter = {},
                    onToggleTheme = {},
                    onTogglePrivacy = {},
                    onOpenSettings = {},
                    onAddExpense = {},
                    onAddIncome = {},
                    onAddTransfer = {},
                    onQuickLogExpense = { amountMinor, _, _, accountId, _ ->
                        loggedMinor = amountMinor
                        loggedAccountId = accountId
                    },
                    onViewAllTransactions = {},
                    onManageAccounts = {},
                    onOpenReports = {},
                    onOpenAccountDetail = {},
                    onOpenBudgets = {},
                    onOpenTransactionDetail = {},
                    onSaveAccount = { _, _, _, _, _, _, _, _, _, _ -> "acc_new" },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_wallet_deck").performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_wallet_spend_acc_checking").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_expense_card_chip_acc_jpy").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("quick_expense_chip_25").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("quick_expense_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("acc_jpy", loggedAccountId)
        assertEquals(25L, loggedMinor)
    }

    @Test
    fun accountsScreen_rendersGoogleWalletBridgeAndOpensScanSheetSafely() {
        composeTestRule.setContent {
            SpendlyTheme {
                AccountsScreen(
                    uiState = sampleUiState(),
                    onNavigateBack = {},
                    onOpenAccountDetail = {},
                    onSaveAccount = { _, _, _, _, _, _, _, _, _, _ -> "acc_new" },
                    onLogExpenseForAccount = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("accounts_list")
            .performScrollToNode(hasTestTag("google_wallet_bridge_card"))
        composeTestRule.onNodeWithTag("google_wallet_bridge_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("accounts_add_via_scan_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("accounts_open_google_wallet_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("accounts_add_via_scan_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("wallet_card_import_section").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("scan_physical_card_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_google_wallet_button").assertIsDisplayed()
    }

    @Test
    fun accountFormSheet_handlesUnavailablePlayServicesCardScanGracefully() {
        composeTestRule.setContent {
            SpendlyTheme {
                AccountFormSheet(
                    initialCurrency = "USD",
                    editingAccount = null,
                    onDismiss = {},
                    onSave = { _, _, _, _, _, _, _, _, _ -> "acc_new" },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("scan_physical_card_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("scan_card_status_banner").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun subscriptionsScreen_showsProMembershipHubAndNavigatesToProPlans() {
        var openedPro = false

        composeTestRule.setContent {
            SpendlyTheme(themeMode = ThemeMode.DARK) {
                SubscriptionsScreen(
                    uiState = sampleUiState(),
                    onNavigateBack = {},
                    onSaveSubscription = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onToggleStatus = {},
                    onRecordPayment = {},
                    onDeleteSubscription = {},
                    proState = ProEntitlementUiState(isProActive = false),
                    onOpenProMembership = { openedPro = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("sub_pro_membership_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sub_open_pro_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(openedPro)
    }

    @Test
    fun bottomNavigation_rendersAllFiveTabsIncludingSubsAcrossLightAndDark() {
        var selectedTab by mutableStateOf<SpendlyTopTab?>(null)
        var themeMode by mutableStateOf(ThemeMode.LIGHT)

        composeTestRule.setContent {
            SpendlyTheme(themeMode = themeMode) {
                SpendlyBottomNavigationBar(
                    currentRoute = SpendlyTopTab.SUBSCRIPTIONS.route,
                    onSelectTab = { selectedTab = it },
                    onAddClick = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        for (mode in listOf(ThemeMode.LIGHT, ThemeMode.DARK)) {
            themeMode = mode
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("nav_home").assertIsDisplayed()
            composeTestRule.onNodeWithTag("nav_activity").assertIsDisplayed()
            composeTestRule.onNodeWithTag("home_fab_log_expense").assertIsDisplayed()
            composeTestRule.onNodeWithTag("nav_subscriptions").assertIsDisplayed()
            composeTestRule.onNodeWithTag("nav_budgets").assertIsDisplayed()
            composeTestRule.onNodeWithTag("nav_more").assertIsDisplayed()
        }

        composeTestRule.onNodeWithTag("nav_subscriptions").performClick()
        composeTestRule.waitForIdle()
        assertEquals(SpendlyTopTab.SUBSCRIPTIONS, selectedTab)
    }

    @Test
    fun accountFormSheet_walletIssuerPresetAndClipboardPastePrefillMaskedCard() {
        var savedInstitution = ""
        var savedNetwork = ""
        var savedLastFour = ""

        composeTestRule.setContent {
            val clipboard = LocalClipboardManager.current
            clipboard.setText(AnnotatedString("Visa ••4821 12/28"))
            SpendlyTheme(themeMode = ThemeMode.DARK) {
                AccountFormSheet(
                    initialCurrency = "USD",
                    editingAccount = null,
                    onDismiss = {},
                    onSave = { _, _, institution, network, lastFour, _, _, _, _ ->
                        savedInstitution = institution
                        savedNetwork = network
                        savedLastFour = lastFour
                        "acc_wallet"
                    },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pick_card_photo_button").performScrollTo()
        composeTestRule.onNodeWithTag("wallet_issuer_preset_chase").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("paste_wallet_card_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("scan_card_status_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("account_institution_input").performScrollTo().assertTextContains("Chase")
        composeTestRule.onNodeWithTag("save_account_button").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals("Chase", savedInstitution)
        assertEquals("Visa", savedNetwork)
        assertEquals("4821", savedLastFour)
    }

    @Test
    fun allScreens_allPrimaryAndSecondaryButtonsDisplayed_inLightTheme() {
        verifyAllScreensAndButtonsForTheme(ThemeMode.LIGHT)
    }

    @Test
    fun allScreens_allPrimaryAndSecondaryButtonsDisplayed_inDarkTheme() {
        verifyAllScreensAndButtonsForTheme(ThemeMode.DARK)
    }

    private fun verifyAllScreensAndButtonsForTheme(themeMode: ThemeMode) {
        var screenStep by mutableStateOf(0)
        val uiState = sampleUiState().let { base ->
            base.copy(
                subscriptions = listOf(
                    SubscriptionRecord(
                        id = "sub_1",
                        name = "Spotify",
                        merchant = "Spotify AB",
                        amountMinor = 1_199L,
                        currencyCode = "USD",
                        billingCycle = BillingCycle.MONTHLY,
                        nextBillingDateMillis = System.currentTimeMillis() + 86_400_000L * 3,
                        accountId = "acc_checking",
                    )
                ),
                budgets = listOf(
                    BudgetRecord(
                        id = "b_1",
                        name = "Overall",
                        scope = BudgetScope.OVERALL,
                        limitMinor = 100_000L,
                        currencyCode = "USD",
                        year = base.selectedPeriod.year,
                        month = base.selectedPeriod.month,
                    )
                ),
            )
        }

        composeTestRule.setContent {
            SpendlyTheme(themeMode = themeMode) {
                when (screenStep) {
                    0 -> HomeScreen(
                        uiState = uiState,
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
                        onSaveAccount = { _, _, _, _, _, _, _, _, _, _ -> "acc_new" },
                    )
                    1 -> AccountsScreen(
                        uiState = uiState,
                        onNavigateBack = {},
                        onOpenAccountDetail = {},
                        onSaveAccount = { _, _, _, _, _, _, _, _, _, _ -> "acc_new" },
                        onLogExpenseForAccount = {},
                    )
                    2 -> SubscriptionsScreen(
                        uiState = uiState,
                        onNavigateBack = {},
                        onSaveSubscription = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                        onToggleStatus = {},
                        onRecordPayment = {},
                        onDeleteSubscription = {},
                        proState = ProEntitlementUiState(isProActive = false),
                        onOpenProMembership = {},
                    )
                    3 -> ProMembershipScreen(
                        proState = ProEntitlementUiState(
                            connectionStatus = BillingConnectionStatus.READY,
                            availablePlans = listOf(
                                ProPlanOffer(
                                    productId = SpendlyBillingProducts.PRO_MONTHLY,
                                    basePlanId = "monthly-base",
                                    offerToken = "tok",
                                    title = "Spendly Pro Monthly",
                                    subtitle = "Auto-renews monthly via Google Play",
                                    billingPeriodLabel = "per month",
                                    formattedPrice = "$4.99",
                                    isFromPlayStore = true,
                                ),
                            ),
                        ),
                        onNavigateBack = {},
                        onSubscribe = {},
                        onRefreshPurchases = {},
                        onManageInPlayStore = {},
                    )
                    4 -> BudgetsScreen(
                        uiState = uiState,
                        onSelectPeriod = {},
                        onSaveBudget = { _, _, _, _, _, _, _ -> },
                        onDeleteBudget = {},
                        onOpenTransactionDetail = {},
                    )
                    5 -> ActivityScreen(
                        uiState = uiState,
                        onSearchChange = {},
                        onUpdateFilters = { _, _, _, _, _ -> },
                        onClearFilters = {},
                        onAddTransaction = {},
                        onEditTransaction = {},
                        onDeleteTransaction = {},
                    )
                    6 -> ReportsScreen(
                        uiState = uiState,
                        onNavigateBack = {},
                        onSelectReportPeriod = {},
                        onOpenCategoryInActivity = {},
                        onAddTransaction = {},
                    )
                    7 -> MoreScreen(
                        uiState = uiState,
                        onNavigateAccounts = {},
                        onNavigateReports = {},
                        onNavigateCategories = {},
                        onNavigateImportExport = {},
                        onNavigateCurrency = {},
                        onNavigateSettingsDetail = {},
                        onNavigateProMembership = {},
                    )
                    8 -> AdminConsoleScreen(
                        uiState = uiState.copy(
                            userEmail = AdminPolicy.PRIMARY_ADMIN_EMAIL,
                            isAdmin = true,
                            isGuestMode = false,
                        ),
                        onNavigateBack = {},
                        onSavePublicAppConfig = {},
                        onSaveAdminConfig = {},
                        onClearPersonalLedger = {},
                        proState = ProEntitlementUiState(),
                        onRefreshPlayBilling = {},
                    )
                    9 -> AuthScreen(
                        onAuthSuccess = {},
                        onContinueAsGuest = {},
                        enableAutoSignIn = false,
                    )
                    10 -> OnboardingScreen(
                        initialCurrencyCode = "USD",
                        initialLanguage = "English",
                        onGetStarted = { _, _ -> },
                    )
                    11 -> AddTransactionScreen(
                        uiState = uiState,
                        initialType = TransactionType.EXPENSE,
                        initialAccountId = "acc_checking",
                        editingTransaction = null,
                        onNavigateBack = {},
                        onCreateAccountFirst = {},
                        onSaveTransaction = { _, _, _, _, _, _, _, _, _, _, _ -> },
                    )
                    12 -> AiCoachScreen(
                        ledgerState = uiState,
                        aiState = SpendlyAiUiState(),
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
        }

        // 0: HomeScreen
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_theme_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_alerts_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_pro_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_hero_cashflow_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_hero_sparkline").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_open_ai_button").performScrollTo().assertIsDisplayed()

        // 1: AccountsScreen
        screenStep = 1
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("accounts_list")
            .performScrollToNode(hasTestTag("accounts_open_google_wallet_button"))
        composeTestRule.onNodeWithTag("accounts_add_via_scan_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("accounts_open_google_wallet_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("accounts_list")
            .performScrollToNode(hasTestTag("accounts_tab_active"))
        composeTestRule.onNodeWithTag("accounts_tab_active").assertIsDisplayed()
        composeTestRule.onNodeWithTag("accounts_tab_archived").assertIsDisplayed()

        // 2: SubscriptionsScreen
        screenStep = 2
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("subscriptions_add_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sub_open_pro_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("subscriptions_list").performScrollToNode(hasTestTag("sub_card_sub_1"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sub_pay_sub_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sub_toggle_sub_1").assertIsDisplayed()

        // 3: ProMembershipScreen
        screenStep = 3
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pro_dismiss_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pro_restore_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pro_membership_list").performScrollToNode(hasTestTag("pro_subscribe_button"))
        composeTestRule.onNodeWithTag("pro_subscribe_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pro_membership_list").performScrollToNode(hasTestTag("pro_benefits_card"))
        composeTestRule.onNodeWithTag("pro_benefits_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pro_membership_list").performScrollToNode(hasTestTag("pro_footer_manage_play"))
        composeTestRule.onNodeWithTag("pro_footer_manage_play").assertIsDisplayed()

        // 4: BudgetsScreen
        screenStep = 4
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("budget_history_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("add_budget_button").assertIsDisplayed()

        // 5: ActivityScreen
        screenStep = 5
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("filter_month_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("filter_type_expense").assertIsDisplayed()

        // 6: ReportsScreen
        screenStep = 6
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reports_export_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("report_period_this_month").assertIsDisplayed()

        // 7: MoreScreen
        screenStep = 7
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("more_pro_membership").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("more_ai_coach").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("more_subscriptions").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("more_accounts").performScrollTo().assertIsDisplayed()

        // 8: AdminConsoleScreen
        screenStep = 8
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_console_list")
            .performScrollToNode(hasTestTag("admin_save_allowlist_button"))
        composeTestRule.onNodeWithTag("admin_save_allowlist_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_console_list")
            .performScrollToNode(hasTestTag("admin_export_diagnostics_button"))
        composeTestRule.onNodeWithTag("admin_export_diagnostics_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_console_list")
            .performScrollToNode(hasTestTag("admin_clear_ledger_button"))
        composeTestRule.onNodeWithTag("admin_clear_ledger_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_console_list")
            .performScrollToNode(hasTestTag("admin_refresh_billing_button"))
        composeTestRule.onNodeWithTag("admin_refresh_billing_button").assertIsDisplayed()

        // 9: AuthScreen
        screenStep = 9
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("guest_sign_in_button").assertIsDisplayed()

        // 10: OnboardingScreen
        screenStep = 10
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_currency_selector").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_get_started").assertIsDisplayed()

        // 11: AddTransactionScreen
        screenStep = 11
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_transaction_button").performScrollTo().assertIsDisplayed()

        // 12: AiCoachScreen (All tabs, Personas, Moods & Composer)
        screenStep = 12
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_tab_chat").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_tab_tutorials").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_tab_audit").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_persona_business_partner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_persona_best_friend").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_persona_strict_mom").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_mood_human_chat").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_mood_strict_roast").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_prompt_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_send_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ai_tab_tutorials").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_tutorials_list")
            .performScrollToNode(hasTestTag("ai_tutorial_ask_tutorial_home_hero"))
        composeTestRule.onNodeWithTag("ai_tutorial_ask_tutorial_home_hero").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ai_tab_audit").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_run_audit_button").assertIsDisplayed()
    }

    @Test
    fun aiCoachScreen_personasMoodsTutorialsAndActionExecution_workEndToEnd() {
        val uiState = sampleUiState()
        var aiState by mutableStateOf(
            SpendlyAiUiState(
                messages = listOf(
                    AiChatMessage(
                        id = "msg_mom_1",
                        isUser = false,
                        text = "এত টাকা বাইরে খাইতে খরচ করছিস কেন?",
                        persona = AiPersona.STRICT_MOM,
                        mood = AiConversationMood.STRICT_ROAST,
                        moodTag = "Strict Mom",
                        tips = listOf("Pack lunch twice a week"),
                        actionProposal = AiActionProposal(
                            actionType = AiActionType.CREATE_BUDGET,
                            buttonLabel = "Set $250 Food Cap",
                            title = "Food Budget",
                            amountMinor = 25000L,
                            currencyCode = "USD",
                            categoryId = "cat_food",
                        ),
                    ),
                ),
                selectedPersona = AiPersona.STRICT_MOM,
                selectedMood = AiConversationMood.STRICT_ROAST,
            ),
        )
        var executedProposal: AiActionProposal? = null
        var askedTutorialTitle = ""

        composeTestRule.setContent {
            SpendlyTheme(themeMode = ThemeMode.LIGHT) {
                AiCoachScreen(
                    ledgerState = uiState,
                    aiState = aiState,
                    isProActive = false,
                    onNavigateBack = {},
                    onSelectPersona = { p -> aiState = aiState.copy(selectedPersona = p) },
                    onSelectMood = { m -> aiState = aiState.copy(selectedMood = m) },
                    onSelectLanguage = { l -> aiState = aiState.copy(selectedLanguage = l) },
                    onSendPrompt = {},
                    onRetryLastPrompt = {},
                    onClearHistory = {},
                    onRunLedgerAudit = {},
                    onAskTutorial = { topic -> askedTutorialTitle = topic.title },
                    onOpenDestination = {},
                    onExecuteAction = { _, proposal -> executedProposal = proposal },
                    onOpenProMembership = {},
                )
            }
        }

        // Execute 1-tap AI action
        composeTestRule.onNodeWithTag("ai_chat_list")
            .performScrollToNode(hasTestTag("ai_execute_action_msg_mom_1"))
        composeTestRule.onNodeWithTag("ai_execute_action_msg_mom_1").assertIsDisplayed().performClick()
        assertEquals(AiActionType.CREATE_BUDGET, executedProposal?.actionType)
        assertEquals(25000L, executedProposal?.amountMinor)

        // Switch Persona & Mood
        composeTestRule.onNodeWithTag("ai_persona_best_friend").performClick()
        assertEquals(AiPersona.BEST_FRIEND, aiState.selectedPersona)
        composeTestRule.onNodeWithTag("ai_mood_human_chat").performClick()
        assertEquals(AiConversationMood.HUMAN_CHAT, aiState.selectedMood)

        // Trigger interactive tutorial Ask AI Tutor
        composeTestRule.onNodeWithTag("ai_tab_tutorials").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_tutorials_list")
            .performScrollToNode(hasTestTag("ai_tutorial_ask_tutorial_home_hero"))
        composeTestRule.onNodeWithTag("ai_tutorial_ask_tutorial_home_hero").performClick()
        assertTrue(askedTutorialTitle.contains("Home Hero"))

        // Verify Free Quota exhausted prompts Pro upgrade
        aiState = aiState.copy(
            quotaState = AiQuotaState(usedToday = 8, isProActive = false),
            generationState = AiGenerationState.Error("Daily Free limit reached."),
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_composer_upgrade_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_chat_list")
            .performScrollToNode(hasTestTag("ai_error_upgrade_button"))
        composeTestRule.onNodeWithTag("ai_error_upgrade_button").assertIsDisplayed()
    }
}
