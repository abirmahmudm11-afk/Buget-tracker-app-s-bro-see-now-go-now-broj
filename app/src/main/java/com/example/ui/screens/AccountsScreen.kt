package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AccountRecord
import com.example.model.AccountType
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.ui.components.AccountLedgerCard
import com.example.ui.components.CardFinishPreset
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.Interactive3DWalletCard
import com.example.ui.components.LedgerGroupCard
import com.example.ui.components.SearchableCurrencySheet
import com.example.ui.components.TransactionLedgerRow
import com.example.ui.components.WalletDeckStage
import com.example.ui.components.pressBounce
import com.example.ui.components.touchSpringCard
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.theme.SpendlyTheme
import com.example.ui.theme.SpendlyTokens
import com.example.util.CardArtStore
import com.example.util.CurrencyCatalog
import com.example.util.GoogleWalletDeviceStatus
import com.example.util.GoogleWalletHelper
import com.example.util.popularWalletCardPresets
import com.example.util.MoneyFormatter
import com.example.viewmodel.SpendlyUiState
import java.util.Locale
import java.util.UUID
import kotlin.math.pow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    uiState: SpendlyUiState,
    onNavigateBack: () -> Unit,
    onOpenAccountDetail: (String) -> Unit,
    onSaveAccount: (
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
    ) -> String,
    onLogExpenseForAccount: ((String) -> Unit)? = null,
) {
    var showArchived by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountRecord?>(null) }
    var showAccountForm by remember { mutableStateOf(false) }
    var autoLaunchCardScan by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var walletStatus by remember { mutableStateOf(GoogleWalletDeviceStatus.CHECKING) }
    LaunchedEffect(Unit) {
        GoogleWalletHelper.checkGooglePayReady(context) { status ->
            walletStatus = status
        }
    }

    val semantic = SpendlyTheme.semantic
    val baseCode = uiState.defaultCurrencyCode
    val hide = uiState.privacyHideBalances
    val netPositionMinor = uiState.totalAssetsBaseMinor - uiState.totalCreditOutstandingBaseMinor

    val displayedSummaries = remember(uiState.accountSummaries, showArchived) {
        uiState.accountSummaries.filter { it.account.isArchived == showArchived }
    }
    val monthlyExpenseByAccount = remember(uiState.monthlyTransactions) {
        uiState.monthlyTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.accountId }
            .mapValues { (_, txs) -> txs.sumOf { it.amountMinor } }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                title = {
                    Text(
                        "Wallet & Accounts",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.pressBounce().testTag("accounts_back"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            editingAccount = null
                            autoLaunchCardScan = false
                            showAccountForm = true
                        },
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .pressBounce(pressScale = 0.94f)
                            .testTag("add_account_button"),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.padding(2.dp))
                        Text("Add Card")
                    }
                },
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val isWide = maxWidth >= 720.dp
            val maxContentWidth = if (isWide) 1040.dp else 860.dp

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = maxContentWidth)
                    .fillMaxSize()
                    .testTag("accounts_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    val distinctCurrencies = remember(uiState.activeAccounts) {
                        uiState.activeAccounts.map { it.currencyCode }.distinct().size
                    }
                    val totalMagnitude = (uiState.totalAssetsBaseMinor + uiState.totalCreditOutstandingBaseMinor).coerceAtLeast(1L)
                    val assetsShare = if (uiState.totalAssetsBaseMinor + uiState.totalCreditOutstandingBaseMinor > 0L) {
                        (uiState.totalAssetsBaseMinor.toFloat() / totalMagnitude.toFloat()).coerceIn(0.05f, 0.95f)
                    } else 1f

                    Surface(
                        modifier = Modifier.touchSpringCard(pressScale = 0.982f, maxTiltDeg = 5f, hapticOnPress = true),
                        shape = RoundedCornerShape(SpendlyTokens.HeroRadius),
                        color = semantic.heroSurface,
                        border = BorderStroke(1.dp, semantic.heroBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "NET MANUAL POSITION",
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                        color = semantic.heroGold,
                                    )
                                    Text(
                                        text = if (hide) "••••••" else MoneyFormatter.formatMinor(netPositionMinor, baseCode),
                                        style = MoneyHeroStyle,
                                        color = semantic.onHeroSurface,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = semantic.onHeroWell,
                                    border = BorderStroke(0.8.dp, semantic.heroBorder),
                                ) {
                                    Text(
                                        text = "${uiState.activeAccounts.size} active • $distinctCurrencies ${if (distinctCurrencies == 1) "currency" else "currencies"}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = semantic.onHeroSurface,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    )
                                }
                            }

                            if (uiState.totalAssetsBaseMinor > 0L || uiState.totalCreditOutstandingBaseMinor > 0L) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(semantic.onHeroWell),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(assetsShare)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(semantic.heroAccent),
                                    )
                                    if (uiState.totalCreditOutstandingBaseMinor > 0L) {
                                        Box(
                                            modifier = Modifier
                                                .weight((1f - assetsShare).coerceAtLeast(0.05f))
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(semantic.heroWarn),
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(11.dp),
                                    color = semantic.onHeroWell,
                                    border = BorderStroke(1.dp, semantic.heroBorder),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            "ASSETS",
                                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                            color = semantic.heroAccent,
                                        )
                                        Text(
                                            text = if (hide) "••••" else MoneyFormatter.formatMinor(uiState.totalAssetsBaseMinor, baseCode),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = semantic.onHeroSurface,
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(11.dp),
                                    color = semantic.onHeroWell,
                                    border = BorderStroke(1.dp, semantic.heroBorder),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            "CREDIT DUE",
                                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                            color = semantic.heroWarn,
                                        )
                                        Text(
                                            text = if (hide) "••••" else MoneyFormatter.formatMinor(uiState.totalCreditOutstandingBaseMinor, baseCode),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = semantic.onHeroSurface,
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = semantic.onHeroSurfaceMuted,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Customize each card with real photos, bank logos & network styles.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.onHeroSurfaceMuted,
                                )
                            }
                        }
                    }
                }

                if (uiState.publicAppConfig.walletBridgeEnabled) {
                    item {
                        val statusBadgeText = when (walletStatus) {
                            GoogleWalletDeviceStatus.CHECKING -> "Checking Wallet"
                            GoogleWalletDeviceStatus.READY_WITH_SAVED_CARDS -> "Wallet Ready"
                            GoogleWalletDeviceStatus.GOOGLE_PAY_SUPPORTED_NO_CARDS -> "GPay Supported"
                            GoogleWalletDeviceStatus.UNAVAILABLE -> "Manual / Scan"
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("google_wallet_bridge_card"),
                            shape = RoundedCornerShape(SpendlyTokens.CardRadius),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, semantic.surfaceBorder),
                        ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = "Real Cards & Google Wallet",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        )
                                        Text(
                                            text = "Scan physical Visa/MC/Amex or check Google Wallet",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = statusBadgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Google does not provide a user-consent permission to auto-import saved cards from Google Wallet. Open Google Wallet to view your card, scan it with Play Services, or enter the last 4 digits — Spendly never stores full numbers or CVV.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        editingAccount = null
                                        autoLaunchCardScan = true
                                        showAccountForm = true
                                    },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .pressBounce(pressScale = 0.95f)
                                        .testTag("accounts_add_via_scan_button"),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.padding(3.dp))
                                    Text("Scan Real Card")
                                }
                                OutlinedButton(
                                    onClick = { GoogleWalletHelper.openGoogleWalletApp(context) },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .pressBounce(pressScale = 0.95f)
                                        .testTag("accounts_open_google_wallet_button"),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.padding(3.dp))
                                    Text("Open Wallet")
                                }
                            }
                        }
                    }
                    }
                }

                item {
                    val chipColors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    val chipBorder = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                        selectedBorderColor = MaterialTheme.colorScheme.primary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !showArchived,
                            onClick = { showArchived = false },
                            label = { Text("Active (${uiState.activeAccounts.size})") },
                            shape = RoundedCornerShape(10.dp),
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier.pressBounce(pressScale = 0.94f).testTag("accounts_tab_active"),
                        )
                        FilterChip(
                            selected = showArchived,
                            onClick = { showArchived = true },
                            label = { Text("Archived (${uiState.archivedAccounts.size})") },
                            shape = RoundedCornerShape(10.dp),
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier.pressBounce(pressScale = 0.94f).testTag("accounts_tab_archived"),
                        )
                    }
                }

                if (displayedSummaries.isEmpty()) {
                    item {
                        EmptyLedgerState(
                            title = if (showArchived) "No archived accounts" else "No cards or accounts yet",
                            subtitle = if (showArchived) {
                                "Archived accounts hide from new transaction pickers while keeping historical records intact."
                            } else {
                                "Add a Visa, Mastercard, Amex, debit card, bank account, or cash wallet with your own photo and logo."
                            },
                            actionLabel = if (showArchived) "View Active Accounts" else "Add Card or Account",
                            onActionClick = {
                                if (showArchived) showArchived = false
                                else {
                                    editingAccount = null
                                    showAccountForm = true
                                }
                            },
                        )
                    }
                } else if (isWide) {
                    val pairs = displayedSummaries.chunked(2)
                    items(pairs, key = { pair -> pair.joinToString("_") { it.account.id } }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { summary ->
                                Box(modifier = Modifier.weight(1f)) {
                                    AccountLedgerCard(
                                        summary = summary,
                                        defaultCurrencyCode = baseCode,
                                        hideBalances = hide,
                                        onClick = { onOpenAccountDetail(summary.account.id) },
                                        monthlyExpenseMinor = monthlyExpenseByAccount[summary.account.id],
                                        onQuickSpend = onLogExpenseForAccount?.let { cb -> { cb(summary.account.id) } },
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(displayedSummaries, key = { it.account.id }) { summary ->
                        AccountLedgerCard(
                            summary = summary,
                            defaultCurrencyCode = baseCode,
                            hideBalances = hide,
                            onClick = { onOpenAccountDetail(summary.account.id) },
                            monthlyExpenseMinor = monthlyExpenseByAccount[summary.account.id],
                            onQuickSpend = onLogExpenseForAccount?.let { cb -> { cb(summary.account.id) } },
                        )
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    if (showAccountForm) {
        AccountFormSheet(
            initialCurrency = uiState.defaultCurrencyCode,
            editingAccount = editingAccount,
            autoLaunchCardScan = autoLaunchCardScan,
            onDismiss = {
                autoLaunchCardScan = false
                showAccountForm = false
            },
            onSave = { name, type, institution, network, lastFour, currency, openingMinor, creditLimitMinor, desc ->
                val savedId = onSaveAccount(
                    editingAccount?.id,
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
                autoLaunchCardScan = false
                showAccountForm = false
                savedId
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailScreen(
    accountId: String,
    uiState: SpendlyUiState,
    onNavigateBack: () -> Unit,
    onRecordTransactionForAccount: (String) -> Unit,
    onSaveAccount: (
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
    ) -> String,
    onToggleArchive: (String) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onOpenTransactionDetail: (TransactionRecord) -> Unit,
) {
    val summary = uiState.accountSummaries.firstOrNull { it.account.id == accountId }
    var showEditSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var hasNavigatedBack by remember { mutableStateOf(false) }
    val safeNavigateBack: () -> Unit = {
        if (!hasNavigatedBack) {
            hasNavigatedBack = true
            onNavigateBack()
        }
    }
    val semantic = SpendlyTheme.semantic
    val context = LocalContext.current
    val artVersion by CardArtStore.version.collectAsStateWithLifecycle()

    if (summary == null) {
        LaunchedEffectFallback(safeNavigateBack)
        return
    }

    val account = summary.account
    val artPrefs = remember(account.id, artVersion) {
        CardArtStore.getCardArt(context, account.id)
    }
    val accountTransactions = remember(uiState.transactions, accountId) {
        uiState.transactions
            .filter { it.accountId == accountId || it.destinationAccountId == accountId }
            .sortedByDescending { it.dateMillis }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                title = {
                    Text(
                        account.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = safeNavigateBack,
                        modifier = Modifier.pressBounce().testTag("account_detail_back"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showEditSheet = true },
                        modifier = Modifier.pressBounce().testTag("account_detail_edit"),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit account")
                    }
                    IconButton(
                        onClick = { onToggleArchive(account.id) },
                        modifier = Modifier.pressBounce().testTag("account_detail_archive"),
                    ) {
                        Icon(
                            imageVector = if (account.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                            contentDescription = if (account.isArchived) "Unarchive account" else "Archive account",
                        )
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.pressBounce().testTag("account_detail_delete"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete account",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val isWide = maxWidth >= 760.dp

            if (isWide) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 1120.dp)
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.92f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        WalletDeckStage {
                            Interactive3DWalletCard(
                                account = account,
                                balanceMinor = summary.calculatedBalanceMinor,
                                hideBalances = uiState.privacyHideBalances,
                                artPrefs = artPrefs,
                                enableDragTilt = true,
                                secondaryHint = "Drag to tilt • Tap to flip",
                                testTag = "account_detail_3d_card",
                            )
                        }
                        AccountDetailActionButtons(
                            isArchived = account.isArchived,
                            onRecord = { onRecordTransactionForAccount(account.id) },
                            onCustomize = { showEditSheet = true },
                        )
                        if (account.description.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(SpendlyTokens.CardRadius),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, semantic.surfaceBorder),
                            ) {
                                Text(
                                    text = account.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                )
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1.08f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            Text(
                                text = "Account History (${accountTransactions.size})",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        if (accountTransactions.isEmpty()) {
                            item {
                                EmptyLedgerState(
                                    title = "No activity for this account",
                                    subtitle = "Transactions recorded against ${account.name} appear here.",
                                    actionLabel = "Add Transaction",
                                    onActionClick = { onRecordTransactionForAccount(account.id) },
                                )
                            }
                        } else {
                            item {
                                LedgerGroupCard {
                                    accountTransactions.forEachIndexed { idx, tx ->
                                        TransactionLedgerRow(
                                            transaction = tx,
                                            category = uiState.categoryById(tx.categoryId),
                                            accountName = uiState.accountById(tx.accountId)?.name ?: "Account",
                                            destinationAccountName = tx.destinationAccountId?.let { uiState.accountById(it)?.name },
                                            defaultCurrencyCode = uiState.defaultCurrencyCode,
                                            convertedBaseMinor = uiState.convertToBase(tx.amountMinor, tx.currencyCode),
                                            hideBalances = uiState.privacyHideBalances,
                                            onClick = { onOpenTransactionDetail(tx) },
                                            grouped = true,
                                        )
                                        if (idx < accountTransactions.lastIndex) {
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
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        WalletDeckStage {
                            Interactive3DWalletCard(
                                account = account,
                                balanceMinor = summary.calculatedBalanceMinor,
                                hideBalances = uiState.privacyHideBalances,
                                artPrefs = artPrefs,
                                enableDragTilt = true,
                                secondaryHint = "Drag to tilt • Tap to flip",
                                testTag = "account_detail_3d_card",
                            )
                        }
                    }

                    item {
                        AccountDetailActionButtons(
                            isArchived = account.isArchived,
                            onRecord = { onRecordTransactionForAccount(account.id) },
                            onCustomize = { showEditSheet = true },
                        )
                    }

                    if (account.description.isNotBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(SpendlyTokens.CardRadius),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, semantic.surfaceBorder),
                            ) {
                                Text(
                                    text = account.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Account History (${accountTransactions.size})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }

                    if (accountTransactions.isEmpty()) {
                        item {
                            EmptyLedgerState(
                                title = "No activity for this account",
                                subtitle = "Transactions recorded against ${account.name} appear here.",
                                actionLabel = "Add Transaction",
                                onActionClick = { onRecordTransactionForAccount(account.id) },
                            )
                        }
                    } else {
                        item {
                            LedgerGroupCard {
                                accountTransactions.forEachIndexed { idx, tx ->
                                    TransactionLedgerRow(
                                        transaction = tx,
                                        category = uiState.categoryById(tx.categoryId),
                                        accountName = uiState.accountById(tx.accountId)?.name ?: "Account",
                                        destinationAccountName = tx.destinationAccountId?.let { uiState.accountById(it)?.name },
                                        defaultCurrencyCode = uiState.defaultCurrencyCode,
                                        convertedBaseMinor = uiState.convertToBase(tx.amountMinor, tx.currencyCode),
                                        hideBalances = uiState.privacyHideBalances,
                                        onClick = { onOpenTransactionDetail(tx) },
                                        grouped = true,
                                    )
                                    if (idx < accountTransactions.lastIndex) {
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

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }

    if (showEditSheet) {
        AccountFormSheet(
            initialCurrency = account.currencyCode,
            editingAccount = account,
            onDismiss = { showEditSheet = false },
            onSave = { name, type, institution, network, lastFour, currency, openingMinor, creditLimitMinor, desc ->
                val savedId = onSaveAccount(
                    account.id,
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
                showEditSheet = false
                savedId
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${account.name}?") },
            text = {
                Text(
                    "Deleting this account also removes its ${accountTransactions.size} linked transaction(s). Choose Archive if you want to keep historical reports."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount(account.id)
                        safeNavigateBack()
                    },
                    modifier = Modifier
                        .pressBounce(pressScale = 0.94f)
                        .testTag("account_delete_confirm_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showDeleteConfirm = false
                        onToggleArchive(account.id)
                    },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .pressBounce(pressScale = 0.94f)
                        .testTag("account_archive_instead_button"),
                ) {
                    Text("Archive Instead")
                }
            },
        )
    }
}

@Composable
private fun AccountDetailActionButtons(
    isArchived: Boolean,
    onRecord: () -> Unit,
    onCustomize: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(
            onClick = onRecord,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .pressBounce(enabled = !isArchived, pressScale = 0.95f)
                .testTag("account_detail_add_tx"),
            shape = RoundedCornerShape(12.dp),
            enabled = !isArchived,
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.padding(3.dp))
            Text(if (isArchived) "Archived" else "Record Entry")
        }
        OutlinedButton(
            onClick = onCustomize,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier = Modifier.height(50.dp).pressBounce(pressScale = 0.95f),
            shape = RoundedCornerShape(12.dp),
        ) {
            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.padding(3.dp))
            Text("Customize Card")
        }
    }
}

@Composable
private fun LaunchedEffectFallback(onNavigateBack: () -> Unit) {
    LaunchedEffect(Unit) { onNavigateBack() }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AccountFormSheet(
    initialCurrency: String,
    editingAccount: AccountRecord?,
    autoLaunchCardScan: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        type: AccountType,
        institution: String,
        network: String,
        lastFour: String,
        currencyCode: String,
        openingBalanceMinor: Long,
        creditLimitMinor: Long?,
        description: String,
    ) -> String,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val artKey = remember(editingAccount?.id) {
        editingAccount?.id ?: "draft_${UUID.randomUUID().toString().take(8)}"
    }
    val isCreatingNew = editingAccount == null

    var nickname by remember { mutableStateOf(editingAccount?.name ?: "") }
    var selectedType by remember { mutableStateOf(editingAccount?.type ?: AccountType.DEBIT_CARD) }
    var institution by remember { mutableStateOf(editingAccount?.institutionName ?: "") }
    var cardNetwork by remember { mutableStateOf(editingAccount?.cardNetwork ?: "Visa") }
    var lastFour by remember { mutableStateOf(editingAccount?.lastFour ?: "") }
    var currencyCode by remember { mutableStateOf(editingAccount?.currencyCode ?: initialCurrency) }
    var openingBalanceText by remember {
        val initialCode = editingAccount?.currencyCode ?: initialCurrency
        val initialSpec = CurrencyCatalog.findByCode(initialCode)
        mutableStateOf(
            if (editingAccount != null && editingAccount.openingBalanceMinor != 0L) {
                val div = 10.0.pow(initialSpec.minorDecimals.toDouble())
                String.format(Locale.US, "%.${initialSpec.minorDecimals}f", editingAccount.openingBalanceMinor / div)
            } else if (initialSpec.minorDecimals == 0) {
                "0"
            } else {
                "0.00"
            }
        )
    }
    var creditLimitText by remember {
        mutableStateOf(
            editingAccount?.creditLimitMinor?.let {
                val spec = CurrencyCatalog.findByCode(editingAccount.currencyCode)
                val div = 10.0.pow(spec.minorDecimals.toDouble())
                String.format(Locale.US, "%.${spec.minorDecimals}f", it / div)
            } ?: ""
        )
    }
    var description by remember { mutableStateOf(editingAccount?.description ?: "") }
    var validThruText by remember(artKey) {
        mutableStateOf(CardArtStore.getCardArt(context, artKey).validThru ?: "")
    }

    val artVersion by CardArtStore.version.collectAsStateWithLifecycle()
    val artPrefs = remember(artKey, artVersion) {
        CardArtStore.getCardArt(context, artKey)
    }

    val cardPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                CardArtStore.saveCardPhotoFromUri(context, artKey, uri)
            }
        }
    }

    val cardLogoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                CardArtStore.saveCardLogoFromUri(context, artKey, uri)
            }
        }
    }

    var typeDropdownOpen by remember { mutableStateOf(false) }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var lastFourError by remember { mutableStateOf<String?>(null) }
    var validThruError by remember { mutableStateOf<String?>(null) }
    var balanceError by remember { mutableStateOf<String?>(null) }
    var creditLimitError by remember { mutableStateOf<String?>(null) }
    var isScanningCard by remember { mutableStateOf(false) }
    var cardScanStatusMessage by remember { mutableStateOf<String?>(null) }
    var isScanSuccess by remember { mutableStateOf(false) }
    val nameBringIntoView = remember { BringIntoViewRequester() }

    val cardScanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        isScanningCard = false
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val scanned = GoogleWalletHelper.parseRecognizedCardResult(result.data)
            if (scanned != null) {
                if (!selectedType.supportsCardDetails) {
                    selectedType = AccountType.DEBIT_CARD
                }
                cardNetwork = scanned.network
                lastFour = scanned.lastFour
                lastFourError = null
                if (scanned.validThru.isNotBlank()) {
                    validThruText = scanned.validThru
                    validThruError = null
                    CardArtStore.setValidThru(context, artKey, scanned.validThru)
                }
                if (artPrefs.finishId == null && scanned.suggestedFinishId != null) {
                    CardArtStore.setFinishId(context, artKey, scanned.suggestedFinishId)
                }
                if (nickname.isBlank()) {
                    nickname = "${scanned.network} ••${scanned.lastFour}"
                    nameError = null
                }
                isScanSuccess = true
                val expSuffix = if (scanned.validThru.isNotBlank()) " (${scanned.validThru})" else ""
                cardScanStatusMessage = "Scanned ${scanned.network} ••${scanned.lastFour}$expSuffix. Full card number discarded."
            } else {
                isScanSuccess = false
                cardScanStatusMessage = "Could not detect card digits clearly. Adjust lighting or enter last 4 digits manually."
            }
        }
    }

    val launchPhysicalCardScan = {
        isScanningCard = true
        cardScanStatusMessage = null
        GoogleWalletHelper.requestPaymentCardRecognition(
            context = context,
            onIntentSenderReady = { sender ->
                isScanningCard = false
                runCatching {
                    cardScanLauncher.launch(IntentSenderRequest.Builder(sender).build())
                }.onFailure {
                    isScanSuccess = false
                    cardScanStatusMessage = "Unable to open Google Play card scanner. Enter last 4 digits and MM/YY below."
                }
            },
            onUnavailable = { message ->
                isScanningCard = false
                isScanSuccess = false
                cardScanStatusMessage = message
            },
        )
    }

    LaunchedEffect(autoLaunchCardScan) {
        if (autoLaunchCardScan) {
            launchPhysicalCardScan()
        }
    }

    val previewAccount = remember(
        artKey, nickname, selectedType, institution, cardNetwork, lastFour, currencyCode, creditLimitText
    ) {
        AccountRecord(
            id = artKey,
            name = nickname.ifBlank { "My Card" },
            type = selectedType,
            institutionName = institution.ifBlank { "Bank / Provider" },
            cardNetwork = if (selectedType.supportsCardDetails) cardNetwork else "",
            lastFour = if (selectedType.supportsCardDetails) lastFour else "",
            currencyCode = currencyCode,
            openingBalanceMinor = MoneyFormatter.parseMajorToMinor(openingBalanceText, currencyCode) ?: 0L,
            creditLimitMinor = MoneyFormatter.parseMajorToMinor(creditLimitText, currencyCode),
        )
    }

    val dismissWithCleanup = {
        if (isCreatingNew) {
            CardArtStore.clearAllArt(context, artKey)
        }
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = dismissWithCleanup,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (editingAccount != null) "Edit Card & Account" else "Add Card or Account",
                    style = MaterialTheme.typography.headlineSmall,
                )
                IconButton(
                    onClick = dismissWithCleanup,
                    modifier = Modifier.pressBounce(),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            if (isCreatingNew) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Quick card & account setup",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickCardSetupTemplate.entries.forEach { preset ->
                            val isSelected = selectedType == preset.type &&
                                (!preset.type.supportsCardDetails || cardNetwork.equals(preset.network, ignoreCase = true))
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedType = preset.type
                                    cardNetwork = preset.network
                                    CardArtStore.setFinishId(context, artKey, preset.finish.id)
                                    lastFourError = null
                                    validThruError = null
                                    creditLimitError = null
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.CreditCard,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                    )
                                },
                                label = { Text(preset.label) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .pressBounce(pressScale = 0.94f)
                                    .testTag("card_setup_preset_${preset.id}"),
                            )
                        }
                    }
                }
            }

            // Live 3D Card Preview
            Interactive3DWalletCard(
                account = previewAccount,
                balanceMinor = previewAccount.openingBalanceMinor,
                hideBalances = false,
                artPrefs = artPrefs,
                enableDragTilt = true,
                secondaryHint = "Live preview • Tap flip",
                testTag = "account_form_live_card_preview",
            )

            // Physical Card OCR Scanner & Google Wallet Bridge
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_card_import_section"),
                shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Contactless,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Real physical card or Google Wallet",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    val clipboardManager = LocalClipboardManager.current
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = launchPhysicalCardScan,
                            enabled = !isScanningCard,
                            modifier = Modifier
                                .weight(1f)
                                .pressBounce(pressScale = 0.95f)
                                .testTag("scan_physical_card_button"),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.padding(3.dp))
                            Text(if (isScanningCard) "Opening..." else "Scan Card", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { GoogleWalletHelper.openGoogleWalletApp(context) },
                            modifier = Modifier
                                .weight(1f)
                                .pressBounce(pressScale = 0.95f)
                                .testTag("open_google_wallet_button"),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.padding(3.dp))
                            Text("Google Wallet", maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val clipText = clipboardManager.getText()?.text.orEmpty()
                            val parsed = GoogleWalletHelper.parseClipboardCardHint(clipText)
                            if (parsed != null) {
                                if (!selectedType.supportsCardDetails) {
                                    selectedType = AccountType.CREDIT_CARD
                                }
                                cardNetwork = parsed.network
                                lastFour = parsed.lastFour
                                lastFourError = null
                                if (parsed.validThru.isNotBlank()) {
                                    validThruText = parsed.validThru
                                    validThruError = null
                                    CardArtStore.setValidThru(context, artKey, parsed.validThru)
                                }
                                if (artPrefs.finishId == null && parsed.suggestedFinishId != null) {
                                    CardArtStore.setFinishId(context, artKey, parsed.suggestedFinishId)
                                }
                                if (nickname.isBlank()) {
                                    val prefix = institution.takeIf { it.isNotBlank() } ?: parsed.network
                                    nickname = "$prefix ••${parsed.lastFour}"
                                    nameError = null
                                }
                                isScanSuccess = true
                                cardScanStatusMessage = "Detected ${parsed.network} ••${parsed.lastFour} from clipboard (masked securely)."
                            } else {
                                isScanSuccess = false
                                cardScanStatusMessage = "Copy a masked card line (e.g. 'Visa ••4821 12/28') from your Wallet/bank app, then tap Paste."
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressBounce(pressScale = 0.96f)
                            .testTag("paste_wallet_card_button"),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.padding(4.dp))
                        Text("Paste Masked Card Hint from Clipboard")
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        popularWalletCardPresets.forEach { preset ->
                            val isSelected = institution.equals(preset.issuerName, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedType = if (preset.defaultCardType == "DEBIT_CARD") {
                                        AccountType.DEBIT_CARD
                                    } else {
                                        AccountType.CREDIT_CARD
                                    }
                                    institution = preset.issuerName
                                    cardNetwork = preset.network
                                    CardArtStore.setFinishId(context, artKey, preset.suggestedFinishId)
                                    if (nickname.isBlank()) {
                                        nickname = "${preset.issuerName} ${preset.network}"
                                        nameError = null
                                    }
                                },
                                label = { Text(preset.issuerName) },
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier.testTag("wallet_issuer_preset_${preset.id}"),
                            )
                        }
                    }
                    if (cardScanStatusMessage != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {}
                                .testTag("scan_card_status_banner"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (isScanSuccess) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (isScanSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = if (isScanSuccess) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = cardScanStatusMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isScanSuccess) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                    Text(
                        text = "Android blocks reading saved cards out of Google Wallet. Scan your card with Play Services (no camera permission) or pick an issuer & paste a masked hint — only network, last 4 digits & MM/YY are kept.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Zero-permission Photo Picker buttons for real Card Photo & Bank Logo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        cardPhotoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f).pressBounce(pressScale = 0.95f).testTag("pick_card_photo_button"),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.padding(3.dp))
                    Text(if (artPrefs.photoPath != null) "Change Photo" else "Card Photo")
                }
                OutlinedButton(
                    onClick = {
                        cardLogoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f).pressBounce(pressScale = 0.95f).testTag("pick_card_logo_button"),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.padding(3.dp))
                    Text(if (artPrefs.logoPath != null) "Change Logo" else "Bank Logo")
                }
            }

            if (artPrefs.photoPath != null || artPrefs.logoPath != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (artPrefs.photoPath != null) {
                        FilterChip(
                            selected = true,
                            onClick = { CardArtStore.clearCardPhoto(context, artKey) },
                            label = { Text("Remove Photo") },
                            shape = RoundedCornerShape(10.dp),
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            modifier = Modifier.pressBounce(pressScale = 0.94f),
                        )
                    }
                    if (artPrefs.logoPath != null) {
                        FilterChip(
                            selected = true,
                            onClick = { CardArtStore.clearCardLogo(context, artKey) },
                            label = { Text("Remove Logo") },
                            shape = RoundedCornerShape(10.dp),
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            modifier = Modifier.pressBounce(pressScale = 0.94f),
                        )
                    }
                }
            }

            // Card Material Finish Swatches
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Card material & color",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val isAuto = artPrefs.finishId == null
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .pressBounce(pressScale = 0.88f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(
                                width = if (isAuto) 2.5.dp else 1.dp,
                                color = if (isAuto) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { CardArtStore.setFinishId(context, artKey, null) }
                            .testTag("card_finish_auto"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Auto finish",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp),
                        )
                    }

                    CardFinishPreset.entries.forEach { preset ->
                        val selected = artPrefs.finishId == preset.id
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .pressBounce(pressScale = 0.88f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(preset.swatchColor)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable { CardArtStore.setFinishId(context, artKey, preset.id) }
                                .testTag("card_finish_${preset.id.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = preset.label,
                                    tint = if (preset.isLightSurface) Color.Black else Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "Manual record only. Never enter full card numbers, CVV codes, PINs, or banking passwords.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            OutlinedTextField(
                value = nickname,
                onValueChange = {
                    if (it.length <= 80) {
                        nickname = it
                        nameError = null
                    }
                },
                label = { Text("Card or account nickname *") },
                placeholder = { Text("e.g., Chase Sapphire, Everyday Debit") },
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(nameBringIntoView)
                    .testTag("account_name_input"),
                isError = nameError != null,
                supportingText = nameError?.let { err -> { Text(err) } },
                singleLine = true,
                shape = RoundedCornerShape(SpendlyTokens.InputRadius),
            )

            ExposedDropdownMenuBox(
                expanded = typeDropdownOpen,
                onExpandedChange = { typeDropdownOpen = !typeDropdownOpen },
            ) {
                OutlinedTextField(
                    value = selectedType.displayName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Account type") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeDropdownOpen) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("account_type_dropdown"),
                    shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                )
                ExposedDropdownMenu(
                    expanded = typeDropdownOpen,
                    onDismissRequest = { typeDropdownOpen = false },
                ) {
                    AccountType.entries.forEach { t ->
                        DropdownMenuItem(
                            text = { Text(t.displayName) },
                            onClick = {
                                selectedType = t
                                typeDropdownOpen = false
                            },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = institution,
                onValueChange = { if (it.length <= 80) institution = it },
                label = { Text("Bank or card issuer (optional)") },
                placeholder = { Text("e.g., Chase, Citi, Monzo, Wise, Amex") },
                modifier = Modifier.fillMaxWidth().testTag("account_institution_input"),
                singleLine = true,
                shape = RoundedCornerShape(SpendlyTokens.InputRadius),
            )

            if (selectedType.supportsCardDetails) {
                val networkChipColors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                val networkChipBorder = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = false,
                    borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                    selectedBorderColor = MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("Visa", "Mastercard", "Amex", "Discover", "RuPay", "UnionPay", "Bank").forEach { net ->
                        FilterChip(
                            selected = cardNetwork.equals(net, ignoreCase = true),
                            onClick = { cardNetwork = net },
                            label = { Text(net) },
                            shape = RoundedCornerShape(10.dp),
                            colors = networkChipColors,
                            border = networkChipBorder,
                            modifier = Modifier
                                .pressBounce(pressScale = 0.94f)
                                .testTag("card_network_chip_${net.lowercase()}"),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = lastFour,
                        onValueChange = { input ->
                            if (input.length <= 4 && input.all { it.isDigit() }) {
                                lastFour = input
                                lastFourError = null
                            }
                        },
                        label = { Text("Last 4 digits") },
                        placeholder = { Text("4821") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("account_last_four_input"),
                        isError = lastFourError != null,
                        supportingText = lastFourError?.let { err -> { Text(err) } },
                        singleLine = true,
                        shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                    )
                    OutlinedTextField(
                        value = validThruText,
                        onValueChange = { raw ->
                            val formatted = formatValidThruInput(raw, validThruText)
                            validThruText = formatted
                            validThruError = null
                            CardArtStore.setValidThru(context, artKey, formatted)
                        },
                        label = { Text("Valid thru") },
                        placeholder = { Text("MM/YY") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("account_valid_thru_input"),
                        isError = validThruError != null,
                        supportingText = validThruError?.let { err -> { Text(err) } },
                        singleLine = true,
                        shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                    )
                }

                OutlinedTextField(
                    value = cardNetwork,
                    onValueChange = { cardNetwork = it },
                    label = { Text("Card network") },
                    placeholder = { Text("Visa / Mastercard / Amex") },
                    modifier = Modifier.fillMaxWidth().testTag("account_network_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                OutlinedButton(
                    onClick = { showCurrencyPicker = true },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(0.42f)
                        .height(56.dp)
                        .padding(top = 6.dp)
                        .pressBounce(pressScale = 0.95f)
                        .testTag("account_currency_button"),
                    shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                ) {
                    Text(currencyCode)
                }
                OutlinedTextField(
                    value = openingBalanceText,
                    onValueChange = {
                        openingBalanceText = it
                        balanceError = null
                    },
                    label = { Text(if (selectedType.isLiability) "Opening due" else "Opening balance") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.58f).testTag("account_opening_balance_input"),
                    isError = balanceError != null,
                    supportingText = balanceError?.let { err -> { Text(err) } },
                    singleLine = true,
                    shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                )
            }

            if (selectedType == AccountType.CREDIT_CARD) {
                OutlinedTextField(
                    value = creditLimitText,
                    onValueChange = {
                        creditLimitText = it
                        creditLimitError = null
                    },
                    label = { Text("Credit limit (optional)") },
                    placeholder = { Text("e.g., 5000.00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("account_limit_input"),
                    isError = creditLimitError != null,
                    supportingText = creditLimitError?.let { err -> { Text(err) } },
                    singleLine = true,
                    shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 240) description = it },
                label = { Text("Description (optional)") },
                modifier = Modifier.fillMaxWidth().testTag("account_description_input"),
                singleLine = true,
                shape = RoundedCornerShape(SpendlyTokens.InputRadius),
            )

            Button(
                onClick = {
                    val trimmedName = nickname.trim()
                    nameError = when {
                        trimmedName.isBlank() -> "Enter an account name"
                        trimmedName.length > 80 -> "Nickname must be 80 characters or fewer"
                        else -> null
                    }
                    lastFourError = if (selectedType.supportsCardDetails && lastFour.isNotEmpty() && lastFour.length != 4) {
                        "Enter exactly 4 digits or leave blank"
                    } else null
                    validThruError = if (
                        selectedType.supportsCardDetails &&
                        validThruText.isNotBlank() &&
                        !isValidExpiryFormat(validThruText)
                    ) {
                        "Use MM/YY format"
                    } else null
                    val openingMinor = if (openingBalanceText.isBlank()) 0L
                    else MoneyFormatter.parseMajorToMinor(openingBalanceText, currencyCode)
                    balanceError = if (openingMinor == null) "Invalid opening amount" else null

                    val limitMinor = if (selectedType == AccountType.CREDIT_CARD && creditLimitText.isNotBlank()) {
                        MoneyFormatter.parseMajorToMinor(creditLimitText, currencyCode)
                    } else null
                    creditLimitError = if (selectedType == AccountType.CREDIT_CARD && creditLimitText.isNotBlank() && (limitMinor == null || limitMinor <= 0L)) {
                        "Enter a valid credit limit greater than zero"
                    } else null

                    if (nameError != null) {
                        scope.launch { nameBringIntoView.bringIntoView() }
                    }

                    if (nameError == null &&
                        lastFourError == null &&
                        validThruError == null &&
                        balanceError == null &&
                        creditLimitError == null &&
                        openingMinor != null
                    ) {
                        CardArtStore.setValidThru(
                            context = context,
                            key = artKey,
                            validThru = if (selectedType.supportsCardDetails) validThruText else null,
                        )
                        val savedId = onSave(
                            trimmedName,
                            selectedType,
                            institution.trim().take(80),
                            cardNetwork.trim().take(40),
                            lastFour,
                            currencyCode,
                            openingMinor,
                            limitMinor,
                            description.trim().take(240),
                        )
                        if (isCreatingNew) {
                            CardArtStore.copyDraftArtToAccount(context, artKey, savedId)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .pressBounce(pressScale = 0.96f)
                    .testTag("save_account_button"),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(if (editingAccount != null) "Save Card Changes" else "Save Card & Account")
            }
        }
    }

    if (showCurrencyPicker) {
        SearchableCurrencySheet(
            currentCurrencyCode = currencyCode,
            onDismiss = { showCurrencyPicker = false },
            onConfirmCurrency = { spec ->
                currencyCode = spec.code
                if (spec.minorDecimals == 0 && openingBalanceText == "0.00") {
                    openingBalanceText = "0"
                } else if (spec.minorDecimals == 2 && openingBalanceText == "0") {
                    openingBalanceText = "0.00"
                }
                balanceError = null
                creditLimitError = null
                showCurrencyPicker = false
            },
        )
    }
}

private enum class QuickCardSetupTemplate(
    val id: String,
    val label: String,
    val type: AccountType,
    val network: String,
    val finish: CardFinishPreset,
) {
    VISA_DEBIT("visa_debit", "Visa Debit", AccountType.DEBIT_CARD, "Visa", CardFinishPreset.SAPPHIRE),
    MASTERCARD_CREDIT("mc_credit", "Mastercard Credit", AccountType.CREDIT_CARD, "Mastercard", CardFinishPreset.OBSIDIAN),
    AMEX_CREDIT("amex_credit", "Amex Card", AccountType.CREDIT_CARD, "Amex", CardFinishPreset.CHAMPAGNE),
    PREPAID("prepaid", "Prepaid Card", AccountType.PREPAID_CARD, "Visa", CardFinishPreset.PLUM),
    BANK_ACCOUNT("bank", "Bank Account", AccountType.BANK_ACCOUNT, "Bank", CardFinishPreset.SAPPHIRE),
    CASH_WALLET("cash", "Cash Wallet", AccountType.CASH_WALLET, "", CardFinishPreset.EMERALD),
}

private fun formatValidThruInput(raw: String, previous: String): String {
    val digits = raw.filter { it.isDigit() }.take(4)
    if (digits.isEmpty()) return ""
    if (digits.length <= 2) {
        return if (raw.endsWith("/") && previous.length < raw.length && digits.length == 2) {
            "$digits/"
        } else {
            digits
        }
    }
    return "${digits.substring(0, 2)}/${digits.substring(2)}"
}

private fun isValidExpiryFormat(value: String): Boolean {
    val match = Regex("^(\\d{2})/(\\d{2})$").matchEntire(value.trim()) ?: return false
    val month = match.groupValues[1].toIntOrNull() ?: return false
    return month in 1..12
}
