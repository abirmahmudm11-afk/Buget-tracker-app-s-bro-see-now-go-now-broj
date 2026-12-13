package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.credentials.CredentialManager
import com.example.ai.AiActionProposal
import com.example.ai.AiActionType
import com.example.ai.SpendlyAiViewModel
import com.example.auth.findActivity
import com.example.auth.signOutUser
import com.example.billing.SpendlyBillingManager
import com.example.data.GuestLedgerStore
import com.example.data.SpendlyRepository
import com.example.model.AccountType
import com.example.model.BillingCycle
import com.example.model.BudgetScope
import com.example.model.SubscriptionStatus
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.notifications.SpendlyNotificationHelper
import com.example.ui.components.SpendlyBottomNavigationBar
import com.example.ui.components.SpendlyBrandMark
import com.example.ui.components.SpendlySideNavigationRail
import com.example.ui.components.SpendlyTopTab
import com.example.ui.screens.AccountDetailScreen
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AddTransactionScreen
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CurrencySettingsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImportExportScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProMembershipScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsDetailScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.TransactionDetailSheet
import com.example.ui.theme.SpendlyTheme
import com.example.util.MoneyFormatter
import com.example.viewmodel.SpendlyEvent
import com.example.viewmodel.SpendlyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SpendlyNotificationHelper.createChannels(this)
        setContent {
            SpendlyRoot()
        }
    }
}

@Composable
fun SpendlyRoot() {
    val context = LocalContext.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by remember { mutableStateOf(GuestLedgerStore.isGuestActive(context)) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                GuestLedgerStore.setGuestActive(context, false)
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null && !isGuestMode) {
        SpendlyTheme {
            AuthScreen(
                onAuthSuccess = {
                    GuestLedgerStore.setGuestActive(context, false)
                    isGuestMode = false
                    currentUser = Firebase.auth.currentUser
                },
                onContinueAsGuest = {
                    GuestLedgerStore.setGuestActive(context, true)
                    isGuestMode = true
                },
            )
        }
    } else {
        val activeGuest = user == null && isGuestMode
        val uid = user?.uid ?: GuestLedgerStore.GUEST_UID
        val displayName = if (activeGuest) {
            "Guest"
        } else {
            user?.displayName?.takeIf { it.isNotBlank() }
                ?: user?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: "Spendly User"
        }
        key(uid, activeGuest) {
            val repository = remember(context, uid, activeGuest) {
                SpendlyRepository(context = context, isGuestMode = activeGuest)
            }
            val spendlyViewModel: SpendlyViewModel = viewModel(
                key = "${uid}_$activeGuest",
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return SpendlyViewModel(
                            repository = repository,
                            currentUserId = uid,
                            initialDisplayName = displayName,
                            userEmail = user?.email.orEmpty(),
                            isEmailVerified = user?.isEmailVerified == true,
                            isGuestMode = activeGuest,
                        ) as T
                    }
                },
            )
            SpendlyApp(
                viewModel = spendlyViewModel,
                isGuestMode = activeGuest,
                onExitGuestMode = {
                    GuestLedgerStore.setGuestActive(context, false)
                    isGuestMode = false
                },
            )
        }
    }
}

@Composable
fun SpendlyApp(
    viewModel: SpendlyViewModel,
    isGuestMode: Boolean = false,
    onExitGuestMode: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val billingManager = remember(context, isGuestMode, uiState.userEmail) {
        SpendlyBillingManager(
            context = context,
            obfuscatedUserId = if (isGuestMode) null else uiState.userEmail.takeIf { it.isNotBlank() },
        )
    }
    val proState by billingManager.state.collectAsStateWithLifecycle()
    val aiViewModel: SpendlyAiViewModel = viewModel()
    val aiState by aiViewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(proState.isProActive, uiState.publicAppConfig.freeDailyAiLimit) {
        aiViewModel.syncProStatus(
            isProActive = proState.isProActive,
            freeDailyAiLimit = uiState.publicAppConfig.freeDailyAiLimit,
        )
    }
    LaunchedEffect(
        uiState.isLoading,
        uiState.budgetAlertsEnabled,
        uiState.weeklyDigestEnabled,
        uiState.dailyReminderEnabled,
    ) {
        if (!uiState.isLoading) {
            SpendlyNotificationHelper.syncPreferences(
                context = context,
                budgetAlertsEnabled = uiState.budgetAlertsEnabled,
                weeklyDigestEnabled = uiState.weeklyDigestEnabled,
                dailyReminderEnabled = uiState.dailyReminderEnabled,
            )
        }
    }
    DisposableEffect(billingManager, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                billingManager.refreshNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            billingManager.close()
        }
    }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var inspectedTransaction by remember { mutableStateOf<TransactionRecord?>(null) }
    var pendingDeleteTransaction by remember { mutableStateOf<TransactionRecord?>(null) }
    val latestBudgetAlertsEnabled by rememberUpdatedState(uiState.budgetAlertsEnabled)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SpendlyEvent.BudgetAlert -> {
                    if (latestBudgetAlertsEnabled) {
                        val shown = SpendlyNotificationHelper.showBudgetAlertNotification(
                            context = context,
                            title = event.title,
                            body = event.message,
                            notificationId = event.notificationId,
                        )
                        if (!shown) {
                            snackbarHostState.showSnackbar("${event.title}: ${event.message}")
                        }
                    }
                }
                is SpendlyEvent.SnackbarMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    LaunchedEffect(uiState.syncError) {
        val err = uiState.syncError
        if (err != null) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearSyncError()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: SpendlyTopTab.HOME.route

    val showTopLevelChrome = uiState.onboardingComplete &&
        com.example.ui.components.isTopLevelNavigationRoute(currentRoute)

    fun navigateTopTab(tab: SpendlyTopTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openAddTransaction(
        type: TransactionType = TransactionType.EXPENSE,
        accountId: String? = null,
        txId: String? = null,
    ) {
        val accParam = accountId ?: ""
        val txParam = txId ?: ""
        navController.navigate("add_transaction?type=${type.name}&accountId=$accParam&txId=$txParam")
    }

    fun performDeleteWithUndo(tx: TransactionRecord) {
        viewModel.deleteTransaction(tx.id)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Deleted \"${tx.description}\"",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDeleteTransaction()
            }
        }
    }

    SpendlyTheme(themeMode = uiState.themeMode) {
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SpendlyBrandMark(sizeDp = 44)
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.6.dp,
                    )
                }
            }
        } else if (!uiState.onboardingComplete) {
            OnboardingScreen(
                initialCurrencyCode = uiState.defaultCurrencyCode,
                initialLanguage = uiState.selectedLanguage,
                onGetStarted = { currencyCode, language ->
                    viewModel.completeOnboarding(currencyCode, language)
                },
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useSideRail = maxWidth >= 600.dp

                com.example.ui.components.LuxuryVaultBackdrop(prominent = false)

                Scaffold(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (showTopLevelChrome && !useSideRail) {
                            SpendlyBottomNavigationBar(
                                currentRoute = currentRoute,
                                onSelectTab = ::navigateTopTab,
                                onAddClick = { openAddTransaction(TransactionType.EXPENSE) },
                            )
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (showTopLevelChrome && useSideRail) {
                            SpendlySideNavigationRail(
                                currentRoute = currentRoute,
                                onSelectTab = ::navigateTopTab,
                                onAddClick = { openAddTransaction(TransactionType.EXPENSE) },
                            )
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            NavHost(
                                navController = navController,
                                startDestination = SpendlyTopTab.HOME.route,
                                enterTransition = {
                                    val toTopTab = com.example.ui.components.isTopLevelNavigationRoute(
                                        targetState.destination.route.orEmpty()
                                    )
                                    if (toTopTab) {
                                        fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing))
                                    } else {
                                        slideIntoContainer(
                                            AnimatedContentTransitionScope.SlideDirection.Start,
                                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                                        ) + fadeIn(animationSpec = tween(220))
                                    }
                                },
                                exitTransition = {
                                    val toTopTab = com.example.ui.components.isTopLevelNavigationRoute(
                                        targetState.destination.route.orEmpty()
                                    )
                                    if (toTopTab) {
                                        fadeOut(animationSpec = tween(180))
                                    } else {
                                        slideOutOfContainer(
                                            AnimatedContentTransitionScope.SlideDirection.Start,
                                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                                        ) + fadeOut(animationSpec = tween(180))
                                    }
                                },
                                popEnterTransition = {
                                    slideIntoContainer(
                                        AnimatedContentTransitionScope.SlideDirection.End,
                                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                                    ) + fadeIn(animationSpec = tween(220))
                                },
                                popExitTransition = {
                                    slideOutOfContainer(
                                        AnimatedContentTransitionScope.SlideDirection.End,
                                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                                    ) + fadeOut(animationSpec = tween(180))
                                },
                            ) {
                                composable(SpendlyTopTab.HOME.route) {
                                    HomeScreen(
                                        uiState = uiState,
                                        onSelectPeriod = viewModel::setSelectedPeriod,
                                        onSelectHomeFilter = viewModel::setHomeFilter,
                                        onToggleTheme = viewModel::setThemeMode,
                                        onTogglePrivacy = {
                                            viewModel.updateProfileAndPreferences(
                                                privacyHideBalances = !uiState.privacyHideBalances
                                            )
                                        },
                                        onOpenSettings = { navigateTopTab(SpendlyTopTab.MORE) },
                                        onAddExpense = { openAddTransaction(TransactionType.EXPENSE) },
                                        onAddIncome = { openAddTransaction(TransactionType.INCOME) },
                                        onAddTransfer = { openAddTransaction(TransactionType.TRANSFER) },
                                        onQuickLogExpense = viewModel::quickLogExpense,
                                        onViewAllTransactions = {
                                            viewModel.setActivityFilters(
                                                period = uiState.selectedPeriod,
                                                type = null,
                                                accountId = null,
                                                categoryId = null,
                                                sortOption = uiState.activitySortOption,
                                            )
                                            navigateTopTab(SpendlyTopTab.ACTIVITY)
                                        },
                                        onManageAccounts = { navController.navigate("accounts") },
                                        onOpenReports = { navController.navigate("reports") },
                                        onOpenAccountDetail = { id -> navController.navigate("account_detail/$id") },
                                        onOpenBudgets = { navigateTopTab(SpendlyTopTab.BUDGETS) },
                                        onOpenTransactionDetail = { inspectedTransaction = it },
                                        onOpenCategoryInActivity = { catId ->
                                            viewModel.setActivityFilters(
                                                period = uiState.selectedPeriod,
                                                type = TransactionType.EXPENSE,
                                                accountId = null,
                                                categoryId = catId,
                                                sortOption = uiState.activitySortOption,
                                            )
                                            navigateTopTab(SpendlyTopTab.ACTIVITY)
                                        },
                                        onOpenSubscriptions = { navController.navigate("subscriptions?preset=") },
                                        onOpenSubscriptionPreset = { presetId ->
                                            navController.navigate("subscriptions?preset=$presetId")
                                        },
                                        isProActive = proState.isProActive,
                                        onOpenProMembership = { navController.navigate("pro_membership") },
                                        onOpenAiCoach = { navController.navigate("ai_coach") },
                                        activeAiPersonaLabel = aiState.selectedPersona.displayName,
                                        activeAiMoodLabel = aiState.selectedMood.label,
                                        activeAiPersona = aiState.selectedPersona,
                                        onClearPreviewData = viewModel::clearAllUserLedger,
                                        onSaveAccount = { existingId, name, type, inst, net, last4, curr, openMinor, limitMinor, desc ->
                                            val savedId = viewModel.saveAccount(
                                                existingId, name, type, inst, net, last4, curr, openMinor, limitMinor, desc
                                            )
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Card \"$name\" added to Wallet")
                                            }
                                            savedId
                                        },
                                    )
                                }

                                composable(SpendlyTopTab.ACTIVITY.route) {
                                    ActivityScreen(
                                        uiState = uiState,
                                        onSearchChange = viewModel::setActivitySearch,
                                        onUpdateFilters = viewModel::setActivityFilters,
                                        onClearFilters = viewModel::clearActivityFilters,
                                        onAddTransaction = { openAddTransaction(TransactionType.EXPENSE) },
                                        onEditTransaction = { tx ->
                                            openAddTransaction(tx.type, tx.accountId, tx.id)
                                        },
                                        onDeleteTransaction = ::performDeleteWithUndo,
                                    )
                                }

                                composable(SpendlyTopTab.BUDGETS.route) {
                                    BudgetsScreen(
                                        uiState = uiState,
                                        onSelectPeriod = viewModel::setSelectedPeriod,
                                        onSaveBudget = { existingId, name, scopeVal, catId, limitMinor, currencyCode, period ->
                                            viewModel.saveBudget(existingId, name, scopeVal, catId, limitMinor, currencyCode, period)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Budget saved")
                                            }
                                        },
                                        onDeleteBudget = { id ->
                                            viewModel.deleteBudget(id)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Budget removed")
                                            }
                                        },
                                        onOpenTransactionDetail = { inspectedTransaction = it },
                                    )
                                }

                                composable(SpendlyTopTab.MORE.route) {
                                    MoreScreen(
                                        uiState = uiState,
                                        onNavigateAccounts = { navController.navigate("accounts") },
                                        onNavigateReports = { navController.navigate("reports") },
                                        onNavigateCategories = { navController.navigate("categories") },
                                        onNavigateImportExport = { navController.navigate("import_export") },
                                        onNavigateCurrency = { navController.navigate("currency_settings") },
                                        onNavigateSettingsDetail = { sec -> navController.navigate("settings_detail/$sec") },
                                        onNavigateSubscriptions = { navController.navigate("subscriptions?preset=") },
                                        onNavigateProMembership = { navController.navigate("pro_membership") },
                                        onNavigateAiCoach = { navController.navigate("ai_coach") },
                                        onNavigateAdmin = { navController.navigate("admin_console") },
                                        isGuestMode = isGuestMode,
                                        isProActive = proState.isProActive,
                                        onClearPreviewData = viewModel::clearAllUserLedger,
                                        onRestoreGuestPreview = viewModel::restoreGuestPreviewWorkspace,
                                        onSignOut = {
                                            if (isGuestMode) {
                                                onExitGuestMode()
                                            } else {
                                                signOutUser(credentialManager = credentialManager, scope = scope)
                                            }
                                        },
                                    )
                                }

                                composable(
                                    route = "add_transaction?type={type}&accountId={accountId}&txId={txId}",
                                    arguments = listOf(
                                        navArgument("type") { type = NavType.StringType; defaultValue = TransactionType.EXPENSE.name },
                                        navArgument("accountId") { type = NavType.StringType; defaultValue = "" },
                                        navArgument("txId") { type = NavType.StringType; defaultValue = "" },
                                    ),
                                ) { entry ->
                                    val typeArg = entry.arguments?.getString("type") ?: TransactionType.EXPENSE.name
                                    val initialType = runCatching { TransactionType.valueOf(typeArg) }.getOrDefault(TransactionType.EXPENSE)
                                    val accArg = entry.arguments?.getString("accountId")?.takeIf { it.isNotBlank() }
                                    val txIdArg = entry.arguments?.getString("txId")?.takeIf { it.isNotBlank() }
                                    val editingTx = txIdArg?.let { id -> uiState.transactions.firstOrNull { it.id == id } }

                                    AddTransactionScreen(
                                        uiState = uiState,
                                        initialType = initialType,
                                        initialAccountId = accArg,
                                        editingTransaction = editingTx,
                                        onNavigateBack = { navController.popBackStack() },
                                        onCreateAccountFirst = {
                                            navController.popBackStack()
                                            navController.navigate("accounts")
                                        },
                                        onSaveTransaction = { existingId, type, amountMinor, currencyCode, accountId, destAccountId, categoryId, desc, merchant, dateMillis, notes ->
                                            viewModel.saveTransaction(
                                                existingId, type, amountMinor, currencyCode, accountId, destAccountId, categoryId, desc, merchant, dateMillis, notes
                                            )
                                            navController.popBackStack()
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    if (existingId != null) "Transaction updated"
                                                    else "${type.label} saved (${MoneyFormatter.formatMinor(amountMinor, currencyCode)})"
                                                )
                                            }
                                        },
                                    )
                                }

                                composable("accounts") {
                                    AccountsScreen(
                                        uiState = uiState,
                                        onNavigateBack = { navController.popBackStack() },
                                        onOpenAccountDetail = { id -> navController.navigate("account_detail/$id") },
                                        onSaveAccount = { existingId, name, type, inst, net, last4, curr, openMinor, limitMinor, desc ->
                                            val savedId = viewModel.saveAccount(
                                                existingId, name, type, inst, net, last4, curr, openMinor, limitMinor, desc
                                            )
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Account \"$name\" saved")
                                            }
                                            savedId
                                        },
                                        onLogExpenseForAccount = { accId ->
                                            openAddTransaction(TransactionType.EXPENSE, accountId = accId)
                                        },
                                    )
                                }

                                composable(
                                    route = "account_detail/{accountId}",
                                    arguments = listOf(navArgument("accountId") { type = NavType.StringType }),
                                ) { entry ->
                                    val accId = entry.arguments?.getString("accountId") ?: ""
                                    AccountDetailScreen(
                                        accountId = accId,
                                        uiState = uiState,
                                        onNavigateBack = { navController.popBackStack() },
                                        onRecordTransactionForAccount = { id ->
                                            openAddTransaction(TransactionType.EXPENSE, accountId = id)
                                        },
                                        onSaveAccount = { existingId, name, type, inst, net, last4, curr, openMinor, limitMinor, desc ->
                                            val savedId = viewModel.saveAccount(
                                                existingId, name, type, inst, net, last4, curr, openMinor, limitMinor, desc
                                            )
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Account updated")
                                            }
                                            savedId
                                        },
                                        onToggleArchive = { id ->
                                            viewModel.toggleArchiveAccount(id)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Account archive status updated")
                                            }
                                        },
                                        onDeleteAccount = { id ->
                                            viewModel.deleteAccount(id)
                                            com.example.util.CardArtStore.clearAllArt(context, id)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Account deleted")
                                            }
                                        },
                                        onOpenTransactionDetail = { inspectedTransaction = it },
                                    )
                                }

                                composable("reports") {
                                    ReportsScreen(
                                        uiState = uiState,
                                        onNavigateBack = { navController.popBackStack() },
                                        onSelectReportPeriod = viewModel::setReportPeriod,
                                        onOpenCategoryInActivity = { catId ->
                                            viewModel.setActivityFilters(
                                                period = null,
                                                type = TransactionType.EXPENSE,
                                                accountId = null,
                                                categoryId = catId,
                                                sortOption = uiState.activitySortOption,
                                            )
                                            navigateTopTab(SpendlyTopTab.ACTIVITY)
                                        },
                                        onAddTransaction = { openAddTransaction(TransactionType.EXPENSE) },
                                    )
                                }

                                composable("categories") {
                                    CategoriesScreen(
                                        uiState = uiState,
                                        onNavigateBack = { navController.popBackStack() },
                                        onAddCategory = { name, type, icon ->
                                            viewModel.addCategory(name, type, icon)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Category \"$name\" added")
                                            }
                                        },
                                    )
                                }

                                composable("import_export") {
                                    ImportExportScreen(
                                        uiState = uiState,
                                        onNavigateBack = { navController.popBackStack() },
                                        isDuplicateCandidate = viewModel::isDuplicateCandidate,
                                        onCommitCsvImport = viewModel::commitCsvImport,
                                    )
                                }

                                composable(
                                    route = "subscriptions?preset={preset}",
                                    arguments = listOf(
                                        navArgument("preset") {
                                            type = NavType.StringType
                                            defaultValue = ""
                                        },
                                    ),
                                ) { entry ->
                                    val presetArg = entry.arguments?.getString("preset")?.takeIf { it.isNotBlank() }
                                    SubscriptionsScreen(
                                        uiState = uiState,
                                        onNavigateBack = { navController.popBackStack() },
                                        onSaveSubscription = viewModel::saveSubscription,
                                        onToggleStatus = viewModel::toggleSubscriptionStatus,
                                        onRecordPayment = viewModel::recordSubscriptionPayment,
                                        onDeleteSubscription = viewModel::deleteSubscription,
                                        initialPresetId = presetArg,
                                        proState = proState,
                                        onOpenProMembership = { navController.navigate("pro_membership") },
                                    )
                                }

                                composable("admin_console") {
                                    AdminConsoleScreen(
                                        uiState = uiState,
                                        onNavigateBack = { navController.popBackStack() },
                                        onSavePublicAppConfig = viewModel::savePublicAppConfig,
                                        onSaveAdminConfig = viewModel::saveAdminConfig,
                                        onClearPersonalLedger = viewModel::clearAllUserLedger,
                                        proState = proState,
                                        onRefreshPlayBilling = { billingManager.refreshNow() },
                                    )
                                }

                                composable("pro_membership") {
                                    ProMembershipScreen(
                                        proState = proState,
                                        onNavigateBack = { navController.popBackStack() },
                                        onSubscribe = { plan ->
                                            val err = billingManager.launchSubscriptionPurchase(
                                                activity = context.findActivity(),
                                                plan = plan,
                                            )
                                            if (err != null) {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(err)
                                                }
                                            }
                                        },
                                        onRefreshPurchases = { billingManager.refreshNow() },
                                        onManageInPlayStore = {
                                            SpendlyBillingManager.openPlaySubscriptionManagement(
                                                context = context,
                                                activeProductId = proState.activeProductId,
                                            )
                                        },
                                    )
                                }

                                composable("ai_coach") {
                                    AiCoachScreen(
                                        ledgerState = uiState,
                                        aiState = aiState,
                                        isProActive = proState.isProActive,
                                        onNavigateBack = { navController.popBackStack() },
                                        onSelectPersona = aiViewModel::selectPersona,
                                        onSelectMood = aiViewModel::selectMood,
                                        onSelectLanguage = aiViewModel::selectLanguage,
                                        onSendPrompt = { prompt ->
                                            aiViewModel.sendMessage(
                                                rawPrompt = prompt,
                                                ledgerState = uiState,
                                                isProActive = proState.isProActive,
                                            )
                                        },
                                        onRetryLastPrompt = {
                                            aiViewModel.retryLastPrompt(
                                                ledgerState = uiState,
                                                isProActive = proState.isProActive,
                                            )
                                        },
                                        onClearHistory = aiViewModel::clearHistory,
                                        onRunLedgerAudit = {
                                            aiViewModel.runFullLedgerAudit(
                                                ledgerState = uiState,
                                                isProActive = proState.isProActive,
                                            )
                                        },
                                        onAskTutorial = { topic ->
                                            aiViewModel.askTutorial(
                                                topic = topic,
                                                ledgerState = uiState,
                                                isProActive = proState.isProActive,
                                            )
                                        },
                                        onOpenDestination = { route ->
                                            when (route) {
                                                "home" -> navigateTopTab(SpendlyTopTab.HOME)
                                                "activity" -> navigateTopTab(SpendlyTopTab.ACTIVITY)
                                                "budgets" -> navigateTopTab(SpendlyTopTab.BUDGETS)
                                                "subscriptions" -> navController.navigate("subscriptions?preset=")
                                                "accounts", "pro_membership", "reports", "import_export", "currency_settings" ->
                                                    navController.navigate(route)
                                            }
                                        },
                                        onExecuteAction = { msgId, proposal ->
                                            val resolvedCurrency = proposal.currencyCode.ifBlank { uiState.defaultCurrencyCode }
                                            when (proposal.actionType) {
                                                AiActionType.LOG_EXPENSE -> {
                                                    val catId = uiState.categoryById(proposal.categoryId)?.id ?: "cat_other_expense"
                                                    viewModel.quickLogExpense(
                                                        amountMinor = proposal.amountMinor.coerceAtLeast(1L),
                                                        categoryId = catId,
                                                        dateMillis = System.currentTimeMillis(),
                                                        accountId = uiState.activeAccounts.firstOrNull()?.id,
                                                        note = proposal.title.ifBlank { "AI logged expense" },
                                                    )
                                                    aiViewModel.markActionExecuted(msgId)
                                                }
                                                AiActionType.LOG_INCOME -> {
                                                    val accId = uiState.activeAccounts.firstOrNull()?.id
                                                        ?: viewModel.saveAccount(
                                                            existingId = null,
                                                            name = "Cash Wallet",
                                                            type = AccountType.CASH_WALLET,
                                                            institutionName = "Personal",
                                                            cardNetwork = "",
                                                            lastFour = "",
                                                            currencyCode = resolvedCurrency,
                                                            openingBalanceMinor = 0L,
                                                            creditLimitMinor = null,
                                                            description = "Wallet created by AI Partner",
                                                        )
                                                    val catId = uiState.categoryById(proposal.categoryId)?.id ?: "cat_salary"
                                                    viewModel.saveTransaction(
                                                        existingId = null,
                                                        type = TransactionType.INCOME,
                                                        amountMinor = proposal.amountMinor.coerceAtLeast(1L),
                                                        currencyCode = resolvedCurrency,
                                                        accountId = accId,
                                                        destinationAccountId = null,
                                                        categoryId = catId,
                                                        description = proposal.title.ifBlank { "AI logged income" },
                                                        merchant = "",
                                                        dateMillis = System.currentTimeMillis(),
                                                        notes = "Logged via AI Partner",
                                                    )
                                                    aiViewModel.markActionExecuted(msgId)
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar("Income logged (${MoneyFormatter.formatMinor(proposal.amountMinor, resolvedCurrency)})")
                                                    }
                                                }
                                                AiActionType.CREATE_BUDGET -> {
                                                    val validCat = uiState.categoryById(proposal.categoryId)?.takeIf {
                                                        it.type == TransactionType.EXPENSE
                                                    }
                                                    val scopeVal = if (validCat != null) BudgetScope.CATEGORY else BudgetScope.OVERALL
                                                    viewModel.saveBudget(
                                                        existingId = null,
                                                        name = proposal.title.ifBlank { validCat?.name ?: "Monthly Limit" },
                                                        scope = scopeVal,
                                                        categoryId = validCat?.id,
                                                        limitMinor = proposal.amountMinor.coerceAtLeast(100L),
                                                        currencyCode = resolvedCurrency,
                                                        period = uiState.selectedPeriod,
                                                    )
                                                    aiViewModel.markActionExecuted(msgId)
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar("Budget created (${MoneyFormatter.formatMinor(proposal.amountMinor, resolvedCurrency)})")
                                                    }
                                                }
                                                AiActionType.CREATE_SUBSCRIPTION -> {
                                                    val accId = uiState.activeAccounts.firstOrNull()?.id ?: ""
                                                    viewModel.saveSubscription(
                                                        existingId = null,
                                                        name = proposal.title.ifBlank { "Subscription" },
                                                        merchant = proposal.title.ifBlank { "Merchant" },
                                                        amountMinor = proposal.amountMinor.coerceAtLeast(1L),
                                                        currencyCode = resolvedCurrency,
                                                        billingCycle = BillingCycle.MONTHLY,
                                                        nextBillingDateMillis = System.currentTimeMillis() + 30L * 86_400_000L,
                                                        accountId = accId,
                                                        categoryId = proposal.categoryId,
                                                        status = SubscriptionStatus.ACTIVE,
                                                        remindDaysBefore = 2,
                                                        notes = "Added via AI Partner",
                                                        brandColorHex = "#0B4F8A",
                                                    )
                                                    aiViewModel.markActionExecuted(msgId)
                                                }
                                                AiActionType.OPEN_SCREEN -> {
                                                    aiViewModel.markActionExecuted(msgId)
                                                    when (proposal.targetRoute) {
                                                        "home" -> navigateTopTab(SpendlyTopTab.HOME)
                                                        "activity" -> navigateTopTab(SpendlyTopTab.ACTIVITY)
                                                        "budgets" -> navigateTopTab(SpendlyTopTab.BUDGETS)
                                                        "subscriptions" -> navController.navigate("subscriptions?preset=")
                                                        "accounts", "pro_membership", "reports", "import_export", "currency_settings" ->
                                                            navController.navigate(proposal.targetRoute)
                                                    }
                                                }
                                                AiActionType.NONE -> Unit
                                            }
                                        },
                                        onOpenProMembership = { navController.navigate("pro_membership") },
                                    )
                                }

                                composable("currency_settings") {
                                    CurrencySettingsScreen(
                                        uiState = uiState,
                                        onNavigateBack = { navController.popBackStack() },
                                        onSetDefaultCurrency = { code ->
                                            viewModel.setDefaultCurrency(code)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Default currency updated to $code")
                                            }
                                        },
                                    )
                                }

                                composable(
                                    route = "settings_detail/{section}",
                                    arguments = listOf(navArgument("section") { type = NavType.StringType }),
                                ) { entry ->
                                    val section = entry.arguments?.getString("section") ?: "about"
                                    SettingsDetailScreen(
                                        section = section,
                                        uiState = uiState,
                                        onNavigateBack = { navController.popBackStack() },
                                        onSetThemeMode = viewModel::setThemeMode,
                                        onSetLanguage = viewModel::setLanguage,
                                        onUpdatePreferences = { name, alerts, digest, hideBal ->
                                            viewModel.updateProfileAndPreferences(
                                                profileName = name,
                                                budgetAlertsEnabled = alerts,
                                                weeklyDigestEnabled = digest,
                                                privacyHideBalances = hideBal,
                                            )
                                        },
                                        onUpdateDailyReminder = { enabled ->
                                            viewModel.updateProfileAndPreferences(dailyReminderEnabled = enabled)
                                        },
                                        isGuestMode = isGuestMode,
                                        onSignOut = {
                                            if (isGuestMode) {
                                                onExitGuestMode()
                                            } else {
                                                signOutUser(credentialManager = credentialManager, scope = scope)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedTransaction?.let { tx ->
        TransactionDetailSheet(
            transaction = tx,
            uiState = uiState,
            onDismiss = { inspectedTransaction = null },
            onEdit = {
                inspectedTransaction = null
                openAddTransaction(tx.type, tx.accountId, tx.id)
            },
            onRequestDelete = {
                inspectedTransaction = null
                pendingDeleteTransaction = tx
            },
        )
    }

    pendingDeleteTransaction?.let { tx ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTransaction = null },
            title = { Text("Delete Transaction?") },
            text = {
                Text("Remove \"${tx.description}\" (${MoneyFormatter.formatMinor(tx.amountMinor, tx.currencyCode)})?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        performDeleteWithUndo(tx)
                        pendingDeleteTransaction = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingDeleteTransaction = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}
