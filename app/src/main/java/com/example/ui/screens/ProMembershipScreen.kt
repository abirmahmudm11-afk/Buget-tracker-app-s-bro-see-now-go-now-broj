package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.billing.BillingConnectionStatus
import com.example.billing.ProEntitlementUiState
import com.example.billing.ProPlanOffer
import com.example.billing.SpendlyBillingProducts
import com.example.ui.components.LedgerGroupCard
import com.example.ui.components.pressBounce
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpendlyTheme
import com.example.ui.theme.SpendlyTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProMembershipScreen(
    proState: ProEntitlementUiState,
    onNavigateBack: () -> Unit,
    onSubscribe: (ProPlanOffer) -> Unit,
    onRefreshPurchases: () -> Unit,
    onManageInPlayStore: () -> Unit,
) {
    val semantic = SpendlyTheme.semantic
    val plans = proState.availablePlans
    var selectedProductId by remember(plans) {
        mutableStateOf(
            proState.activeProductId
                ?: plans.firstOrNull { it.productId == SpendlyBillingProducts.PRO_YEARLY }?.productId
                ?: plans.firstOrNull()?.productId
                ?: SpendlyBillingProducts.PRO_MONTHLY
        )
    }
    val selectedPlan = plans.firstOrNull { it.productId == selectedProductId } ?: plans.firstOrNull()

    BackHandler(onBack = onNavigateBack)

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .pressBounce(pressScale = 0.9f, hapticOnPress = true)
                            .minimumInteractiveComponentSize()
                            .testTag("pro_dismiss_button"),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
                            border = BorderStroke(0.75.dp, semantic.surfaceBorder),
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close and continue in Free Mode",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Spendly Pro",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Apple-grade Titanium Membership",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = onRefreshPurchases,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("pro_restore_button"),
                    ) {
                        if (proState.isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Text("Restore")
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
            val maxContentWidth = if (isWide) 980.dp else 640.dp

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = maxContentWidth)
                    .fillMaxSize()
                    .testTag("pro_membership_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item(key = "hero") {
                    ProHeroCard(
                        proState = proState,
                        onManageInPlayStore = onManageInPlayStore,
                    )
                }

                if (!proState.statusMessage.isNullOrBlank()) {
                    item(key = "status_banner") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (proState.isPendingPurchase) {
                                semantic.warningContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                0.75.dp,
                                if (proState.isPendingPurchase) {
                                    semantic.warning.copy(alpha = 0.45f)
                                } else {
                                    semantic.surfaceBorder
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pro_status_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (proState.isPendingPurchase) {
                                        Icons.Rounded.Schedule
                                    } else {
                                        Icons.Rounded.CloudDone
                                    },
                                    contentDescription = null,
                                    tint = if (proState.isPendingPurchase) {
                                        semantic.warning
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = proState.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                if (!proState.isProActive) {
                    item(key = "plans_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                                .testTag("pro_plans_section"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Choose Your Plan",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (proState.connectionStatus == BillingConnectionStatus.READY) {
                                    semantic.incomeContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(0.75.dp, semantic.surfaceBorder),
                            ) {
                                Text(
                                    text = proState.connectionStatus.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (proState.connectionStatus == BillingConnectionStatus.READY) {
                                        semantic.income
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    if (isWide && plans.size >= 2) {
                        item(key = "plans_wide_row") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                plans.forEach { plan ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        ProPlanCard(
                                            plan = plan,
                                            selected = plan.productId == selectedPlan?.productId,
                                            onSelect = { selectedProductId = plan.productId },
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        plans.forEach { plan ->
                            item(key = "plan_${plan.productId}") {
                                ProPlanCard(
                                    plan = plan,
                                    selected = plan.productId == selectedPlan?.productId,
                                    onSelect = { selectedProductId = plan.productId },
                                )
                            }
                        }
                    }

                    if (selectedPlan != null && selectedPlan.isFromPlayStore) {
                        item(key = "subscribe_cta") {
                            Button(
                                onClick = { onSubscribe(selectedPlan) },
                                enabled = !proState.isRefreshing && !proState.isPendingPurchase,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .pressBounce(pressScale = 0.97f, hapticOnPress = true)
                                    .testTag("pro_subscribe_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = buildString {
                                        append("Subscribe with Google Play")
                                        selectedPlan.formattedPrice?.let { price ->
                                            append(" · $price")
                                        }
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }
                    } else {
                        item(key = "unavailable_banner") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.75.dp, semantic.surfaceBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pro_unavailable_banner"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = if (proState.connectionStatus == BillingConnectionStatus.READY) {
                                            "Play Console Subscription Setup Needed"
                                        } else {
                                            "Google Play Checkout Unavailable Here"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = "Live pricing and automatic charges come directly from Google Play Console (${SpendlyBillingProducts.ALL_SUBSCRIPTION_IDS.joinToString(", ")}). Tap × anytime to continue using Spendly without interruption.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedButton(
                                        onClick = onRefreshPurchases,
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                            contentColor = MaterialTheme.colorScheme.primary,
                                        ),
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("pro_retry_billing_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Retry Google Play Sync")
                                    }
                                }
                            }
                        }
                    }
                }

                if (isWide) {
                    item(key = "benefits_and_steps_wide") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Box(modifier = Modifier.weight(1f)) { ProBenefitsCard() }
                            Box(modifier = Modifier.weight(1f)) { ProHowItWorksCard() }
                        }
                    }
                } else {
                    item(key = "benefits") {
                        ProBenefitsCard()
                    }
                    item(key = "how_it_works") {
                        ProHowItWorksCard()
                    }
                }

                item(key = "footer") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TextButton(
                            onClick = onManageInPlayStore,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("pro_footer_manage_play"),
                        ) {
                            Text("Manage or Cancel in Google Play")
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = "Cancel anytime in Google Play · Recurring billing activates only when you confirm checkout.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProHeroCard(
    proState: ProEntitlementUiState,
    onManageInPlayStore: () -> Unit,
) {
    val semantic = SpendlyTheme.semantic
    val titaniumGradient = Brush.linearGradient(
        colors = if (semantic.isDark) {
            listOf(Color(0xFF151821), Color(0xFF0E1117), Color(0xFF1A2233))
        } else {
            listOf(Color(0xFF10131A), Color(0xFF1B2333), Color(0xFF121826))
        },
    )
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF11151E),
        border = BorderStroke(
            width = 0.85.dp,
            color = if (proState.isProActive) {
                Color(0xFF30D158).copy(alpha = 0.55f)
            } else {
                Color.White.copy(alpha = 0.14f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pro_hero_card"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(titaniumGradient),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_aurora_backdrop_1797159117815),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.24f,
                modifier = Modifier.matchParentSize(),
            )
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (proState.isProActive) {
                            Color(0xFF30D158).copy(alpha = 0.18f)
                        } else if (proState.isPendingPurchase) {
                            Color(0xFFFFD60A).copy(alpha = 0.2f)
                        } else {
                            Color.White.copy(alpha = 0.12f)
                        },
                        border = BorderStroke(
                            0.75.dp,
                            if (proState.isProActive) Color(0xFF30D158).copy(alpha = 0.5f)
                            else Color.White.copy(alpha = 0.18f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (proState.isProActive) Icons.Rounded.Verified else Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = if (proState.isProActive) Color(0xFF30D158) else Color(0xFF64D2FF),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = when {
                                    proState.isProActive -> "PRO ACTIVE"
                                    proState.isPendingPurchase -> "PENDING PLAY SYNC"
                                    else -> "SPENDLY PRO"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                ),
                                color = if (proState.isProActive) Color(0xFF30D158) else Color.White,
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.1f),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFF64D2FF),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (proState.isProActive) {
                            proState.activePlanTitle
                        } else {
                            "Unlock the Full Titanium Studio"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp,
                        ),
                        color = Color.White,
                    )
                    Text(
                        text = when {
                            proState.isProActive && proState.isAutoRenewing ->
                                "Auto-renewing subscription active via Google Play."
                            proState.isProActive ->
                                "Active through the current Google Play billing period."
                            proState.isPendingPurchase ->
                                "Awaiting payment confirmation from Google Play."
                            else ->
                                "Unlimited On-Device AI Partners, Titanium & Metallic Card Vault finishes, and automated Google Play billing."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }

                if (proState.isProActive) {
                    proState.orderId?.takeIf { it.isNotBlank() }?.let { orderId ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.12f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Google Play Order",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.7f),
                                )
                                Text(
                                    text = orderId,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = Color.White,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onManageInPlayStore,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF0B0E14),
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .pressBounce(pressScale = 0.97f)
                            .testTag("pro_manage_play_button"),
                    ) {
                        Text(
                            text = "Manage Subscription in Google Play",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProPlanCard(
    plan: ProPlanOffer,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val semantic = SpendlyTheme.semantic
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (semantic.isDark) 0.35f else 0.48f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 1.75.dp else 0.75.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else semantic.surfaceBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .pressBounce(pressScale = 0.985f, hapticOnPress = true)
            .testTag("pro_plan_${plan.productId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (selected) "Selected" else "Not selected",
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = plan.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    if (!plan.freeTrialLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = semantic.incomeContainer,
                        ) {
                            Text(
                                text = plan.freeTrialLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = semantic.income,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    } else if (plan.productId == SpendlyBillingProducts.PRO_YEARLY) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = "Best Value",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = plan.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = plan.formattedPrice ?: "Play Store",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFamily,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (plan.isFromPlayStore) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Text(
                    text = if (plan.isFromPlayStore) plan.billingPeriodLabel else "Live on Play",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ProBenefitsCard() {
    val semantic = SpendlyTheme.semantic
    LedgerGroupCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
                .testTag("pro_benefits_card"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "What Unlocks with Pro",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            ProBenefitRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Unlimited AI Partners & Deep Audits",
                subtitle = "Unlimited conversations across Strict Mom, Business Partner, Best Friend & Wealth Coach in every mood and language.",
                tint = MaterialTheme.colorScheme.primary,
                bg = MaterialTheme.colorScheme.primaryContainer,
            )
            HorizontalDivider(thickness = 0.5.dp, color = semantic.surfaceBorder)
            ProBenefitRow(
                icon = Icons.Rounded.AccountBalanceWallet,
                title = "Titanium 3D Card Vault Finishes",
                subtitle = "Organize global cards and accounts with brushed metallic textures and unlimited custom vaults.",
                tint = semantic.income,
                bg = semantic.incomeContainer,
            )
            HorizontalDivider(thickness = 0.5.dp, color = semantic.surfaceBorder)
            ProBenefitRow(
                icon = Icons.Rounded.CurrencyExchange,
                title = "Multi-Currency Reports & Cloud Backups",
                subtitle = "Global exchange normalization with duplicate-safe CSV statement imports and JSON snapshots.",
                tint = semantic.transfer,
                bg = semantic.transferContainer,
            )
            HorizontalDivider(thickness = 0.5.dp, color = semantic.surfaceBorder)
            ProBenefitRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "Smart Threshold & Renewal Controls",
                subtitle = "Quiet, user-controlled 85% and 100% budget alerts you can silence completely anytime.",
                tint = semantic.warning,
                bg = semantic.warningContainer,
            )
        }
    }
}

@Composable
private fun ProHowItWorksCard() {
    val semantic = SpendlyTheme.semantic
    LedgerGroupCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
                .testTag("pro_how_it_works_card"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Autorenew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "How Automatic Billing Works",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }

            HowItWorksStep(
                number = "1",
                title = "Managed by Google Play",
                body = "Charges renew automatically through your Google Play account on your chosen monthly or annual cycle.",
            )
            HorizontalDivider(thickness = 0.5.dp, color = semantic.surfaceBorder)
            HowItWorksStep(
                number = "2",
                title = "Instant Cross-Device Sync",
                body = "Every app launch verifies active Play entitlements automatically so Pro stays unlocked on all your Android devices.",
            )
            HorizontalDivider(thickness = 0.5.dp, color = semantic.surfaceBorder)
            HowItWorksStep(
                number = "3",
                title = "Zero Lock-In",
                body = "Dismiss anytime with × to keep tracking without pressure, or cancel in Google Play with one tap.",
            )
        }
    }
}

@Composable
private fun HowItWorksStep(
    number: String,
    title: String,
    body: String,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(28.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProBenefitRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    bg: Color,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(11.dp),
            color = bg,
            modifier = Modifier.size(38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                )
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
