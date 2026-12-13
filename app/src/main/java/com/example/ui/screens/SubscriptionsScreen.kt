package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BillingCycle
import com.example.model.SubscriptionRecord
import com.example.model.SubscriptionStatus
import com.example.model.TransactionType
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.SearchableCurrencySheet
import com.example.ui.components.pressBounce
import com.example.billing.ProEntitlementUiState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.theme.MoneyRowStyle
import com.example.ui.theme.SpendlyTheme
import com.example.ui.theme.SpendlyTokens
import com.example.util.ConversionResult
import com.example.util.DateFormatters
import com.example.util.MoneyFormatter
import com.example.viewmodel.SpendlyUiState
import java.util.Calendar
import java.util.concurrent.TimeUnit

private enum class SubscriptionFilterTab(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    DUE_SOON("Due Soon"),
    PAUSED("Paused"),
}

data class SubscriptionPreset(
    val id: String,
    val name: String,
    val merchant: String,
    val monogram: String,
    val suggestedUsdMinor: Long,
    val billingCycle: BillingCycle,
    val categoryId: String,
    val brandColorHex: String,
)

val popularSubscriptionPresets: List<SubscriptionPreset> = listOf(
    SubscriptionPreset("spotify", "Spotify", "Spotify AB", "SP", 1199L, BillingCycle.MONTHLY, "cat_shopping", "#0B7A5C"),
    SubscriptionPreset("netflix", "Netflix", "Netflix", "NF", 1549L, BillingCycle.MONTHLY, "cat_shopping", "#DC2626"),
    SubscriptionPreset("youtube", "YouTube Premium", "Google", "YT", 1399L, BillingCycle.MONTHLY, "cat_shopping", "#EA580C"),
    SubscriptionPreset("chatgpt", "ChatGPT Plus", "OpenAI", "AI", 2000L, BillingCycle.MONTHLY, "cat_utilities", "#0B4F8A"),
    SubscriptionPreset("icloud", "iCloud+", "Apple", "iC", 299L, BillingCycle.MONTHLY, "cat_utilities", "#0D7C9E"),
    SubscriptionPreset("google_one", "Google One", "Google", "G1", 999L, BillingCycle.MONTHLY, "cat_utilities", "#0B4F8A"),
    SubscriptionPreset("amazon_prime", "Amazon Prime", "Amazon", "AP", 1499L, BillingCycle.MONTHLY, "cat_shopping", "#D97706"),
    SubscriptionPreset("gym", "Gym & Fitness", "Fitness Club", "GY", 3500L, BillingCycle.MONTHLY, "cat_health", "#0B7A5C"),
    SubscriptionPreset("fiber", "Fiber Internet", "Broadband ISP", "WI", 4500L, BillingCycle.MONTHLY, "cat_utilities", "#0D7C9E"),
    SubscriptionPreset("mobile", "Mobile Plan", "Carrier", "5G", 2500L, BillingCycle.MONTHLY, "cat_utilities", "#7C3AED"),
)

private val subscriptionBrandSwatches = listOf(
    "#0B4F8A",
    "#0B7A5C",
    "#7C3AED",
    "#EA580C",
    "#DC2626",
    "#0D7C9E",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsScreen(
    uiState: SpendlyUiState,
    onNavigateBack: () -> Unit,
    onSaveSubscription: (
        existingId: String?,
        name: String,
        merchant: String,
        amountMinor: Long,
        currencyCode: String,
        billingCycle: BillingCycle,
        nextBillingDateMillis: Long,
        accountId: String,
        categoryId: String?,
        status: SubscriptionStatus,
        remindDaysBefore: Int,
        notes: String,
        brandColorHex: String,
    ) -> Unit,
    onToggleStatus: (String) -> Unit,
    onRecordPayment: (String) -> Unit,
    onDeleteSubscription: (String) -> Unit,
    initialPresetId: String? = null,
    proState: ProEntitlementUiState = ProEntitlementUiState(),
    onOpenProMembership: () -> Unit = {},
) {
    val semantic = SpendlyTheme.semantic
    val baseCode = uiState.defaultCurrencyCode
    val hide = uiState.privacyHideBalances

    val resolvedInitialPreset = remember(initialPresetId) {
        initialPresetId?.takeIf { it.isNotBlank() }?.let { id ->
            popularSubscriptionPresets.firstOrNull { it.id == id }
        }
    }

    var selectedTab by remember { mutableStateOf(SubscriptionFilterTab.ALL) }
    var showFormSheet by remember(resolvedInitialPreset) { mutableStateOf(resolvedInitialPreset != null) }
    var editingSub by remember { mutableStateOf<SubscriptionRecord?>(null) }
    var activePreset by remember(resolvedInitialPreset) { mutableStateOf(resolvedInitialPreset) }
    var pendingDeleteSub by remember { mutableStateOf<SubscriptionRecord?>(null) }

    val nowMillis = remember(uiState.subscriptions) { System.currentTimeMillis() }
    val sevenDaysAhead = nowMillis + 7L * 86_400_000L

    val activeCount = remember(uiState.subscriptions) {
        uiState.subscriptions.count { it.status == SubscriptionStatus.ACTIVE }
    }
    val dueSoonCount = remember(uiState.subscriptions, sevenDaysAhead) {
        uiState.subscriptions.count {
            it.status == SubscriptionStatus.ACTIVE && it.nextBillingDateMillis <= sevenDaysAhead
        }
    }

    val filteredSubscriptions = remember(uiState.subscriptions, selectedTab, sevenDaysAhead) {
        when (selectedTab) {
            SubscriptionFilterTab.ALL -> uiState.subscriptions
            SubscriptionFilterTab.ACTIVE -> uiState.subscriptions.filter { it.status == SubscriptionStatus.ACTIVE }
            SubscriptionFilterTab.DUE_SOON -> uiState.subscriptions.filter {
                it.status == SubscriptionStatus.ACTIVE && it.nextBillingDateMillis <= sevenDaysAhead
            }
            SubscriptionFilterTab.PAUSED -> uiState.subscriptions.filter { it.status == SubscriptionStatus.PAUSED }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    Column {
                        Text(
                            text = "Subscriptions",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Recurring bills & renewals",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .pressBounce()
                            .testTag("subscriptions_back"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            editingSub = null
                            activePreset = null
                            showFormSheet = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .pressBounce(pressScale = 0.94f)
                            .testTag("subscriptions_add_button"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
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
            val maxContentWidth = if (maxWidth >= 720.dp) 940.dp else 860.dp

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = maxContentWidth)
                    .fillMaxSize()
                    .testTag("subscriptions_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    // Spendly Pro Automatic App Subscription Card
                    Surface(
                        shape = RoundedCornerShape(SpendlyTokens.CardRadius),
                        color = if (proState.isProActive) {
                            semantic.incomeContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        border = BorderStroke(
                            1.dp,
                            if (proState.isProActive) {
                                semantic.income.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sub_pro_membership_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, semantic.surfaceBorder),
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.WorkspacePremium,
                                            contentDescription = null,
                                            tint = if (proState.isProActive) semantic.income else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = if (proState.isProActive) "Spendly Pro Active" else "Spendly Pro Plan",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (proState.isProActive) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (proState.isProActive) {
                                            "Unlimited Spendly AI Partners & Audits unlocked"
                                        } else {
                                            "Free core tools + Pro Unlimited AI & Luxury cards"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (proState.isProActive) {
                                            MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = onOpenProMembership,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(38.dp)
                                    .pressBounce(pressScale = 0.94f)
                                    .testTag("sub_open_pro_button"),
                            ) {
                                Text(
                                    text = if (proState.isProActive) "Manage Pro" else "View Plans",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }
                    }
                }

                item {
                    // Burn Rate Summary Hero
                    Surface(
                        shape = RoundedCornerShape(SpendlyTokens.HeroRadius),
                        color = semantic.heroSurface,
                        border = BorderStroke(1.dp, semantic.heroBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subscriptions_burn_hero"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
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
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Autorenew,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Monthly recurring burn",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = semantic.onHeroSurfaceMuted,
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = semantic.onHeroWell,
                                ) {
                                    Text(
                                        text = baseCode,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Text(
                                text = if (hide) "••••••"
                                else MoneyFormatter.formatMinor(uiState.monthlySubscriptionBurnBaseMinor, baseCode),
                                style = MoneyHeroStyle.copy(fontSize = 26.sp, lineHeight = 32.sp),
                                color = semantic.onHeroSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SubscriptionHeroStat(
                                    label = "Active",
                                    value = "$activeCount",
                                    modifier = Modifier.weight(0.8f),
                                )
                                SubscriptionHeroStat(
                                    label = "Due 7d",
                                    value = "$dueSoonCount",
                                    modifier = Modifier.weight(0.8f),
                                )
                                SubscriptionHeroStat(
                                    label = "Yearly run-rate",
                                    value = if (hide) "••••"
                                    else MoneyFormatter.formatMinor(uiState.yearlySubscriptionBurnBaseMinor, baseCode),
                                    modifier = Modifier.weight(1.4f),
                                )
                            }
                        }
                    }
                }

                item {
                    // Filter Strip
                    Surface(
                        shape = RoundedCornerShape(12.dp),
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
                            SubscriptionFilterTab.entries.forEach { tab ->
                                val active = selectedTab == tab
                                val bgColor by animateColorAsState(
                                    targetValue = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                                    label = "subFilterBg",
                                )
                                val textColor by animateColorAsState(
                                    targetValue = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    label = "subFilterTxt",
                                )
                                Surface(
                                    onClick = { selectedTab = tab },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .pressBounce(pressScale = 0.96f)
                                        .testTag("sub_filter_${tab.name.lowercase()}"),
                                    shape = RoundedCornerShape(9.dp),
                                    color = bgColor,
                                    border = if (active) BorderStroke(1.dp, semantic.surfaceBorder) else null,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            ),
                                            color = textColor,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (filteredSubscriptions.isEmpty()) {
                    item {
                        QuickAddSubscriptionCatalogSection(
                            existingNames = uiState.subscriptions.map { it.name.trim().lowercase() }.toSet(),
                            baseCurrencyCode = baseCode,
                            onSelectPreset = { preset ->
                                editingSub = null
                                activePreset = preset
                                showFormSheet = true
                            },
                        )
                    }
                    item {
                        EmptyLedgerState(
                            title = if (uiState.subscriptions.isEmpty()) {
                                "No recurring bills tracked"
                            } else {
                                "No ${selectedTab.label.lowercase()} subscriptions"
                            },
                            subtitle = if (uiState.subscriptions.isEmpty()) {
                                "Tap any popular plan above or create a custom recurring bill to track monthly renewals."
                            } else {
                                "Switch filters above or add a new recurring subscription."
                            },
                            actionLabel = "Add Custom Plan",
                            onActionClick = {
                                editingSub = null
                                activePreset = null
                                showFormSheet = true
                            },
                            actionTestTag = "subscriptions_empty_add",
                        )
                    }
                } else {
                    items(filteredSubscriptions, key = { it.id }) { sub ->
                        val brandColor = remember(sub.brandColorHex) {
                            parseSafeHexColor(sub.brandColorHex, Color(0xFF0B4F8A))
                        }
                        val linkedAccountName = uiState.accountById(sub.accountId)?.name
                        val daysUntil = daysUntilDue(sub.nextBillingDateMillis, nowMillis)
                        val isPaused = sub.status == SubscriptionStatus.PAUSED
                        val dueLabel = when {
                            isPaused -> "Paused"
                            daysUntil < 0 -> "Overdue ${-daysUntil}d"
                            daysUntil == 0L -> "Due today"
                            daysUntil == 1L -> "Tomorrow"
                            else -> "In ${daysUntil}d · ${DateFormatters.formatShortDate(sub.nextBillingDateMillis)}"
                        }
                        val dueTint = when {
                            isPaused -> MaterialTheme.colorScheme.onSurfaceVariant
                            daysUntil <= 0L -> semantic.expense
                            daysUntil <= 3L -> semantic.warning
                            else -> semantic.income
                        }
                        val dueBg = when {
                            isPaused -> MaterialTheme.colorScheme.surfaceContainerLow
                            daysUntil <= 0L -> semantic.expenseContainer
                            daysUntil <= 3L -> semantic.warningContainer
                            else -> semantic.incomeContainer
                        }

                        Surface(
                            shape = RoundedCornerShape(SpendlyTokens.CardRadius),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, semantic.surfaceBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sub_card_${sub.id}"),
                        ) {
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
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(44.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            color = brandColor.copy(alpha = if (isPaused) 0.08f else 0.14f),
                                            border = BorderStroke(1.dp, brandColor.copy(alpha = 0.25f)),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = sub.name.trim().take(2).uppercase().ifBlank { "SB" },
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = JetBrainsMonoFamily,
                                                    ),
                                                    color = if (isPaused) MaterialTheme.colorScheme.onSurfaceVariant else brandColor,
                                                )
                                            }
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = sub.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isPaused) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = buildString {
                                                    append(sub.merchant.ifBlank { sub.billingCycle.label })
                                                    if (!linkedAccountName.isNullOrBlank()) {
                                                        append(" · ")
                                                        append(linkedAccountName)
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = if (hide) "••••" else MoneyFormatter.formatMinor(sub.amountMinor, sub.currencyCode),
                                            style = MoneyRowStyle.copy(fontSize = 15.5.sp, fontWeight = FontWeight.Bold),
                                            color = if (isPaused) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = sub.billingCycle.shortLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = dueBg,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (isPaused) Icons.Rounded.PauseCircleOutline else Icons.Rounded.Schedule,
                                                contentDescription = null,
                                                tint = dueTint,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = dueLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = dueTint,
                                            )
                                        }
                                    }

                                    if (!hide && sub.currencyCode != baseCode) {
                                        val converted = uiState.convertToBase(sub.amountMinor, sub.currencyCode)
                                        Text(
                                            text = converted?.let { "≈ ${MoneyFormatter.formatMinor(it, baseCode)}" } ?: "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                HorizontalDivider(thickness = 0.6.dp, color = semantic.surfaceBorder)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Button(
                                            onClick = { onRecordPayment(sub.id) },
                                            enabled = !isPaused,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .height(40.dp)
                                                .pressBounce(enabled = !isPaused, pressScale = 0.95f)
                                                .testTag("sub_pay_${sub.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircleOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = "Pay & Log",
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { onToggleStatus(sub.id) },
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .height(40.dp)
                                                .pressBounce(pressScale = 0.95f)
                                                .testTag("sub_toggle_${sub.id}"),
                                        ) {
                                            Icon(
                                                imageVector = if (isPaused) Icons.Rounded.PlayCircleOutline else Icons.Rounded.PauseCircleOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (isPaused) "Resume" else "Pause",
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                editingSub = sub
                                                activePreset = null
                                                showFormSheet = true
                                            },
                                            modifier = Modifier
                                                .pressBounce()
                                                .testTag("sub_edit_${sub.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Edit ${sub.name}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { pendingDeleteSub = sub },
                                            modifier = Modifier
                                                .pressBounce()
                                                .testTag("sub_delete_${sub.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete ${sub.name}",
                                                tint = semantic.expense,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        QuickAddSubscriptionCatalogSection(
                            existingNames = uiState.subscriptions.map { it.name.trim().lowercase() }.toSet(),
                            baseCurrencyCode = baseCode,
                            onSelectPreset = { preset ->
                                editingSub = null
                                activePreset = preset
                                showFormSheet = true
                            },
                        )
                    }
                }
            }
        }
    }

    if (showFormSheet) {
        SubscriptionFormSheet(
            uiState = uiState,
            editingSub = editingSub,
            initialPreset = activePreset,
            onDismiss = {
                showFormSheet = false
                activePreset = null
            },
            onSave = { name, merchant, amountMinor, curr, cycle, nextMillis, accId, catId, status, remind, notes, hex ->
                onSaveSubscription(
                    editingSub?.id,
                    name,
                    merchant,
                    amountMinor,
                    curr,
                    cycle,
                    nextMillis,
                    accId,
                    catId,
                    status,
                    remind,
                    notes,
                    hex,
                )
                showFormSheet = false
                activePreset = null
            },
        )
    }

    pendingDeleteSub?.let { sub ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSub = null },
            title = { Text("Remove Subscription?") },
            text = { Text("Stop tracking \"${sub.name}\"? Past logged transactions remain in Activity.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSubscription(sub.id)
                        pendingDeleteSub = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("sub_delete_confirm"),
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { pendingDeleteSub = null },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun SubscriptionHeroStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = semantic.onHeroWell,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = semantic.onHeroSurfaceMuted,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MoneyRowStyle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                color = semantic.onHeroSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickAddSubscriptionCatalogSection(
    existingNames: Set<String>,
    baseCurrencyCode: String,
    onSelectPreset: (SubscriptionPreset) -> Unit,
) {
    val semantic = SpendlyTheme.semantic
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sub_templates_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Quick-add popular plans",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Tap to customize",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("sub_templates_row"),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            popularSubscriptionPresets.forEach { preset ->
                val accent = remember(preset.brandColorHex) {
                    parseSafeHexColor(preset.brandColorHex, Color(0xFF0B4F8A))
                }
                val alreadyTracked = preset.name.lowercase() in existingNames
                val suggestedPrice = remember(preset.suggestedUsdMinor, baseCurrencyCode) {
                    when (val conv = MoneyFormatter.convertMinor(preset.suggestedUsdMinor, "USD", baseCurrencyCode)) {
                        is ConversionResult.Available -> MoneyFormatter.formatMinor(conv.convertedMinor, baseCurrencyCode)
                        is ConversionResult.Unavailable -> MoneyFormatter.formatMinor(preset.suggestedUsdMinor, "USD")
                    }
                }
                Surface(
                    onClick = { onSelectPreset(preset) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (alreadyTracked) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        else semantic.surfaceBorder,
                    ),
                    modifier = Modifier
                        .width(136.dp)
                        .pressBounce(pressScale = 0.96f)
                        .testTag("sub_template_${preset.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = accent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                                modifier = Modifier.size(32.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = preset.monogram,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = accent,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (alreadyTracked) semantic.incomeContainer else MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = if (alreadyTracked) "Added" else "+ Add",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (alreadyTracked) semantic.income else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "~$suggestedPrice/mo",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionFormSheet(
    uiState: SpendlyUiState,
    editingSub: SubscriptionRecord?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        merchant: String,
        amountMinor: Long,
        currencyCode: String,
        billingCycle: BillingCycle,
        nextBillingDateMillis: Long,
        accountId: String,
        categoryId: String?,
        status: SubscriptionStatus,
        remindDaysBefore: Int,
        notes: String,
        brandColorHex: String,
    ) -> Unit,
    initialPreset: SubscriptionPreset? = null,
) {
    val semantic = SpendlyTheme.semantic
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun presetAmountText(preset: SubscriptionPreset, targetCurrency: String): String {
        return when (val conv = MoneyFormatter.convertMinor(preset.suggestedUsdMinor, "USD", targetCurrency)) {
            is ConversionResult.Available -> MoneyFormatter.minorToEditableString(conv.convertedMinor, targetCurrency)
            is ConversionResult.Unavailable -> MoneyFormatter.minorToEditableString(preset.suggestedUsdMinor, "USD")
        }
    }

    var name by remember(editingSub, initialPreset) {
        mutableStateOf(editingSub?.name ?: initialPreset?.name ?: "")
    }
    var merchant by remember(editingSub, initialPreset) {
        mutableStateOf(editingSub?.merchant ?: initialPreset?.merchant ?: "")
    }
    var currencyCode by remember(editingSub, initialPreset) {
        mutableStateOf(editingSub?.currencyCode ?: uiState.defaultCurrencyCode)
    }
    var amountText by remember(editingSub, initialPreset) {
        mutableStateOf(
            editingSub?.let { MoneyFormatter.minorToEditableString(it.amountMinor, it.currencyCode) }
                ?: initialPreset?.let { presetAmountText(it, uiState.defaultCurrencyCode) }
                ?: ""
        )
    }
    var billingCycle by remember(editingSub, initialPreset) {
        mutableStateOf(editingSub?.billingCycle ?: initialPreset?.billingCycle ?: BillingCycle.MONTHLY)
    }
    var nextBillingMillis by remember(editingSub) {
        mutableLongStateOf(
            editingSub?.nextBillingDateMillis ?: (System.currentTimeMillis() + 7L * 86_400_000L)
        )
    }
    var accountId by remember(editingSub, uiState.activeAccounts) {
        mutableStateOf(editingSub?.accountId?.takeIf { it.isNotBlank() } ?: uiState.activeAccounts.firstOrNull()?.id ?: "")
    }
    var categoryId by remember(editingSub, initialPreset) {
        mutableStateOf(editingSub?.categoryId ?: initialPreset?.categoryId ?: "cat_utilities")
    }
    var remindDays by remember(editingSub) { mutableIntStateOf(editingSub?.remindDaysBefore ?: 2) }
    var notes by remember(editingSub) { mutableStateOf(editingSub?.notes ?: "") }
    var brandColorHex by remember(editingSub, initialPreset) {
        mutableStateOf(editingSub?.brandColorHex ?: initialPreset?.brandColorHex ?: subscriptionBrandSwatches.first())
    }

    var nameError by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var showCurrencyPicker by remember { mutableStateOf(false) }

    val expenseCategories = remember(uiState.categories) {
        uiState.categories.filter { it.type == TransactionType.EXPENSE }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (editingSub == null) "New Subscription" else "Edit Subscription",
                    style = MaterialTheme.typography.headlineSmall,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            if (editingSub == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    popularSubscriptionPresets.forEach { preset ->
                        val active = name.equals(preset.name, ignoreCase = true)
                        Surface(
                            onClick = {
                                name = preset.name
                                merchant = preset.merchant
                                billingCycle = preset.billingCycle
                                categoryId = preset.categoryId
                                brandColorHex = preset.brandColorHex
                                amountText = presetAmountText(preset, currencyCode)
                                nameError = null
                                amountError = null
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else semantic.surfaceBorder,
                            ),
                            modifier = Modifier.testTag("sub_sheet_preset_${preset.id}"),
                        ) {
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it.take(80)
                    nameError = null
                },
                label = { Text("Service Name (e.g. Cloud Storage, Gym)") },
                isError = nameError != null,
                supportingText = nameError?.let { err -> { Text(err) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sub_name_input"),
                shape = RoundedCornerShape(SpendlyTokens.InputRadius),
            )

            OutlinedTextField(
                value = merchant,
                onValueChange = { merchant = it.take(80) },
                label = { Text("Provider / Merchant (Optional)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sub_merchant_input"),
                shape = RoundedCornerShape(SpendlyTokens.InputRadius),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        amountError = null
                    },
                    label = { Text("Amount ($currencyCode)") },
                    isError = amountError != null,
                    supportingText = amountError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sub_amount_input"),
                    shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                )

                OutlinedButton(
                    onClick = { showCurrencyPicker = true },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .height(56.dp)
                        .padding(top = 4.dp)
                        .testTag("sub_currency_button"),
                    shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = currencyCode,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Billing Cycle", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BillingCycle.entries.forEach { cycle ->
                        val active = billingCycle == cycle
                        Surface(
                            onClick = { billingCycle = cycle },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .pressBounce(pressScale = 0.96f)
                                .testTag("sub_cycle_${cycle.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = if (active) null else BorderStroke(1.dp, semantic.surfaceBorder),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = cycle.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Next Renewal: ${DateFormatters.formatDateGroupHeader(nextBillingMillis)}",
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "Today" to 0,
                        "+7d" to 7,
                        "+14d" to 14,
                        "+30d" to 30,
                        "+1yr" to 365,
                    ).forEach { (label, days) ->
                        Surface(
                            onClick = {
                                val cal = Calendar.getInstance().apply {
                                    add(Calendar.DAY_OF_YEAR, days)
                                }
                                nextBillingMillis = cal.timeInMillis
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, semantic.surfaceBorder),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            if (uiState.activeAccounts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Payment Account", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        uiState.activeAccounts.forEach { acc ->
                            val selected = acc.id == accountId
                            Surface(
                                onClick = { accountId = acc.id },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else semantic.surfaceBorder),
                            ) {
                                Text(
                                    text = "${acc.name} (${acc.currencyCode})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    expenseCategories.forEach { cat ->
                        val selected = cat.id == categoryId
                        Surface(
                            onClick = { categoryId = cat.id },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else semantic.surfaceBorder),
                        ) {
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Accent Color & Reminder", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        subscriptionBrandSwatches.forEach { hex ->
                            val swatch = parseSafeHexColor(hex, MaterialTheme.colorScheme.primary)
                            val selected = brandColorHex.equals(hex, ignoreCase = true)
                            Surface(
                                onClick = { brandColorHex = hex },
                                shape = CircleShape,
                                color = swatch,
                                border = if (selected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface) else null,
                                modifier = Modifier.size(28.dp),
                            ) {}
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 2, 5).forEach { d ->
                            val selected = remindDays == d
                            Surface(
                                onClick = { remindDays = d },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else semantic.surfaceBorder),
                            ) {
                                Text(
                                    text = "${d}d alert",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Notes (Optional)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sub_notes_input"),
                shape = RoundedCornerShape(SpendlyTokens.InputRadius),
            )

            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val parsedMinor = MoneyFormatter.parseMajorToMinor(amountText, currencyCode)
                    var valid = true
                    if (trimmedName.isEmpty()) {
                        nameError = "Enter a subscription name"
                        valid = false
                    }
                    if (parsedMinor == null || parsedMinor <= 0L) {
                        amountError = "Enter an amount greater than zero"
                        valid = false
                    }
                    if (valid && parsedMinor != null) {
                        onSave(
                            trimmedName,
                            merchant.trim(),
                            parsedMinor,
                            currencyCode,
                            billingCycle,
                            nextBillingMillis,
                            accountId,
                            categoryId,
                            editingSub?.status ?: SubscriptionStatus.ACTIVE,
                            remindDays,
                            notes.trim(),
                            brandColorHex,
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .pressBounce(pressScale = 0.97f)
                    .testTag("sub_save_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(if (editingSub == null) "Save Subscription" else "Update Subscription")
            }
        }
    }

    if (showCurrencyPicker) {
        SearchableCurrencySheet(
            currentCurrencyCode = currencyCode,
            onDismiss = { showCurrencyPicker = false },
            onConfirmCurrency = { spec ->
                currencyCode = spec.code
                showCurrencyPicker = false
            },
        )
    }
}

private fun parseSafeHexColor(hex: String, fallback: Color): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}

private fun daysUntilDue(dueMillis: Long, nowMillis: Long): Long {
    val diff = dueMillis - nowMillis
    return TimeUnit.MILLISECONDS.toDays(diff)
}
