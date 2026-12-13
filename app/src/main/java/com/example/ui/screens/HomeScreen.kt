package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AiPersona
import com.example.billing.ProNudgeStore
import com.example.model.AccountRecord
import com.example.model.AccountSummary
import com.example.model.AccountType
import com.example.model.HomeTransactionFilter
import com.example.model.MonthPeriod
import com.example.model.SubscriptionStatus
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.ui.components.AnimatedTransactionItemEntrance
import com.example.ui.components.BudgetProgressCard
import com.example.ui.components.CategoryChartSlice
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.HomeAlertsBottomSheet
import com.example.ui.components.Interactive3DWalletCard
import com.example.ui.components.LedgerGroupCard
import com.example.ui.components.MonthPickerSheet
import com.example.ui.components.QuickAccountSummaryCard
import com.example.ui.components.QuickExpenseModalSheet
import com.example.ui.components.SpendingAnalyticsArcCard
import com.example.ui.components.SpendlyHorizonHeroCard
import com.example.ui.components.TransactionLedgerRow
import com.example.ui.components.WalletDeckStage
import com.example.ui.components.pressBounce
import com.example.ui.components.touchSpringCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpendlyTheme
import com.example.ui.theme.SpendlyTokens
import com.example.ui.theme.ThemeMode
import com.example.util.CardArtStore
import com.example.util.DateFormatters
import com.example.util.MoneyFormatter
import com.example.viewmodel.SpendlyUiState
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

@Composable
fun HomeScreen(
    uiState: SpendlyUiState,
    onSelectPeriod: (MonthPeriod) -> Unit,
    onSelectHomeFilter: (HomeTransactionFilter) -> Unit,
    onToggleTheme: (ThemeMode) -> Unit,
    onTogglePrivacy: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onAddTransfer: () -> Unit,
    onQuickLogExpense: (
        amountMinor: Long,
        categoryId: String,
        dateMillis: Long,
        accountId: String?,
        note: String,
    ) -> Unit,
    onViewAllTransactions: () -> Unit,
    onManageAccounts: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenAccountDetail: (String) -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenTransactionDetail: (TransactionRecord) -> Unit,
    onOpenCategoryInActivity: (String) -> Unit = {},
    onOpenSubscriptions: () -> Unit = {},
    onOpenSubscriptionPreset: (String) -> Unit = {},
    isProActive: Boolean = false,
    onOpenProMembership: () -> Unit = {},
    onOpenAiCoach: () -> Unit = {},
    activeAiPersonaLabel: String = "Business Partner",
    activeAiMoodLabel: String = "Human Talk",
    activeAiPersona: AiPersona = AiPersona.BUSINESS_PARTNER,
    onClearPreviewData: () -> Unit = {},
    onSaveAccount: ((
        existingId: String?,
        name: String,
        type: AccountType,
        institutionName: String,
        cardNetwork: String,
        lastFour: String,
        currencyCode: String,
        openingBalanceMinor: Long,
        creditLimitMinor: Long?,
        description: String,
    ) -> String)? = null,
) {
    var showMonthDialog by remember { mutableStateOf(false) }
    var showQuickExpenseModal by remember { mutableStateOf(false) }
    var quickExpenseInitialAccountId by remember { mutableStateOf<String?>(null) }
    var showAddCardSheet by remember { mutableStateOf(false) }
    var showAlertsSheet by remember { mutableStateOf(false) }
    var entranceVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        entranceVisible = true
    }

    val semantic = SpendlyTheme.semantic
    val baseCode = uiState.defaultCurrencyCode
    val hide = uiState.privacyHideBalances
    val context = LocalContext.current
    val artVersion by CardArtStore.version.collectAsStateWithLifecycle()
    val nudgeVersion by ProNudgeStore.version.collectAsStateWithLifecycle()
    val nudgeMax = uiState.publicAppConfig.proReminderMaxCount
    val showAiProNudge = remember(nudgeVersion, isProActive, nudgeMax) {
        ProNudgeStore.shouldShowAiReminder(
            context = context,
            isProActive = isProActive,
            maxReminders = nudgeMax,
        )
    }
    val nudgeDismissedCount = remember(nudgeVersion) {
        ProNudgeStore.dismissCount(context)
    }
    val subsFeatureEnabled = uiState.publicAppConfig.subscriptionsFeatureEnabled

    val activeSummaries = remember(uiState.accountSummaries) {
        uiState.accountSummaries.filter { !it.account.isArchived }
    }
    val monthlyExpenseByAccount = remember(uiState.monthlyTransactions) {
        uiState.monthlyTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.accountId }
            .mapValues { (_, txs) -> txs.sumOf { it.amountMinor } }
    }
    val openAddRealCard = {
        if (onSaveAccount != null) {
            showAddCardSheet = true
        } else {
            onManageAccounts()
        }
    }
    val openCardQuickExpense: (String?) -> Unit = { accountId ->
        quickExpenseInitialAccountId = accountId
        showQuickExpenseModal = true
    }

    val alertBudgets = remember(uiState.overallBudgetSummary, uiState.categoryBudgetSummaries) {
        (listOfNotNull(uiState.overallBudgetSummary) + uiState.categoryBudgetSummaries)
            .filter { it.isOverspent || it.isNearLimit }
    }

    val filteredHomeTransactions = remember(uiState.monthlyTransactions, uiState.homeFilter) {
        val list = when (uiState.homeFilter) {
            HomeTransactionFilter.ALL -> uiState.monthlyTransactions
            HomeTransactionFilter.INCOME -> uiState.monthlyTransactions.filter { it.type == TransactionType.INCOME }
            HomeTransactionFilter.EXPENSE -> uiState.monthlyTransactions.filter { it.type == TransactionType.EXPENSE }
        }
        list.sortedByDescending { it.dateMillis }.take(8)
    }

    val categoryPieColors = remember(semantic.isDark) {
        if (semantic.isDark) {
            listOf(
                Color(0xFF66A6DC),
                Color(0xFF34D399),
                Color(0xFFFB923C),
                Color(0xFFFBBF24),
                Color(0xFFF87171),
                Color(0xFF4BBAD6),
                Color(0xFFA78BFA),
            )
        } else {
            listOf(
                Color(0xFF0B4F8A),
                Color(0xFF0B7A5C),
                Color(0xFFEA580C),
                Color(0xFFD97706),
                Color(0xFFDC2626),
                Color(0xFF0D7C9E),
                Color(0xFF7C3AED),
            )
        }
    }

    val categoryPieSlices = remember(uiState.monthlyTransactions, uiState.categories, baseCode, categoryPieColors) {
        uiState.monthlyTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryId ?: "uncategorized" }
            .entries
            .map { (catId, txs) ->
                val cat = uiState.categoryById(catId)
                val total = txs.sumOf { uiState.convertToBase(it.amountMinor, it.currencyCode) ?: 0L }
                Triple(catId, cat, total)
            }
            .filter { it.third > 0L }
            .sortedByDescending { it.third }
            .mapIndexed { idx, (catId, cat, total) ->
                CategoryChartSlice(
                    categoryId = catId,
                    label = cat?.name ?: "Other",
                    amountMinor = total,
                    color = categoryPieColors[idx % categoryPieColors.size],
                    iconKey = cat?.iconKey ?: "",
                )
            }
    }

    val dailySpendByDay = remember(uiState.monthlyTransactions, uiState.selectedPeriod, baseCode) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, uiState.selectedPeriod.year)
            set(Calendar.MONTH, uiState.selectedPeriod.month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceIn(28, 31)
        val buckets = LongArray(daysInMonth)
        val dayCal = Calendar.getInstance()
        uiState.monthlyTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .forEach { tx ->
                dayCal.timeInMillis = tx.dateMillis
                val day = (dayCal.get(Calendar.DAY_OF_MONTH) - 1).coerceIn(0, daysInMonth - 1)
                val converted = uiState.convertToBase(tx.amountMinor, tx.currencyCode) ?: 0L
                buckets[day] += converted
            }
        buckets.toList()
    }

    val topExpenseSummary = remember(uiState.monthlyTransactions, baseCode) {
        val topTx = uiState.monthlyTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .maxByOrNull { uiState.convertToBase(it.amountMinor, it.currencyCode) ?: 0L }
        topTx?.let { tx ->
            val converted = uiState.convertToBase(tx.amountMinor, tx.currencyCode) ?: 0L
            if (converted > 0L) {
                val label = tx.merchant.ifBlank { tx.description.ifBlank { "Expense" } }
                label to converted
            } else null
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 760.dp
        val isCompact = maxWidth < 360.dp
        val maxContentWidth = if (isWide) 1140.dp else 860.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp)
                .testTag("home_screen_list"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HomeTopMasthead(
                uiState = uiState,
                alertCount = alertBudgets.size,
                isProActive = isProActive,
                onOpenProMembership = onOpenProMembership,
                onOpenSettings = onOpenSettings,
                onToggleTheme = onToggleTheme,
                onOpenMonthPicker = { showMonthDialog = true },
                onOpenAlerts = { showAlertsSheet = true },
                modifier = Modifier
                    .widthIn(max = maxContentWidth)
                    .fillMaxWidth(),
            )

            if (uiState.isPreviewDataActive) {
                HomeGuestPreviewBanner(
                    onClearPreviewData = onClearPreviewData,
                    modifier = Modifier
                        .widthIn(max = maxContentWidth)
                        .fillMaxWidth(),
                )
            }

            if (uiState.publicAppConfig.announcementEnabled &&
                (uiState.publicAppConfig.announcementTitle.isNotBlank() || uiState.publicAppConfig.announcementBody.isNotBlank())
            ) {
                HomeAnnouncementBanner(
                    title = uiState.publicAppConfig.announcementTitle,
                    body = uiState.publicAppConfig.announcementBody,
                    modifier = Modifier
                        .widthIn(max = maxContentWidth)
                        .fillMaxWidth(),
                )
            }

            if (isWide) {
                Row(
                    modifier = Modifier
                        .widthIn(max = maxContentWidth)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1.08f),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AnimatedVisibility(
                            visible = entranceVisible,
                            enter = fadeIn(tween(220)) + slideInVertically(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                                initialOffsetY = { it / 12 },
                            ),
                        ) {
                            SpendlyHorizonHeroCard(
                                profileName = uiState.profileName,
                                balanceMinor = uiState.totalNetBalanceBaseMinor,
                                monthlyIncomeMinor = uiState.monthlyIncomeBaseMinor,
                                monthlyExpenseMinor = uiState.monthlyExpensesBaseMinor,
                                currencyCode = baseCode,
                                hideBalances = hide,
                                periodLabel = DateFormatters.formatShortMonth(uiState.selectedPeriod),
                                assetsMinor = uiState.totalAssetsBaseMinor,
                                creditDueMinor = uiState.totalCreditOutstandingBaseMinor,
                                transactionCount = uiState.monthlyTransactions.size,
                                dailySpendMinorByDay = dailySpendByDay,
                                overallBudgetSummary = uiState.overallBudgetSummary,
                                onTogglePrivacy = onTogglePrivacy,
                                onIncomeClick = { onSelectHomeFilter(HomeTransactionFilter.INCOME) },
                                onExpenseClick = { onSelectHomeFilter(HomeTransactionFilter.EXPENSE) },
                            )
                        }

                        HomeQuickActionsRow(
                            isCompact = false,
                            onAddExpense = onAddExpense,
                            onAddIncome = onAddIncome,
                            onAddTransfer = onAddTransfer,
                            onOpenSubscriptions = onOpenSubscriptions,
                            onOpenReports = onOpenReports,
                        )

                        HomeAiPartnerLauncherCard(
                            personaLabel = activeAiPersonaLabel,
                            moodLabel = activeAiMoodLabel,
                            isProActive = isProActive,
                            onOpenAiCoach = onOpenAiCoach,
                        )

                        if (showAiProNudge) {
                            val isBangla = uiState.selectedLanguage.contains("বাংলা", ignoreCase = true)
                            val (stepLabel, nudgeBody) = ProNudgeStore.buildPersonaNudgeCopy(
                                persona = activeAiPersona,
                                dismissedSoFar = nudgeDismissedCount,
                                maxReminders = nudgeMax,
                                isBangla = isBangla,
                            )
                            HomeAiProNudgeBanner(
                                stepLabel = stepLabel,
                                body = nudgeBody,
                                onUpgrade = onOpenProMembership,
                                onDismiss = {
                                    ProNudgeStore.recordReminderDismissed(context, nudgeMax)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        HomeTransactionsFeedSection(
                            uiState = uiState,
                            filteredTransactions = filteredHomeTransactions,
                            baseCode = baseCode,
                            hide = hide,
                            onSelectHomeFilter = onSelectHomeFilter,
                            onViewAllTransactions = onViewAllTransactions,
                            onAddIncome = onAddIncome,
                            onShowQuickExpense = { openCardQuickExpense(null) },
                            onOpenTransactionDetail = onOpenTransactionDetail,
                        )
                    }

                    Column(
                        modifier = Modifier.weight(0.92f),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        HomeQuickAccountsSection(
                            activeSummaries = activeSummaries,
                            artVersion = artVersion,
                            hide = hide,
                            isWide = true,
                            onAddCard = openAddRealCard,
                            onManageAccounts = onManageAccounts,
                            onOpenAccountDetail = onOpenAccountDetail,
                        )

                        if (subsFeatureEnabled) {
                            HomeSubscriptionsSection(
                                uiState = uiState,
                                hide = hide,
                                onOpenSubscriptions = onOpenSubscriptions,
                                onOpenSubscriptionPreset = onOpenSubscriptionPreset,
                            )
                        }

                        SpendingAnalyticsArcCard(
                            period = uiState.selectedPeriod,
                            incomeMinor = uiState.monthlyIncomeBaseMinor,
                            expenseMinor = uiState.monthlyExpensesBaseMinor,
                            currencyCode = baseCode,
                            slices = categoryPieSlices,
                            hideBalances = hide,
                            onCategoryClick = onOpenCategoryInActivity,
                            onOpenReports = onOpenReports,
                            topExpenseSummary = topExpenseSummary,
                        )

                        HomeMonthlyBudgetSection(
                            uiState = uiState,
                            hide = hide,
                            onOpenBudgets = onOpenBudgets,
                        )

                        HomeWalletDeckSection(
                            activeSummaries = activeSummaries,
                            monthlyExpenseByAccount = monthlyExpenseByAccount,
                            artVersion = artVersion,
                            hide = hide,
                            onAddCard = openAddRealCard,
                            onManageAccounts = onManageAccounts,
                            onOpenAccountDetail = onOpenAccountDetail,
                            onLogExpenseForCard = { accId -> openCardQuickExpense(accId) },
                        )
                    }
                }
            } else {
                AnimatedVisibility(
                    visible = entranceVisible,
                    enter = fadeIn(tween(220)) + slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        initialOffsetY = { it / 12 },
                    ),
                ) {
                    SpendlyHorizonHeroCard(
                        profileName = uiState.profileName,
                        balanceMinor = uiState.totalNetBalanceBaseMinor,
                        monthlyIncomeMinor = uiState.monthlyIncomeBaseMinor,
                        monthlyExpenseMinor = uiState.monthlyExpensesBaseMinor,
                        currencyCode = baseCode,
                        hideBalances = hide,
                        periodLabel = DateFormatters.formatShortMonth(uiState.selectedPeriod),
                        assetsMinor = uiState.totalAssetsBaseMinor,
                        creditDueMinor = uiState.totalCreditOutstandingBaseMinor,
                        transactionCount = uiState.monthlyTransactions.size,
                        dailySpendMinorByDay = dailySpendByDay,
                        overallBudgetSummary = uiState.overallBudgetSummary,
                        onTogglePrivacy = onTogglePrivacy,
                        onIncomeClick = { onSelectHomeFilter(HomeTransactionFilter.INCOME) },
                        onExpenseClick = { onSelectHomeFilter(HomeTransactionFilter.EXPENSE) },
                        modifier = Modifier.widthIn(max = 860.dp),
                    )
                }

                HomeQuickActionsRow(
                    isCompact = isCompact,
                    onAddExpense = onAddExpense,
                    onAddIncome = onAddIncome,
                    onAddTransfer = onAddTransfer,
                    onOpenSubscriptions = onOpenSubscriptions,
                    onOpenReports = onOpenReports,
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxWidth(),
                )

                HomeAiPartnerLauncherCard(
                    personaLabel = activeAiPersonaLabel,
                    moodLabel = activeAiMoodLabel,
                    isProActive = isProActive,
                    onOpenAiCoach = onOpenAiCoach,
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxWidth(),
                )

                if (showAiProNudge) {
                    val isBangla = uiState.selectedLanguage.contains("বাংলা", ignoreCase = true)
                    val (stepLabel, nudgeBody) = ProNudgeStore.buildPersonaNudgeCopy(
                        persona = activeAiPersona,
                        dismissedSoFar = nudgeDismissedCount,
                        maxReminders = nudgeMax,
                        isBangla = isBangla,
                    )
                    HomeAiProNudgeBanner(
                        stepLabel = stepLabel,
                        body = nudgeBody,
                        onUpgrade = onOpenProMembership,
                        onDismiss = {
                            ProNudgeStore.recordReminderDismissed(context, nudgeMax)
                        },
                        modifier = Modifier
                            .widthIn(max = 860.dp)
                            .fillMaxWidth(),
                    )
                }

                HomeQuickAccountsSection(
                    activeSummaries = activeSummaries,
                    artVersion = artVersion,
                    hide = hide,
                    isWide = false,
                    onAddCard = openAddRealCard,
                    onManageAccounts = onManageAccounts,
                    onOpenAccountDetail = onOpenAccountDetail,
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxWidth(),
                )

                if (subsFeatureEnabled) {
                    HomeSubscriptionsSection(
                        uiState = uiState,
                        hide = hide,
                        onOpenSubscriptions = onOpenSubscriptions,
                        onOpenSubscriptionPreset = onOpenSubscriptionPreset,
                        modifier = Modifier
                            .widthIn(max = 860.dp)
                            .fillMaxWidth(),
                    )
                }

                HomeTransactionsFeedSection(
                    uiState = uiState,
                    filteredTransactions = filteredHomeTransactions,
                    baseCode = baseCode,
                    hide = hide,
                    onSelectHomeFilter = onSelectHomeFilter,
                    onViewAllTransactions = onViewAllTransactions,
                    onAddIncome = onAddIncome,
                    onShowQuickExpense = { openCardQuickExpense(null) },
                    onOpenTransactionDetail = onOpenTransactionDetail,
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxWidth(),
                )

                SpendingAnalyticsArcCard(
                    period = uiState.selectedPeriod,
                    incomeMinor = uiState.monthlyIncomeBaseMinor,
                    expenseMinor = uiState.monthlyExpensesBaseMinor,
                    currencyCode = baseCode,
                    slices = categoryPieSlices,
                    hideBalances = hide,
                    onCategoryClick = onOpenCategoryInActivity,
                    onOpenReports = onOpenReports,
                    topExpenseSummary = topExpenseSummary,
                    modifier = Modifier.widthIn(max = 860.dp),
                )

                HomeMonthlyBudgetSection(
                    uiState = uiState,
                    hide = hide,
                    onOpenBudgets = onOpenBudgets,
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxWidth(),
                )

                HomeWalletDeckSection(
                    activeSummaries = activeSummaries,
                    monthlyExpenseByAccount = monthlyExpenseByAccount,
                    artVersion = artVersion,
                    hide = hide,
                    onAddCard = openAddRealCard,
                    onManageAccounts = onManageAccounts,
                    onOpenAccountDetail = onOpenAccountDetail,
                    onLogExpenseForCard = { accId -> openCardQuickExpense(accId) },
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxWidth(),
                )
            }
        }
    }

    if (showQuickExpenseModal) {
        QuickExpenseModalSheet(
            uiState = uiState,
            onDismiss = {
                showQuickExpenseModal = false
                quickExpenseInitialAccountId = null
            },
            onSaveExpense = onQuickLogExpense,
            initialAccountId = quickExpenseInitialAccountId,
            onAddCardClick = openAddRealCard,
        )
    }

    if (showAddCardSheet && onSaveAccount != null) {
        AccountFormSheet(
            initialCurrency = uiState.defaultCurrencyCode,
            editingAccount = null,
            onDismiss = { showAddCardSheet = false },
            onSave = { name, type, institution, network, lastFour, currency, openingMinor, creditLimitMinor, desc ->
                val savedId = onSaveAccount(
                    null,
                    name,
                    type,
                    institution,
                    network,
                    lastFour,
                    currency,
                    openingMinor,
                    creditLimitMinor,
                    desc,
                )
                showAddCardSheet = false
                savedId
            },
        )
    }

    if (showMonthDialog) {
        MonthPickerSheet(
            periods = uiState.availablePeriods,
            selectedPeriod = uiState.selectedPeriod,
            onSelect = onSelectPeriod,
            onDismiss = { showMonthDialog = false },
        )
    }

    if (showAlertsSheet) {
        HomeAlertsBottomSheet(
            alerts = alertBudgets,
            hideBalances = hide,
            onTogglePrivacy = onTogglePrivacy,
            onOpenBudgets = onOpenBudgets,
            onOpenSettings = onOpenSettings,
            onDismiss = { showAlertsSheet = false },
        )
    }
}

@Composable
private fun HomeTopMasthead(
    uiState: SpendlyUiState,
    alertCount: Int,
    isProActive: Boolean,
    onOpenProMembership: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTheme: (ThemeMode) -> Unit,
    onOpenMonthPicker: () -> Unit,
    onOpenAlerts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic
    val initial = uiState.profileName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
    val isNonCurrentMonth = uiState.selectedPeriod != MonthPeriod.current()

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(40.dp)
                    .pressBounce(pressScale = 0.92f, hapticOnPress = true)
                    .minimumInteractiveComponentSize()
                    .testTag("home_settings_button"),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = uiState.profileName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Surface(
                    onClick = onOpenMonthPicker,
                    shape = RoundedCornerShape(999.dp),
                    color = if (isNonCurrentMonth) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .pressBounce(pressScale = 0.94f, hapticOnPress = true)
                        .testTag("month_selector_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Select month (${DateFormatters.formatShortMonth(uiState.selectedPeriod)})",
                            tint = if (isNonCurrentMonth) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = DateFormatters.formatMonthPeriod(uiState.selectedPeriod),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = if (isNonCurrentMonth) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = onOpenProMembership,
                shape = RoundedCornerShape(999.dp),
                color = if (isProActive) semantic.incomeContainer else MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(
                    1.dp,
                    if (isProActive) semantic.income.copy(alpha = 0.3f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                ),
                modifier = Modifier
                    .pressBounce(pressScale = 0.94f, hapticOnPress = true)
                    .minimumInteractiveComponentSize()
                    .testTag("home_pro_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = if (isProActive) "Spendly Pro Active" else "Upgrade to Spendly Pro",
                        tint = if (isProActive) semantic.income else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (isProActive) "PRO" else "Pro",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isProActive) semantic.income else MaterialTheme.colorScheme.primary,
                    )
                }
            }

            HeaderCircleButton(
                onClick = {
                    val next = if (uiState.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                    onToggleTheme(next)
                },
                testTag = "home_theme_toggle",
            ) {
                Icon(
                    imageVector = if (uiState.themeMode == ThemeMode.DARK) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Switch appearance",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(19.dp),
                )
            }

            Box {
                HeaderCircleButton(
                    onClick = onOpenAlerts,
                    testTag = "home_alerts_button",
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsNone,
                        contentDescription = "Ledger alerts and quick settings",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(19.dp),
                    )
                }
                if (alertCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = semantic.expense,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 1.dp, y = 1.dp)
                            .size(16.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (alertCount > 9) "9+" else alertCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onError,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeQuickAccountsSection(
    activeSummaries: List<AccountSummary>,
    artVersion: Int,
    hide: Boolean,
    isWide: Boolean,
    onAddCard: () -> Unit,
    onManageAccounts: () -> Unit,
    onOpenAccountDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic
    val context = LocalContext.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (activeSummaries.isNotEmpty()) {
            SectionHeader(
                title = "Accounts",
                actionLabel = "Manage",
                onAction = onManageAccounts,
                testTag = "home_manage_accounts",
            )
        }
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (activeSummaries.isEmpty()) {
                Surface(
                    onClick = onAddCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressBounce(pressScale = 0.985f, hapticOnPress = true)
                        .testTag("home_manage_accounts"),
                    shape = RoundedCornerShape(SpendlyTokens.CardRadius),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, semantic.surfaceBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalance,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Add your real cards & accounts",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Track Visa, Mastercard, Amex, debit, bank & cash balances.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Add real card",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            } else {
                val cardWidth = when {
                    activeSummaries.size == 1 -> (maxWidth - 134.dp).coerceAtLeast(180.dp)
                    isWide -> ((maxWidth - 10.dp) / 2f).coerceAtLeast(180.dp)
                    else -> ((maxWidth - 10.dp) / 2f).coerceAtLeast(152.dp)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    activeSummaries.forEach { summary ->
                        val artPrefs = remember(summary.account.id, artVersion) {
                            CardArtStore.getCardArt(context, summary.account.id)
                        }
                        QuickAccountSummaryCard(
                            summary = summary,
                            artPrefs = artPrefs,
                            isFeatured = false,
                            hideBalances = hide,
                            onClick = { onOpenAccountDetail(summary.account.id) },
                            modifier = Modifier.width(cardWidth),
                        )
                    }
                    Surface(
                        onClick = onAddCard,
                        modifier = Modifier
                            .width(124.dp)
                            .height(112.dp)
                            .pressBounce(pressScale = 0.96f, hapticOnPress = true)
                            .testTag("home_quick_add_card_tile"),
                        shape = RoundedCornerShape(SpendlyTokens.CardRadius),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add real card",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Add Card",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeQuickActionsRow(
    isCompact: Boolean,
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onAddTransfer: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenReports: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 8.dp),
    ) {
        QuickActionTile(
            label = "Expense",
            icon = Icons.Rounded.ArrowUpward,
            tint = semantic.expense,
            bg = semantic.expenseContainer,
            onClick = onAddExpense,
            testTag = "home_add_expense",
            circleSize = if (isCompact) 42.dp else 44.dp,
            modifier = Modifier.weight(1f),
        )
        QuickActionTile(
            label = "Income",
            icon = Icons.Rounded.ArrowDownward,
            tint = semantic.income,
            bg = semantic.incomeContainer,
            onClick = onAddIncome,
            testTag = "home_add_income",
            circleSize = if (isCompact) 42.dp else 44.dp,
            modifier = Modifier.weight(1f),
        )
        QuickActionTile(
            label = "Transfer",
            icon = Icons.AutoMirrored.Rounded.CompareArrows,
            tint = semantic.transfer,
            bg = semantic.transferContainer,
            onClick = onAddTransfer,
            testTag = "home_add_transfer",
            circleSize = if (isCompact) 42.dp else 44.dp,
            modifier = Modifier.weight(1f),
        )
        QuickActionTile(
            label = "Subs",
            icon = Icons.Rounded.Autorenew,
            tint = MaterialTheme.colorScheme.primary,
            bg = MaterialTheme.colorScheme.primaryContainer,
            onClick = onOpenSubscriptions,
            testTag = "home_open_subscriptions",
            circleSize = if (isCompact) 42.dp else 44.dp,
            modifier = Modifier.weight(1f),
        )
        QuickActionTile(
            label = "Reports",
            icon = Icons.Rounded.BarChart,
            tint = MaterialTheme.colorScheme.secondary,
            bg = MaterialTheme.colorScheme.secondaryContainer,
            onClick = onOpenReports,
            testTag = "home_open_reports",
            circleSize = if (isCompact) 42.dp else 44.dp,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HomeAiPartnerLauncherCard(
    personaLabel: String,
    moodLabel: String,
    isProActive: Boolean,
    onOpenAiCoach: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic
    Surface(
        onClick = onOpenAiCoach,
        shape = RoundedCornerShape(SpendlyTokens.CardRadius),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .pressBounce(pressScale = 0.985f, hapticOnPress = true)
            .testTag("home_ai_partner_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Open AI Partners",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "AI Partners · $personaLabel",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$moodLabel · Strict Mom, Partner, Friend & Tutorials${if (isProActive) " · Pro" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                onClick = onOpenAiCoach,
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_open_ai_button"),
            ) {
                Text(
                    text = "Chat & Audit",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeGuestPreviewBanner(
    onClearPreviewData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic
    Surface(
        modifier = modifier.testTag("home_preview_banner"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, semantic.surfaceBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = "Guest Preview Workspace",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Global sample cards, cash flow & subscriptions loaded for preview.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = onClearPreviewData,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.85.dp, semantic.expense.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = semantic.expenseContainer,
                    contentColor = semantic.expense,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_clear_preview_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "Clear",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeAiProNudgeBanner(
    stepLabel: String,
    body: String,
    onUpgrade: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic
    Surface(
        modifier = modifier.testTag("home_ai_pro_nudge"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stepLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("home_ai_pro_nudge_dismiss"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss AI Pro reminder",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Surface(
                    onClick = onUpgrade,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_ai_pro_nudge_upgrade"),
                ) {
                    Text(
                        text = "View Spendly Pro",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTransactionsFeedSection(
    uiState: SpendlyUiState,
    filteredTransactions: List<TransactionRecord>,
    baseCode: String,
    hide: Boolean,
    onSelectHomeFilter: (HomeTransactionFilter) -> Unit,
    onViewAllTransactions: () -> Unit,
    onAddIncome: () -> Unit,
    onShowQuickExpense: () -> Unit,
    onOpenTransactionDetail: (TransactionRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                )
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionHeader(
            title = "Recent activity",
            actionLabel = "View all",
            onAction = onViewAllTransactions,
            testTag = "home_view_all",
        )

        HomeTransactionFilterBar(
            selectedFilter = uiState.homeFilter,
            onSelectFilter = onSelectHomeFilter,
        )

        AnimatedContent(
            targetState = uiState.homeFilter,
            transitionSpec = {
                (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                    slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        initialOffsetY = { (it * 0.05f).toInt() },
                    )) togetherWith fadeOut(tween(140))
            },
            label = "homeTxList",
        ) { activeFilter ->
            if (filteredTransactions.isEmpty()) {
                val emptySubtitle = when (activeFilter) {
                    HomeTransactionFilter.ALL ->
                        "Log an expense or income entry for ${DateFormatters.formatMonthPeriod(uiState.selectedPeriod)}."
                    HomeTransactionFilter.INCOME ->
                        "No income recorded in ${DateFormatters.formatMonthPeriod(uiState.selectedPeriod)}."
                    HomeTransactionFilter.EXPENSE ->
                        "No expenses recorded in ${DateFormatters.formatMonthPeriod(uiState.selectedPeriod)}."
                }
                EmptyLedgerState(
                    title = "No ${if (activeFilter == HomeTransactionFilter.ALL) "" else activeFilter.label.lowercase() + " "}transactions",
                    subtitle = emptySubtitle,
                    actionLabel = if (activeFilter == HomeTransactionFilter.INCOME) "Add Income" else "Log Expense",
                    onActionClick = {
                        if (activeFilter == HomeTransactionFilter.INCOME) onAddIncome()
                        else onShowQuickExpense()
                    },
                )
            } else {
                LedgerGroupCard {
                    filteredTransactions.forEachIndexed { idx, tx ->
                        androidx.compose.runtime.key(activeFilter, tx.id) {
                            val accName = uiState.accountById(tx.accountId)?.name ?: "Account"
                            val destName = tx.destinationAccountId?.let { uiState.accountById(it)?.name }
                            val cat = uiState.categoryById(tx.categoryId)
                            AnimatedTransactionItemEntrance(index = idx) {
                                Column {
                                    TransactionLedgerRow(
                                        transaction = tx,
                                        category = cat,
                                        accountName = accName,
                                        destinationAccountName = destName,
                                        defaultCurrencyCode = baseCode,
                                        convertedBaseMinor = uiState.convertToBase(tx.amountMinor, tx.currencyCode),
                                        hideBalances = hide,
                                        onClick = { onOpenTransactionDetail(tx) },
                                        grouped = true,
                                    )
                                    if (idx < filteredTransactions.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeMonthlyBudgetSection(
    uiState: SpendlyUiState,
    hide: Boolean,
    onOpenBudgets: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionHeader(
            title = "Monthly budget",
            actionLabel = if (uiState.overallBudgetSummary != null) "Manage" else "Create",
            onAction = onOpenBudgets,
            testTag = "home_budgets_header_action",
        )

        val overall = uiState.overallBudgetSummary
        if (overall != null) {
            BudgetProgressCard(
                summary = overall,
                hideBalances = hide,
                onClick = onOpenBudgets,
            )
        } else {
            Surface(
                onClick = onOpenBudgets,
                modifier = Modifier
                    .fillMaxWidth()
                    .touchSpringCard(pressScale = 0.978f, maxTiltDeg = 5f)
                    .testTag("home_create_budget_cta"),
                shape = RoundedCornerShape(SpendlyTokens.CardRadius),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, semantic.surfaceBorder),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Set a monthly spending limit", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "No budget is configured for this month yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Create budget",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeAnnouncementBanner(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.testTag("home_announcement_banner"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (title.isNotBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                if (body.isNotBlank()) {
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.86f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSubscriptionsSection(
    uiState: SpendlyUiState,
    hide: Boolean,
    onOpenSubscriptions: () -> Unit,
    onOpenSubscriptionPreset: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic
    val activeSubs = remember(uiState.subscriptions) {
        uiState.subscriptions.filter { it.status == SubscriptionStatus.ACTIVE }
    }
    val dueSoonCount = uiState.upcomingSubscriptions.size
    val nextRenewal = uiState.upcomingSubscriptions.firstOrNull() ?: activeSubs.firstOrNull()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionHeader(
            title = "Subscriptions & bills",
            actionLabel = if (uiState.subscriptions.isEmpty()) "Add" else "Manage",
            onAction = onOpenSubscriptions,
            testTag = "home_subscriptions_header_action",
        )

        Surface(
            onClick = onOpenSubscriptions,
            modifier = Modifier
                .fillMaxWidth()
                .touchSpringCard(pressScale = 0.978f, maxTiltDeg = 4.5f, hapticOnPress = true)
                .testTag("home_subscriptions_card"),
            shape = RoundedCornerShape(SpendlyTokens.CardRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, semantic.surfaceBorder),
        ) {
            if (uiState.subscriptions.isEmpty()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Autorenew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Track recurring subscriptions",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Tap a plan below to add in 1 tap or build a custom schedule.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open subscriptions",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            "spotify" to "+ Spotify",
                            "netflix" to "+ Netflix",
                            "chatgpt" to "+ ChatGPT",
                            "fiber" to "+ Fiber",
                        ).forEach { (presetId, label) ->
                            Surface(
                                onClick = { onOpenSubscriptionPreset(presetId) },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                                modifier = Modifier
                                    .pressBounce(pressScale = 0.94f)
                                    .testTag("home_sub_quick_$presetId"),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(40.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Autorenew,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${activeSubs.size} active plan${if (activeSubs.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = nextRenewal?.let {
                                        "Next: ${it.name} · ${DateFormatters.formatShortDate(it.nextBillingDateMillis)}"
                                    } ?: "All active plans up to date",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (hide) {
                                    "••••••"
                                } else {
                                    MoneyFormatter.formatMinor(
                                        amountMinor = uiState.monthlySubscriptionBurnBaseMinor,
                                        currencyCode = uiState.defaultCurrencyCode,
                                    )
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "per month",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (dueSoonCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = semantic.warningContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = semantic.warning,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "$dueSoonCount renewal${if (dueSoonCount == 1) "" else "s"} due within 7 days",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = semantic.warning,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeWalletDeckSection(
    activeSummaries: List<AccountSummary>,
    monthlyExpenseByAccount: Map<String, Long>,
    artVersion: Int,
    hide: Boolean,
    onAddCard: () -> Unit,
    onManageAccounts: () -> Unit,
    onOpenAccountDetail: (String) -> Unit,
    onLogExpenseForCard: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_wallet_deck"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (activeSummaries.isEmpty()) "Wallet" else "Wallet (${activeSummaries.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (activeSummaries.isNotEmpty()) {
                    TextButton(
                        onClick = onAddCard,
                        modifier = Modifier
                            .pressBounce(pressScale = 0.92f, hapticOnPress = true)
                            .testTag("home_wallet_add_card_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Add Card",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                TextButton(
                    onClick = if (activeSummaries.isEmpty()) onAddCard else onManageAccounts,
                    modifier = Modifier
                        .pressBounce(pressScale = 0.92f, hapticOnPress = true)
                        .testTag("home_wallet_manage_btn"),
                ) {
                    if (activeSummaries.isEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = if (activeSummaries.isEmpty()) "Add Card" else "Manage",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        if (activeSummaries.isEmpty()) {
            Surface(
                onClick = onAddCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .touchSpringCard(pressScale = 0.976f, maxTiltDeg = 5.5f, hapticOnPress = true)
                    .testTag("home_wallet_empty_add_card"),
                shape = RoundedCornerShape(SpendlyTokens.HeroRadius),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, semantic.surfaceBorder),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CreditCard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Add your real cards to Wallet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "Add Visa, Mastercard, or bank cards with logos, last 4 digits, and per-card expense tracking.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Add card",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { activeSummaries.size })
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(SpendlyTokens.HeroRadius),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, semantic.surfaceBorder),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = if (activeSummaries.size > 1) 10.dp else 0.dp),
                        pageSpacing = 12.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) { page ->
                        val summary = activeSummaries[page]
                        val artPrefs = remember(summary.account.id, artVersion) {
                            CardArtStore.getCardArt(context, summary.account.id)
                        }
                        val cardSpentMinor = monthlyExpenseByAccount[summary.account.id] ?: 0L
                        val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        val cardScale = (1f - abs(pageOffset).coerceIn(0f, 1f) * 0.05f)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = cardScale
                                    scaleY = cardScale
                                },
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Interactive3DWalletCard(
                                account = summary.account,
                                balanceMinor = summary.calculatedBalanceMinor,
                                hideBalances = hide,
                                artPrefs = artPrefs,
                                enableDragTilt = false,
                                externalTiltY = (-pageOffset * 18f).coerceIn(-22f, 22f),
                                secondaryHint = "Tap card",
                                testTag = "home_wallet_card_${summary.account.id}",
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (cardSpentMinor > 0L) {
                                            if (hide) "This month: ••••"
                                            else "This month: ${MoneyFormatter.formatMinor(cardSpentMinor, summary.account.currencyCode)}"
                                        } else {
                                            "${summary.transactionCount} transaction${if (summary.transactionCount == 1) "" else "s"}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        onClick = { onLogExpenseForCard(summary.account.id) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = semantic.expenseContainer,
                                        border = BorderStroke(1.dp, semantic.expense.copy(alpha = 0.25f)),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .pressBounce(pressScale = 0.94f, hapticOnPress = true)
                                            .testTag("home_wallet_spend_${summary.account.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowUpward,
                                                contentDescription = null,
                                                tint = semantic.expense,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = "Log Expense",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = semantic.expense,
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = { onOpenAccountDetail(summary.account.id) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier
                                            .pressBounce(pressScale = 0.94f, hapticOnPress = true)
                                            .testTag("home_wallet_inspect_${summary.account.id}"),
                                    ) {
                                        Text(
                                            "Details",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (activeSummaries.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        ) {
                            repeat(activeSummaries.size) { index ->
                                val active = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .height(4.dp)
                                        .width(if (active) 22.dp else 7.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCircleButton(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier
            .pressBounce(pressScale = 0.9f, hapticOnPress = true)
            .minimumInteractiveComponentSize()
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier.size(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun HomeTransactionFilterBar(
    selectedFilter: HomeTransactionFilter,
    onSelectFilter: (HomeTransactionFilter) -> Unit,
) {
    val semantic = SpendlyTheme.semantic
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, semantic.surfaceBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            HomeTransactionFilter.entries.forEach { filter ->
                val active = selectedFilter == filter
                val bgColor by animateColorAsState(
                    targetValue = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                    label = "homeFilterBg",
                )
                val textColor by animateColorAsState(
                    targetValue = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "homeFilterText",
                )
                Surface(
                    onClick = { onSelectFilter(filter) },
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .pressBounce(pressScale = 0.95f, hapticOnPress = true)
                        .testTag("home_filter_${filter.name.lowercase()}"),
                    shape = RoundedCornerShape(8.dp),
                    color = bgColor,
                    border = if (active) BorderStroke(1.dp, semantic.surfaceBorder) else null,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = textColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    circleSize: androidx.compose.ui.unit.Dp = 48.dp,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .pressBounce(pressScale = 0.94f, hapticOnPress = true)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(vertical = 6.dp, horizontal = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            modifier = Modifier.size(circleSize),
            shape = CircleShape,
            color = bg,
            border = BorderStroke(1.dp, tint.copy(alpha = 0.16f)),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        TextButton(
            onClick = onAction,
            modifier = Modifier
                .pressBounce(pressScale = 0.94f, hapticOnPress = true)
                .testTag(testTag),
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
