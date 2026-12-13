package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.billing.ProEntitlementUiState
import com.example.billing.ProNudgeStore
import com.example.billing.SpendlyBillingProducts
import com.example.model.AdminConfigRecord
import com.example.model.AdminPolicy
import com.example.model.PublicAppConfig
import com.example.ui.components.LedgerGroupCard
import com.example.ui.components.pressBounce
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpendlyTheme
import com.example.ui.theme.SpendlyTokens
import com.example.util.CurrencyCatalog
import com.example.viewmodel.SpendlyUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminConsoleScreen(
    uiState: SpendlyUiState,
    onNavigateBack: () -> Unit,
    onSavePublicAppConfig: (PublicAppConfig) -> Unit,
    onSaveAdminConfig: (AdminConfigRecord) -> Unit,
    onClearPersonalLedger: () -> Unit,
    proState: ProEntitlementUiState = ProEntitlementUiState(),
    onRefreshPlayBilling: () -> Unit = {},
) {
    val semantic = SpendlyTheme.semantic
    val context = LocalContext.current

    var announcementEnabled by remember(uiState.publicAppConfig) {
        mutableStateOf(uiState.publicAppConfig.announcementEnabled)
    }
    var announcementTitle by remember(uiState.publicAppConfig) {
        mutableStateOf(uiState.publicAppConfig.announcementTitle)
    }
    var announcementBody by remember(uiState.publicAppConfig) {
        mutableStateOf(uiState.publicAppConfig.announcementBody)
    }
    var guestModeEnabled by remember(uiState.publicAppConfig) {
        mutableStateOf(uiState.publicAppConfig.guestModeEnabled)
    }
    var freeDailyAiLimit by remember(uiState.publicAppConfig) {
        mutableStateOf(uiState.publicAppConfig.freeDailyAiLimit.coerceIn(3, 30))
    }
    var proReminderMaxCount by remember(uiState.publicAppConfig) {
        mutableStateOf(uiState.publicAppConfig.proReminderMaxCount.coerceIn(3, 4))
    }
    var walletBridgeEnabled by remember(uiState.publicAppConfig) {
        mutableStateOf(uiState.publicAppConfig.walletBridgeEnabled)
    }
    var subscriptionsFeatureEnabled by remember(uiState.publicAppConfig) {
        mutableStateOf(uiState.publicAppConfig.subscriptionsFeatureEnabled)
    }
    val nudgeVersion by ProNudgeStore.version.collectAsStateWithLifecycle()

    var adminEmails by remember(uiState.adminConfig) {
        mutableStateOf(
            ((uiState.adminConfig?.adminEmails ?: emptyList()) + AdminPolicy.PRIMARY_ADMIN_EMAIL)
                .map { AdminPolicy.normalizeEmail(it) }
                .filter { it.isNotBlank() }
                .distinct()
        )
    }
    var newAdminEmail by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    var auditNote by remember(uiState.adminConfig) {
        mutableStateOf(uiState.adminConfig?.auditNote ?: "")
    }
    var diagnosticsStatus by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.adminConfig) {
        uiState.adminConfig?.let { cfg ->
            adminEmails = (listOf(AdminPolicy.PRIMARY_ADMIN_EMAIL) + cfg.adminEmails)
                .map { AdminPolicy.normalizeEmail(it) }
                .filter { it.isNotBlank() }
                .distinct()
            auditNote = cfg.auditNote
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
                            text = "Admin Console",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Operator controls & app configuration",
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
                            .testTag("admin_back"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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

            if (!uiState.isAdmin) {
                Box(
                    modifier = Modifier
                        .widthIn(max = maxContentWidth)
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LedgerGroupCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                                .testTag("admin_access_denied"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = semantic.expenseContainer,
                                modifier = Modifier.size(56.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = semantic.expense,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Restricted Admin Area",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "This console is reserved for verified operator accounts. Sign in with an authorized Google account to manage app controls.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = onNavigateBack,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Return")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = maxContentWidth)
                        .fillMaxSize()
                        .testTag("admin_console_list"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        // Verified Operator Status Hero
                        Surface(
                            shape = RoundedCornerShape(SpendlyTokens.HeroRadius),
                            color = semantic.heroSurface,
                            border = BorderStroke(1.dp, semantic.heroBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_operator_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(44.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = uiState.userEmail,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = semantic.onHeroSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "Verified Google Operator",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = semantic.onHeroSurfaceMuted,
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = semantic.incomeContainer,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.VerifiedUser,
                                                contentDescription = null,
                                                tint = semantic.income,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = "ADMIN",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = semantic.income,
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    AdminStatCell("Accounts", "${uiState.accounts.size}", Modifier.weight(1f))
                                    AdminStatCell("Entries", "${uiState.transactions.size}", Modifier.weight(1f))
                                    AdminStatCell("Subs", "${uiState.subscriptions.size}", Modifier.weight(1f))
                                    AdminStatCell("Currencies", "${CurrencyCatalog.supportedCurrencies.size}", Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    item {
                        // Public App Controls & Live Broadcast Banner
                        LedgerGroupCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp)
                                    .testTag("admin_public_config_card"),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Campaign,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Column {
                                        Text(
                                            text = "Global Broadcast & Guest Policy",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            text = "Published to signed-in users via cloud configuration.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Show Home Announcement", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Display a live status notice on the dashboard.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = announcementEnabled,
                                        onCheckedChange = { announcementEnabled = it },
                                        modifier = Modifier.testTag("admin_announcement_switch"),
                                    )
                                }

                                OutlinedTextField(
                                    value = announcementTitle,
                                    onValueChange = { announcementTitle = it.take(80) },
                                    label = { Text("Announcement Title") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_announcement_title_input"),
                                    shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                                )

                                OutlinedTextField(
                                    value = announcementBody,
                                    onValueChange = { announcementBody = it.take(240) },
                                    label = { Text("Announcement Message") },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_announcement_body_input"),
                                    shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                                )

                                HorizontalDivider(color = semantic.surfaceBorder)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Guest Mode Availability", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Allow device-local Guest ledger access from sign-in.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = guestModeEnabled,
                                        onCheckedChange = { guestModeEnabled = it },
                                        modifier = Modifier.testTag("admin_guest_mode_switch"),
                                    )
                                }
                            }
                        }
                    }

                    item {
                        LedgerGroupCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp)
                                    .testTag("admin_controls_card"),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "AI Quotas, Nudges & App Modules",
                                    style = MaterialTheme.typography.titleMedium,
                                )

                                // Free Daily AI Limit Stepper (3..30)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Free Daily AI Chat Quota", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Non-Pro daily prompts across all AI Partners (3–30).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        IconButton(
                                            onClick = { freeDailyAiLimit = (freeDailyAiLimit - 1).coerceAtLeast(3) },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("admin_ai_limit_dec"),
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease AI limit")
                                        }
                                        Text(
                                            text = "$freeDailyAiLimit/day",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                        )
                                        IconButton(
                                            onClick = { freeDailyAiLimit = (freeDailyAiLimit + 1).coerceAtMost(30) },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("admin_ai_limit_inc"),
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Increase AI limit")
                                        }
                                    }
                                }

                                // AI Pro Reminder Cap Selector (3 or 4)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("AI Pro Reminder Cap", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Stop reminding users after 3 or 4 dismissals.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(3 to "admin_nudge_cap_3", 4 to "admin_nudge_cap_4").forEach { (capValue, tag) ->
                                            val selected = proReminderMaxCount == capValue
                                            Surface(
                                                onClick = { proReminderMaxCount = capValue },
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                                border = BorderStroke(
                                                    0.75.dp,
                                                    if (selected) MaterialTheme.colorScheme.primary else semantic.surfaceBorder,
                                                ),
                                                modifier = Modifier.testTag(tag),
                                            ) {
                                                Text(
                                                    text = "${capValue}×",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(thickness = 0.5.dp, color = semantic.surfaceBorder)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Real Card & Google Wallet Bridge", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Show card scanner & Wallet shortcut in Accounts.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = walletBridgeEnabled,
                                        onCheckedChange = { walletBridgeEnabled = it },
                                        modifier = Modifier.testTag("admin_wallet_bridge_switch"),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Subscriptions Tracker Module", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Enable recurring bills & renewal tracking across Home and More.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = subscriptionsFeatureEnabled,
                                        onCheckedChange = { subscriptionsFeatureEnabled = it },
                                        modifier = Modifier.testTag("admin_subs_feature_switch"),
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                onSavePublicAppConfig(
                                    PublicAppConfig(
                                        announcementEnabled = announcementEnabled,
                                        announcementTitle = announcementTitle.trim(),
                                        announcementBody = announcementBody.trim(),
                                        guestModeEnabled = guestModeEnabled,
                                        freeDailyAiLimit = freeDailyAiLimit.coerceIn(3, 30),
                                        proReminderMaxCount = proReminderMaxCount.coerceIn(3, 4),
                                        walletBridgeEnabled = walletBridgeEnabled,
                                        subscriptionsFeatureEnabled = subscriptionsFeatureEnabled,
                                        updatedBy = uiState.userEmail,
                                    )
                                )
                            },
                            enabled = !uiState.isSyncing,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .pressBounce(pressScale = 0.97f)
                                .testTag("admin_save_public_button"),
                        ) {
                            Text("Publish App Controls")
                        }
                    }

                    item {
                        // Admin Allowlist Manager
                        LedgerGroupCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp)
                                    .testTag("admin_allowlist_card"),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "Authorized Admin Allowlist",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Only verified Google emails listed here can access the Admin Console or update app-wide settings.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    adminEmails.forEach { email ->
                                        val isPrimary = email == AdminPolicy.PRIMARY_ADMIN_EMAIL
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, semantic.surfaceBorder),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = email,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontWeight = FontWeight.Medium,
                                                    ),
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (isPrimary) {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                    ) {
                                                        Text(
                                                            text = "Primary",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                                        )
                                                    }
                                                } else {
                                                    IconButton(
                                                        onClick = {
                                                            adminEmails = adminEmails.filterNot { it == email }
                                                        },
                                                        modifier = Modifier.size(32.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Close,
                                                            contentDescription = "Remove $email",
                                                            tint = semantic.expense,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    OutlinedTextField(
                                        value = newAdminEmail,
                                        onValueChange = {
                                            newAdminEmail = it
                                            emailError = null
                                        },
                                        label = { Text("Add Gmail Address") },
                                        isError = emailError != null,
                                        supportingText = emailError?.let { err -> { Text(err) } },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_add_email_input"),
                                        shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                                    )
                                    Button(
                                        onClick = {
                                            val clean = AdminPolicy.normalizeEmail(newAdminEmail)
                                            when {
                                                !clean.contains("@") || !clean.substringAfter("@").contains(".") -> {
                                                    emailError = "Enter a valid email"
                                                }
                                                clean in adminEmails -> {
                                                    emailError = "Already listed"
                                                }
                                                else -> {
                                                    adminEmails = (adminEmails + clean).distinct()
                                                    newAdminEmail = ""
                                                    emailError = null
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(54.dp)
                                            .padding(top = 4.dp)
                                            .testTag("admin_add_email_button"),
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Add admin")
                                    }
                                }

                                OutlinedTextField(
                                    value = auditNote,
                                    onValueChange = { auditNote = it.take(400) },
                                    label = { Text("Operator Audit Note") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_audit_note_input"),
                                    shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                                )

                                OutlinedButton(
                                    onClick = {
                                        onSaveAdminConfig(
                                            AdminConfigRecord(
                                                adminEmails = adminEmails,
                                                auditNote = auditNote.trim(),
                                                updatedBy = uiState.userEmail,
                                            )
                                        )
                                    },
                                    enabled = !uiState.isSyncing,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                        contentColor = MaterialTheme.colorScheme.primary,
                                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .pressBounce(pressScale = 0.97f)
                                        .testTag("admin_save_allowlist_button"),
                                ) {
                                    Text("Save Admin Allowlist")
                                }
                            }
                        }
                    }

                    item {
                        // Diagnostics & Ledger Maintenance
                        LedgerGroupCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "Diagnostics & Ledger Tools",
                                    style = MaterialTheme.typography.titleMedium,
                                )

                                OutlinedButton(
                                    onClick = {
                                        val file = File(context.cacheDir, "spendly_admin_diagnostics.json")
                                        val json = """{"operator":"${uiState.userEmail}","accounts":${uiState.accounts.size},"transactions":${uiState.transactions.size},"budgets":${uiState.budgets.size},"subscriptions":${uiState.subscriptions.size},"currency":"${uiState.defaultCurrencyCode}","freeDailyAiLimit":$freeDailyAiLimit,"proReminderMaxCount":$proReminderMaxCount,"walletBridgeEnabled":$walletBridgeEnabled,"subscriptionsFeatureEnabled":$subscriptionsFeatureEnabled,"proActive":${proState.isProActive}}"""
                                        file.writeText(json)
                                        diagnosticsStatus = "Saved ${file.name} (${file.length()} bytes)"
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_export_diagnostics_button"),
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Export Diagnostics Snapshot")
                                }

                                diagnosticsStatus?.let { msg ->
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.income,
                                    )
                                }

                                OutlinedButton(
                                    onClick = { showClearConfirm = true },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, semantic.expense.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = semantic.expenseContainer.copy(alpha = 0.45f),
                                        contentColor = semantic.expense,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_clear_ledger_button"),
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Clear Personal Ledger Data")
                                }
                            }
                        }
                    }

                    item {
                        // Google Play Billing & Pro SKU Status
                        LedgerGroupCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp)
                                    .testTag("admin_play_billing_card"),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WorkspacePremium,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Column {
                                        Text(
                                            text = "Play Billing & Pro Subscriptions",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            text = "Automatic in-app membership SKU status for ${context.packageName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                Text(
                                    text = "Status: ${proState.connectionStatus.label} • Entitlement: ${if (proState.isProActive) "Pro Active" else "Free"}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    text = "Configured SKUs: ${SpendlyBillingProducts.ALL_SUBSCRIPTION_IDS.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                OutlinedButton(
                                    onClick = onRefreshPlayBilling,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                        contentColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_refresh_billing_button"),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sync Google Play Billing")
                                }
                            }
                        }
                    }

                    item {
                        val deviceDismissals = remember(nudgeVersion) {
                            ProNudgeStore.dismissCount(context)
                        }
                        LedgerGroupCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp)
                                    .testTag("admin_ai_telemetry_card"),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Column {
                                        Text(
                                            text = "Custom On-Device AI Engine",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            text = "100% custom Kotlin NLU, Habit Learner & Persona NLG",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Text(
                                    text = "Cloud Dependencies: 0 API keys · 0 external LLM calls\nPersonas: Business Partner, Strict Mom, Best Friend, Wealth Coach (EN + বাংলা)\nLocal Pro Reminder Dismissals: $deviceDismissals / $proReminderMaxCount",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                OutlinedButton(
                                    onClick = { ProNudgeStore.resetForTests(context) },
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_reset_nudge_button"),
                                ) {
                                    Text("Reset Local AI Reminder Counter")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear All Ledger Records?") },
            text = {
                Text("This permanently removes all accounts, transactions, budgets, and subscriptions in your current personal ledger.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearPersonalLedger()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("admin_clear_confirm_button"),
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showClearConfirm = false },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun AdminStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(11.dp),
        color = semantic.onHeroWell,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFamily,
                ),
                color = semantic.onHeroSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = semantic.onHeroSurfaceMuted,
                maxLines = 1,
            )
        }
    }
}
