package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AccountRecord
import com.example.model.AccountSummary
import com.example.model.AccountType
import com.example.model.BudgetSummary
import com.example.model.MonthPeriod
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.theme.MoneyRowStyle
import com.example.ui.theme.SpendlyTheme
import com.example.ui.theme.SpendlyTokens
import com.example.ui.theme.categoryColorPair
import com.example.util.CardArtPreferences
import com.example.util.DateFormatters
import com.example.util.MoneyFormatter
import java.io.File
import java.util.Calendar
import java.util.Locale

@Composable
fun InstitutionBrandLogo(
    account: AccountRecord,
    artPrefs: CardArtPreferences? = null,
    onHeroBackground: Boolean = false,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
) {
    val context = LocalContext.current
    val logoPath = artPrefs?.logoPath
    val hasCustomLogo = remember(logoPath) {
        !logoPath.isNullOrBlank() && File(logoPath).exists()
    }
    val inst = account.institutionName.trim().lowercase()
    val net = account.cardNetwork.trim().lowercase()
    val name = account.name.trim().lowercase()

    if (hasCustomLogo && logoPath != null) {
        Surface(
            modifier = modifier.size(size),
            shape = RoundedCornerShape(9.dp),
            color = Color.White,
            border = BorderStroke(0.8.dp, Color.Black.copy(alpha = 0.10f)),
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(File(logoPath))
                    .crossfade(true)
                    .build(),
                contentDescription = "${account.institutionName.ifBlank { account.name }} logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .clip(RoundedCornerShape(7.dp)),
            )
        }
        return
    }

    val badgeBg = if (onHeroBackground) Color.White.copy(alpha = 0.94f) else MaterialTheme.colorScheme.surfaceContainerLow
    val badgeBorder = if (onHeroBackground) Color.White.copy(alpha = 0.45f) else SpendlyTheme.semantic.surfaceBorder

    when {
        "visa" in net -> {
            Surface(
                modifier = modifier.height(size * 0.88f),
                shape = RoundedCornerShape(8.dp),
                color = badgeBg,
                border = BorderStroke(0.8.dp, badgeBorder),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "VISA",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            letterSpacing = 0.6.sp,
                        ),
                        color = Color(0xFF1434CB),
                    )
                }
            }
        }
        "master" in net || net == "mc" -> {
            Surface(
                modifier = modifier.size(width = size * 1.25f, height = size * 0.88f),
                shape = RoundedCornerShape(8.dp),
                color = badgeBg,
                border = BorderStroke(0.8.dp, badgeBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(width = 24.dp, height = 15.dp)) {
                        val r = this.size.height * 0.46f
                        drawCircle(Color(0xFFEB001B), r, Offset(this.size.width * 0.36f, this.size.height / 2f))
                        drawCircle(Color(0xFFF79E1B).copy(alpha = 0.92f), r, Offset(this.size.width * 0.64f, this.size.height / 2f))
                    }
                }
            }
        }
        "amex" in net || "american" in net || "american" in inst -> {
            Surface(
                modifier = modifier.height(size * 0.88f),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF006FCF),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.5f)),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "AMEX",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp,
                        ),
                        color = Color.White,
                    )
                }
            }
        }
        "chase" in inst -> {
            Surface(
                modifier = modifier.size(size),
                shape = RoundedCornerShape(9.dp),
                color = badgeBg,
                border = BorderStroke(0.8.dp, badgeBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(size * 0.58f)) {
                        val w = this.size.width
                        val h = this.size.height
                        val t = w * 0.30f
                        val c = Color(0xFF117ACA)
                        drawRect(c, topLeft = Offset(t, 0f), size = Size(w - t, t * 0.82f))
                        drawRect(c, topLeft = Offset(w - t * 0.82f, t), size = Size(t * 0.82f, h - t))
                        drawRect(c, topLeft = Offset(0f, h - t * 0.82f), size = Size(w - t, t * 0.82f))
                        drawRect(c, topLeft = Offset(0f, 0f), size = Size(t * 0.82f, h - t))
                    }
                }
            }
        }
        "wise" in inst -> {
            Surface(
                modifier = modifier.size(size),
                shape = RoundedCornerShape(9.dp),
                color = Color(0xFF9FE870),
                border = BorderStroke(0.8.dp, Color(0xFF163300).copy(alpha = 0.16f)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(size * 0.54f)) {
                        val path = Path().apply {
                            moveTo(this@Canvas.size.width * 0.15f, this@Canvas.size.height * 0.15f)
                            lineTo(this@Canvas.size.width * 0.88f, this@Canvas.size.height * 0.15f)
                            lineTo(this@Canvas.size.width * 0.56f, this@Canvas.size.height * 0.50f)
                            lineTo(this@Canvas.size.width * 0.82f, this@Canvas.size.height * 0.50f)
                            lineTo(this@Canvas.size.width * 0.30f, this@Canvas.size.height * 0.88f)
                            lineTo(this@Canvas.size.width * 0.42f, this@Canvas.size.height * 0.50f)
                            lineTo(this@Canvas.size.width * 0.15f, this@Canvas.size.height * 0.50f)
                            close()
                        }
                        drawPath(path, Color(0xFF163300))
                    }
                }
            }
        }
        "bank of america" in inst || "bofa" in inst -> {
            Surface(
                modifier = modifier.size(size),
                shape = RoundedCornerShape(9.dp),
                color = badgeBg,
                border = BorderStroke(0.8.dp, badgeBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(size * 0.56f)) {
                        val w = this.size.width
                        val h = this.size.height
                        drawLine(Color(0xFF012169), Offset(0f, h * 0.65f), Offset(w * 0.55f, h * 0.15f), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(Color(0xFFE31837), Offset(w * 0.20f, h * 0.85f), Offset(w * 0.85f, h * 0.25f), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(Color(0xFFE31837), Offset(w * 0.45f, h * 0.90f), Offset(w, h * 0.48f), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    }
                }
            }
        }
        account.type == AccountType.CASH_WALLET || "cash" in name -> {
            Surface(
                modifier = modifier.size(size),
                shape = RoundedCornerShape(9.dp),
                color = badgeBg,
                border = BorderStroke(0.8.dp, badgeBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = account.name,
                        tint = SpendlyTheme.semantic.income,
                        modifier = Modifier.size(size * 0.55f),
                    )
                }
            }
        }
        account.type == AccountType.BANK_ACCOUNT || account.type == AccountType.SAVINGS_ACCOUNT -> {
            Surface(
                modifier = modifier.size(size),
                shape = RoundedCornerShape(9.dp),
                color = badgeBg,
                border = BorderStroke(0.8.dp, badgeBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = account.institutionName.ifBlank { account.name },
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(size * 0.54f),
                    )
                }
            }
        }
        else -> {
            val label = account.institutionName.ifBlank { account.name }.trim()
            val parts = label.split(" ").filter { it.isNotBlank() }
            val initials = when {
                parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
                parts.isNotEmpty() -> parts[0].take(2).uppercase()
                else -> "SP"
            }
            Surface(
                modifier = modifier.size(size),
                shape = RoundedCornerShape(9.dp),
                color = badgeBg,
                border = BorderStroke(0.8.dp, badgeBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.3.sp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

/**
 * Clean Midnight Ink banking balance card with total net balance, subtle asset/credit summary,
 * and interactive monthly Income / Spent cells.
 */
@Composable
fun SpendlyHorizonHeroCard(
    profileName: String,
    balanceMinor: Long,
    monthlyIncomeMinor: Long,
    monthlyExpenseMinor: Long,
    currencyCode: String,
    hideBalances: Boolean,
    onTogglePrivacy: () -> Unit,
    onIncomeClick: () -> Unit = {},
    onExpenseClick: () -> Unit = {},
    periodLabel: String = DateFormatters.formatShortMonth(MonthPeriod.current()),
    assetsMinor: Long = 0L,
    creditDueMinor: Long = 0L,
    transactionCount: Int = 0,
    dailySpendMinorByDay: List<Long> = emptyList(),
    overallBudgetSummary: BudgetSummary? = null,
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .pressBounce(pressScale = 0.99f, hapticOnPress = true)
            .testTag("home_header_card"),
        shape = RoundedCornerShape(SpendlyTokens.HeroRadius),
        color = semantic.heroSurface,
        border = BorderStroke(1.dp, semantic.heroBorder),
        shadowElevation = if (semantic.isDark) 0.dp else 3.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_aurora_backdrop_1797159117815),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (semantic.isDark) 0.24f else 0.14f,
                modifier = Modifier.matchParentSize(),
            )
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            semantic.heroSurfaceElevated.copy(alpha = if (semantic.isDark) 0.84f else 0.90f),
                            semantic.heroSurface.copy(alpha = if (semantic.isDark) 0.92f else 0.94f),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (semantic.isDark) Color(0xFF66A6DC) else Color(0xFF0B4F8A))
                                .copy(alpha = if (semantic.isDark) 0.22f else 0.085f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.90f, size.height * 0.12f),
                        radius = size.width * 0.65f,
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.90f, size.height * 0.12f),
                )
                val wavePath = Path().apply {
                    moveTo(0f, size.height * 0.72f)
                    cubicTo(
                        size.width * 0.28f, size.height * 0.56f,
                        size.width * 0.62f, size.height * 0.88f,
                        size.width, size.height * 0.60f,
                    )
                }
                drawPath(
                    path = wavePath,
                    color = (if (semantic.isDark) Color(0xFF93C5FD) else Color(0xFF0B4F8A))
                        .copy(alpha = if (semantic.isDark) 0.14f else 0.09f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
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
                    Text(
                        text = "Total balance",
                        style = MaterialTheme.typography.labelLarge,
                        color = semantic.onHeroSurfaceMuted,
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "$currencyCode · $periodLabel",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }

                Surface(
                    onClick = onTogglePrivacy,
                    shape = CircleShape,
                    color = semantic.onHeroWell,
                    modifier = Modifier
                        .pressBounce(pressScale = 0.9f, hapticOnPress = true)
                        .testTag("home_privacy_toggle"),
                ) {
                    Box(
                        modifier = Modifier.size(34.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (hideBalances) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (hideBalances) "Show balances" else "Hide balances",
                            tint = semantic.onHeroSurface,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (hideBalances) {
                    Text(
                        text = "••••••",
                        style = MoneyHeroStyle.copy(fontSize = 36.sp, lineHeight = 42.sp),
                        color = semantic.onHeroSurface,
                        modifier = Modifier.testTag("home_total_balance_value"),
                    )
                } else {
                    val formatted = MoneyFormatter.formatMinor(balanceMinor, currencyCode)
                    val dotIdx = formatted.lastIndexOf('.')
                    val annotated = if (dotIdx > 0 && formatted.length - dotIdx == 3) {
                        buildAnnotatedString {
                            append(formatted.substring(0, dotIdx))
                            withStyle(
                                SpanStyle(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = semantic.onHeroSurfaceMuted,
                                )
                            ) {
                                append(formatted.substring(dotIdx))
                            }
                        }
                    } else {
                        buildAnnotatedString { append(formatted) }
                    }
                    Text(
                        text = annotated,
                        style = MoneyHeroStyle.copy(fontSize = 36.sp, lineHeight = 42.sp),
                        color = semantic.onHeroSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_total_balance_value"),
                    )
                }

                val summaryText = if (hideBalances) {
                    "Assets •••• · Credit due ••••"
                } else if (creditDueMinor > 0L) {
                    "Assets ${MoneyFormatter.formatMinor(assetsMinor, currencyCode)} · Credit due ${MoneyFormatter.formatMinor(creditDueMinor, currencyCode)}"
                } else {
                    "Assets ${MoneyFormatter.formatMinor(assetsMinor, currencyCode)} · $transactionCount ${if (transactionCount == 1) "entry" else "entries"} this month"
                }
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.onHeroSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = onIncomeClick,
                    shape = RoundedCornerShape(14.dp),
                    color = semantic.onHeroWell,
                    modifier = Modifier
                        .weight(1f)
                        .pressBounce(pressScale = 0.96f, hapticOnPress = true)
                        .testTag("home_monthly_income_tile"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(semantic.heroAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = semantic.heroAccent,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Income",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.onHeroSurfaceMuted,
                            )
                            Text(
                                text = if (hideBalances) "••••" else "+${MoneyFormatter.formatMinor(monthlyIncomeMinor, currencyCode)}",
                                style = MoneyRowStyle.copy(fontSize = 13.5.sp),
                                color = semantic.onHeroSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Surface(
                    onClick = onExpenseClick,
                    shape = RoundedCornerShape(14.dp),
                    color = semantic.onHeroWell,
                    modifier = Modifier
                        .weight(1f)
                        .pressBounce(pressScale = 0.96f, hapticOnPress = true)
                        .testTag("home_monthly_spending_tile"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(semantic.expense.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = if (semantic.isDark) Color(0xFFFCA5A5) else semantic.expense,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Spent",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.onHeroSurfaceMuted,
                            )
                            Text(
                                text = if (hideBalances) "••••" else "-${MoneyFormatter.formatMinor(monthlyExpenseMinor, currencyCode)}",
                                style = MoneyRowStyle.copy(fontSize = 13.5.sp),
                                color = semantic.onHeroSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Cashflow Ratio Bar + Daily Spend Sparkline + Budget Pill
            val totalFlow = (monthlyIncomeMinor + monthlyExpenseMinor).coerceAtLeast(1L)
            val incomeFraction = if (monthlyIncomeMinor + monthlyExpenseMinor == 0L) {
                0.5f
            } else {
                (monthlyIncomeMinor.toFloat() / totalFlow.toFloat()).coerceIn(0.08f, 0.92f)
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = semantic.onHeroWell,
                border = BorderStroke(1.dp, semantic.heroBorder.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_hero_cashflow_bar"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val budgetPct = overallBudgetSummary?.let { (it.progress * 100).toInt() }
                        Text(
                            text = if (budgetPct != null) {
                                "Monthly cashflow · Budget $budgetPct% used"
                            } else {
                                "Monthly cashflow pulse"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = semantic.onHeroSurfaceMuted,
                        )
                        val netMinor = monthlyIncomeMinor - monthlyExpenseMinor
                        Text(
                            text = if (hideBalances) "••••" else {
                                val sign = if (netMinor >= 0L) "+" else "-"
                                "$sign${MoneyFormatter.formatMinor(kotlin.math.abs(netMinor), currencyCode)}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (netMinor >= 0L) semantic.heroAccent else semantic.expense,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(semantic.expense.copy(alpha = 0.28f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(incomeFraction)
                                .clip(RoundedCornerShape(999.dp))
                                .background(semantic.heroAccent),
                        )
                    }

                    val sparkValues = remember(dailySpendMinorByDay) {
                        val recent = dailySpendMinorByDay.takeLast(14)
                        if (recent.isEmpty()) List(14) { 0L } else recent
                    }
                    val maxSpark = (sparkValues.maxOrNull() ?: 0L).coerceAtLeast(1L)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .testTag("home_hero_sparkline"),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        sparkValues.forEachIndexed { idx, value ->
                            val frac = if (value == 0L) 0.14f else (value.toFloat() / maxSpark.toFloat()).coerceIn(0.22f, 1f)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(frac)
                                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                    .background(
                                        if (value > 0L) {
                                            semantic.heroAccent.copy(alpha = 0.45f + 0.45f * (idx / 14f))
                                        } else {
                                            semantic.onHeroSurfaceMuted.copy(alpha = 0.22f)
                                        },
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
fun QuickAccountSummaryCard(
    summary: AccountSummary,
    artPrefs: CardArtPreferences?,
    isFeatured: Boolean = false,
    hideBalances: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val account = summary.account
    val semantic = SpendlyTheme.semantic
    val isLiability = account.type.isLiability
    val finishPreset = remember(account, artPrefs?.finishId) {
        CardFinishPreset.resolve(account, artPrefs?.finishId)
    }

    val titleColor = MaterialTheme.colorScheme.onSurfaceVariant
    val valueColor = when {
        isLiability && summary.calculatedBalanceMinor > 0L -> semantic.expense
        !isLiability && summary.calculatedBalanceMinor < 0L -> semantic.expense
        else -> MaterialTheme.colorScheme.onSurface
    }
    val displayBalance = if (hideBalances) {
        "••••"
    } else if (isLiability && summary.calculatedBalanceMinor > 0L) {
        "-${MoneyFormatter.formatMinor(summary.calculatedBalanceMinor, account.currencyCode)}"
    } else if (!isLiability && summary.calculatedBalanceMinor > 0L) {
        "+${MoneyFormatter.formatMinor(summary.calculatedBalanceMinor, account.currencyCode)}"
    } else {
        MoneyFormatter.formatMinor(summary.calculatedBalanceMinor, account.currencyCode)
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .height(112.dp)
            .pressBounce(pressScale = 0.97f, hapticOnPress = true)
            .testTag("home_account_pill_${account.id}"),
        shape = RoundedCornerShape(SpendlyTokens.CardRadius),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.surfaceBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InstitutionBrandLogo(
                    account = account,
                    artPrefs = artPrefs,
                    onHeroBackground = false,
                    size = 26.dp,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Text(
                        text = if (account.lastFour.isNotBlank()) "••${account.lastFour}" else account.currencyCode,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = titleColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = displayBalance,
                    style = MoneyRowStyle.copy(
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isLiability && account.creditLimitMinor != null && account.creditLimitMinor > 0L) {
                    val util = (summary.calculatedBalanceMinor.toFloat() / account.creditLimitMinor.toFloat()).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 3.dp)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(util)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (util >= 0.8f) semantic.expense else semantic.warning),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean Monthly Spending & Category Allocation card.
 */
@Composable
fun SpendingAnalyticsArcCard(
    period: MonthPeriod,
    incomeMinor: Long,
    expenseMinor: Long,
    currencyCode: String,
    slices: List<CategoryChartSlice>,
    hideBalances: Boolean,
    onCategoryClick: (String) -> Unit,
    onOpenReports: () -> Unit,
    topExpenseSummary: Pair<String, Long>? = null,
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic
    val netMinor = incomeMinor - expenseMinor
    val isDeficit = netMinor < 0L
    val spentRatio = when {
        incomeMinor > 0L -> (expenseMinor.toFloat() / incomeMinor.toFloat()).coerceIn(0f, 1f)
        expenseMinor > 0L -> 1f
        else -> 0f
    }

    var revealed by remember(incomeMinor, expenseMinor, period) { mutableStateOf(false) }
    LaunchedEffect(incomeMinor, expenseMinor, period) { revealed = true }

    val animatedBurn by animateFloatAsState(
        targetValue = if (revealed) spentRatio else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "burnVelocityBar",
    )

    val meterColor = when {
        isDeficit || spentRatio >= 1f -> semantic.expense
        spentRatio >= 0.80f -> semantic.warning
        else -> MaterialTheme.colorScheme.primary
    }
    val totalExpenseForRank = remember(slices) { slices.sumOf { it.amountMinor }.coerceAtLeast(1L) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_category_pie_card"),
        shape = RoundedCornerShape(SpendlyTokens.HeroRadius),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.surfaceBorder),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Monthly spending",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = DateFormatters.formatMonthPeriod(period),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                TextButton(
                    onClick = onOpenReports,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier
                        .pressBounce(pressScale = 0.94f, hapticOnPress = true)
                        .testTag("home_categories_reports"),
                ) {
                    Text(
                        text = "Full reports",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            // Net cash flow summary row + progress bar
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (hideBalances) "••••" else MoneyFormatter.formatMinor(expenseMinor, currencyCode),
                        style = MoneyHeroStyle.copy(fontSize = 24.sp, lineHeight = 30.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDeficit) semantic.expenseContainer else semantic.incomeContainer,
                    ) {
                        Text(
                            text = if (hideBalances) "Net ••••"
                            else "Net ${MoneyFormatter.formatMinor(netMinor, currencyCode, showPositivePlus = true)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isDeficit) semantic.expense else semantic.income,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedBurn)
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(meterColor),
                    )
                }
            }

            if (slices.isEmpty()) {
                Text(
                    text = "No expenses recorded for ${DateFormatters.formatMonthPeriod(period)} yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    slices.take(5).forEach { slice ->
                        val w = (slice.amountMinor.toFloat() / totalExpenseForRank.toFloat()).coerceAtLeast(0.03f)
                        Box(
                            modifier = Modifier
                                .weight(w)
                                .fillMaxHeight()
                                .background(slice.color),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    slices.take(4).forEachIndexed { idx, slice ->
                        val ratio = (slice.amountMinor.toFloat() / totalExpenseForRank.toFloat()).coerceIn(0f, 1f)
                        val pct = (ratio * 100f).toInt()
                        val resolvedIconKey = slice.iconKey.ifBlank { slice.categoryId.removePrefix("cat_") }
                        val (catTint, catBg) = categoryColorPair(resolvedIconKey, semantic.isDark)

                        Surface(
                            onClick = { onCategoryClick(slice.categoryId) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressBounce(pressScale = 0.98f, hapticOnPress = true)
                                .minimumInteractiveComponentSize()
                                .testTag("analytics_rank_${idx + 1}"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(catBg),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = categoryIconFor(resolvedIconKey),
                                                contentDescription = slice.label,
                                                tint = catTint,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        Text(
                                            text = slice.label,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = if (hideBalances) "••••" else MoneyFormatter.formatMinor(slice.amountMinor, currencyCode),
                                            style = MoneyRowStyle.copy(fontSize = 13.5.sp),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MaterialTheme.colorScheme.surface),
                                ) {
                                    val animSliceRatio by animateFloatAsState(
                                        targetValue = if (revealed) ratio else 0f,
                                        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                                        label = "analyticsSlice_$idx",
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animSliceRatio)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(slice.color),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeAlertsBottomSheet(
    alerts: List<BudgetSummary>,
    hideBalances: Boolean,
    onTogglePrivacy: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = SpendlyTheme.semantic

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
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
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = "Ledger Alerts",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenSettings()
                    },
                    modifier = Modifier.pressBounce(pressScale = 0.92f, hapticOnPress = true),
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Settings")
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.8.dp, semantic.surfaceBorder),
                modifier = Modifier.pressBounce(pressScale = 0.97f, hapticOnPress = true),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTogglePrivacy() }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Privacy Masking", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Hide balances across dashboard cards",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = hideBalances, onCheckedChange = { onTogglePrivacy() })
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

            if (alerts.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = semantic.incomeContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "All active budgets are within healthy thresholds.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.income,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                alerts.forEach { b ->
                    val isOver = b.isOverspent
                    Surface(
                        onClick = {
                            onDismiss()
                            onOpenBudgets()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isOver) semantic.expenseContainer else semantic.warningContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressBounce(pressScale = 0.96f, hapticOnPress = true),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = if (isOver) "Over Budget: ${b.budget.name}" else "Approaching Limit: ${b.budget.name}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isOver) semantic.expense else semantic.warning,
                            )
                            Text(
                                text = "${(b.progress * 100).toInt()}% used • Limit ${MoneyFormatter.formatMinor(b.budget.limitMinor, b.budget.currencyCode)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .pressBounce(pressScale = 0.95f, hapticOnPress = true),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Done")
            }
        }
    }
}
