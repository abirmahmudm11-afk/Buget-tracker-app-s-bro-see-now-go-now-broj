package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.GoogleSignInButton
import com.example.auth.attemptAutoSignIn
import com.example.ui.components.EmvChipGraphic
import com.example.ui.components.HolographicSecuritySeal
import com.example.ui.components.SpendlyBrandMark
import com.example.ui.components.pressBounce
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MoneyRowStyle
import com.example.ui.theme.PlusJakartaFamily
import com.example.ui.theme.SpendlyTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class WelcomeFeatureSlide(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
)

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit = {},
    enableAutoSignIn: Boolean = true,
    initialError: String? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var authError by remember(initialError) { mutableStateOf(initialError) }
    var isCheckingSession by remember(enableAutoSignIn) { mutableStateOf(enableAutoSignIn) }
    val semantic = SpendlyTheme.semantic

    LaunchedEffect(enableAutoSignIn) {
        if (!enableAutoSignIn) {
            isCheckingSession = false
            return@LaunchedEffect
        }
        delay(120)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingSession = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingSession = false
            },
            scope = scope,
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 760.dp
        val isCompactHeight = maxHeight < 540.dp
        val bottomCanvasColor = MaterialTheme.colorScheme.background

        AuthCleanBackdrop()

        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (!isWide) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        bottomCanvasColor.copy(alpha = 0.94f),
                                        bottomCanvasColor,
                                    )
                                )
                            )
                            .navigationBarsPadding(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 460.dp)
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 20.dp,
                                    vertical = if (isCompactHeight) 8.dp else 16.dp,
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 9.dp),
                        ) {
                            AuthSignInControls(
                                isCheckingSession = isCheckingSession,
                                compact = isCompactHeight,
                                onDarkBackground = semantic.isDark,
                                onAuthSuccess = {
                                    authError = null
                                    onAuthSuccess()
                                },
                                onContinueAsGuest = {
                                    authError = null
                                    onContinueAsGuest()
                                },
                                onAuthError = { msg -> authError = msg },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
                    .let { if (isWide) it.navigationBarsPadding() else it },
                contentAlignment = Alignment.Center,
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 1020.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 36.dp, vertical = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(44.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(22.dp),
                        ) {
                            AuthTopBrandBar()
                            AuthWelcomeHeadline(compact = false)
                            AuthErrorBanner(
                                authError = authError,
                                onDismiss = { authError = null },
                            )
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, semantic.surfaceBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    AuthSignInControls(
                                        isCheckingSession = isCheckingSession,
                                        compact = false,
                                        onDarkBackground = semantic.isDark,
                                        onAuthSuccess = {
                                            authError = null
                                            onAuthSuccess()
                                        },
                                        onContinueAsGuest = {
                                            authError = null
                                            onContinueAsGuest()
                                        },
                                        onAuthError = { msg -> authError = msg },
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auth_hero_card"),
                            contentAlignment = Alignment.Center,
                        ) {
                            AuthWalletShowcase(compact = false)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 460.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                horizontal = 20.dp,
                                vertical = if (isCompactHeight) 8.dp else 18.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 18.dp),
                    ) {
                        AuthTopBrandBar()

                        AuthWelcomeHeadline(compact = isCompactHeight)

                        AuthErrorBanner(
                            authError = authError,
                            onDismiss = { authError = null },
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_hero_card"),
                            contentAlignment = Alignment.Center,
                        ) {
                            AuthWalletShowcase(compact = isCompactHeight)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthCleanBackdrop() {
    val semantic = SpendlyTheme.semantic
    val baseColor = MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary
    val emeraldColor = semantic.income

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(baseColor),
    ) {
        if (!semantic.isDark) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White,
                        baseColor,
                    ),
                ),
            )
        }
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = if (semantic.isDark) 0.16f else 0.03f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.88f, size.height * 0.14f),
                radius = size.width * 0.85f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    emeraldColor.copy(alpha = if (semantic.isDark) 0.10f else 0.025f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.14f, size.height * 0.72f),
                radius = size.width * 0.72f,
            ),
        )
    }
}

@Composable
private fun AuthTopBrandBar() {
    val semantic = SpendlyTheme.semantic
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SpendlyBrandMark(sizeDp = 34)
            Text(
                text = "Spendly",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = PlusJakartaFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    letterSpacing = (-0.5).sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, semantic.surfaceBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = semantic.income,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = "Encrypted sync",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AuthWelcomeHeadline(compact: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 8.dp)) {
        Text(
            text = "Every account,\nfinally in one place.",
            style = if (compact) {
                MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 22.sp,
                    lineHeight = 27.sp,
                )
            } else {
                MaterialTheme.typography.displaySmall.copy(
                    fontSize = 33.sp,
                    lineHeight = 39.sp,
                )
            },
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Track bank accounts, cards, and monthly spending limits privately with Google or as a guest.",
            style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AuthWalletShowcase(compact: Boolean) {
    val semantic = SpendlyTheme.semantic
    val isDark = semantic.isDark
    val slides = remember(semantic) {
        listOf(
            WelcomeFeatureSlide(
                title = "All cards & accounts",
                subtitle = "Checking, savings, cash, and credit cards organized together.",
                icon = Icons.Rounded.AccountBalanceWallet,
                accent = semantic.transfer,
            ),
            WelcomeFeatureSlide(
                title = "Multi-currency ready",
                subtitle = "Native support for USD, EUR, GBP, BDT, JPY, and 30+ currencies.",
                icon = Icons.Rounded.Public,
                accent = semantic.income,
            ),
            WelcomeFeatureSlide(
                title = "Smart monthly budgets",
                subtitle = "Clear spending limits with instant category alerts and reports.",
                icon = Icons.Rounded.PieChart,
                accent = semantic.warning,
            ),
        )
    }
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    val shimmer = rememberInfiniteTransition(label = "authCardShimmer")
    val glintPos by shimmer.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "authGlintPos",
    )

    val cardGradColors = if (isDark) {
        listOf(Color(0xFF0E1D31), Color(0xFF091423), Color(0xFF132945))
    } else {
        listOf(Color(0xFFFFFFFF), Color(0xFFF6F9FD), Color(0xFFEAF2FA))
    }
    val cardBorderColor = if (isDark) Color(0xFF213857) else Color(0xFFD0DEED)
    val cardInkPrimary = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val cardInkMuted = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardContactlessTint = if (isDark) Color.White.copy(alpha = 0.72f) else Color(0xFF334155)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 14.dp),
    ) {
        // High-craft physical metallic card centerpiece with authentic guilloche, SIM-like EMV chip & hologram
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (isDark) Color(0xFF0B1626) else Color.White,
            border = BorderStroke(1.dp, cardBorderColor),
            shadowElevation = if (isDark) 0.dp else 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 118.dp else 210.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height

                    drawRect(
                        brush = Brush.linearGradient(
                            colors = cardGradColors,
                            start = Offset(0f, 0f),
                            end = Offset(w, h),
                        ),
                    )

                    // Diagonal micro-guilloche security lines
                    val microInk = if (isDark) Color.White.copy(alpha = 0.032f) else Color(0xFF0F172A).copy(alpha = 0.028f)
                    val step = 12.dp.toPx()
                    var hx = -h
                    while (hx < w + h) {
                        drawLine(
                            color = microInk,
                            start = Offset(hx, h),
                            end = Offset(hx + h * 0.85f, 0f),
                            strokeWidth = 0.65.dp.toPx(),
                        )
                        hx += step
                    }

                    // Dynamic metallic specular sweep
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (if (isDark) Color(0xFF66A6DC) else Color(0xFF0B4F8A))
                                    .copy(alpha = if (isDark) 0.24f else 0.065f),
                                Color.Transparent,
                            ),
                            center = Offset(w * (0.25f + 0.55f * glintPos), h * 0.2f),
                            radius = w * 0.58f,
                        ),
                        radius = w * 0.58f,
                        center = Offset(w * (0.25f + 0.55f * glintPos), h * 0.2f),
                    )

                    // Concentric orbital security rings
                    val ringInk = if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFF0B4F8A).copy(alpha = 0.06f)
                    drawCircle(
                        color = ringInk,
                        radius = h * 0.85f,
                        center = Offset(w * 0.88f, h * 0.16f),
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                    drawCircle(
                        color = ringInk,
                        radius = h * 0.54f,
                        center = Offset(w * 0.88f, h * 0.16f),
                        style = Stroke(width = 0.9.dp.toPx()),
                    )

                    // Recessed inner metallic bezel frame
                    val bezelInset = 6.dp.toPx()
                    drawRoundRect(
                        color = if (isDark) Color.White.copy(alpha = 0.11f) else Color(0xFF0F172A).copy(alpha = 0.07f),
                        topLeft = Offset(bezelInset, bezelInset),
                        size = Size(w - bezelInset * 2f, h - bezelInset * 2f),
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(width = 0.8.dp.toPx()),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = if (compact) 12.dp else 18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Top Row: Issuer Mark, Tier Label & Multi-Currency Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "SPENDLY",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = PlusJakartaFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.8.sp,
                                ),
                                color = cardInkPrimary,
                            )
                            if (!compact) {
                                Text(
                                    text = "PERSONAL LEDGER",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.5.sp,
                                        letterSpacing = 0.9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = cardInkMuted,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (!compact) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFEAF2FA),
                                ) {
                                    Text(
                                        text = "MULTI-CURRENCY",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.6.sp,
                                        ),
                                        color = if (isDark) Color(0xFF8CC2EF) else Color(0xFF0B4F8A),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.Contactless,
                                contentDescription = null,
                                tint = cardContactlessTint,
                                modifier = Modifier.size(if (compact) 18.dp else 21.dp),
                            )
                        }
                    }

                    // Middle Row: Realistic 8-Pad SIM-Style EMV Chip + Orientation Arrow + Holographic Seal
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            EmvChipGraphic(
                                goldChip = true,
                                modifier = Modifier.size(
                                    width = if (compact) 34.dp else 46.dp,
                                    height = if (compact) 24.dp else 33.dp,
                                ),
                            )
                            Canvas(modifier = Modifier.size(width = 7.dp, height = 10.dp)) {
                                val path = Path().apply {
                                    moveTo(size.width, 0f)
                                    lineTo(0f, size.height * 0.5f)
                                    lineTo(size.width, size.height)
                                    close()
                                }
                                drawPath(path, color = cardInkMuted.copy(alpha = 0.6f))
                            }
                        }

                        if (!compact) {
                            HolographicSecuritySeal(
                                modifier = Modifier.size(width = 34.dp, height = 22.dp),
                            )
                        }
                    }

                    // Bottom Row: Masked Card Number + Valid Thru + Cardholder + Network Mark
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "••••  ••••  ••••  ••••",
                                style = MoneyRowStyle.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = if (compact) 13.5.sp else 16.sp,
                                    letterSpacing = 1.6.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = cardInkPrimary,
                            )
                            if (!compact) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Column {
                                        Text(
                                            text = "LEDGER",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 6.5.sp,
                                                letterSpacing = 0.5.sp,
                                            ),
                                            color = cardInkMuted,
                                        )
                                        Text(
                                            text = "SPENDLY VAULT",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                letterSpacing = 0.8.sp,
                                            ),
                                            color = cardInkPrimary.copy(alpha = 0.90f),
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "ACCESS",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 6.5.sp,
                                                letterSpacing = 0.5.sp,
                                            ),
                                            color = cardInkMuted,
                                        )
                                        Text(
                                            text = "CLOUD OR GUEST",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                letterSpacing = 0.8.sp,
                                            ),
                                            color = cardInkPrimary.copy(alpha = 0.90f),
                                        )
                                    }
                                }
                            }
                        }

                        // Dual overlapping card network circles
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Canvas(modifier = Modifier.size(width = 40.dp, height = 24.dp)) {
                                val r = size.height * 0.47f
                                val cy = size.height / 2f
                                val lx = size.width * 0.36f
                                val rx = size.width * 0.64f
                                drawCircle(
                                    color = Color(0xFFEB001B),
                                    radius = r,
                                    center = Offset(lx, cy),
                                )
                                drawCircle(
                                    color = Color(0xFFF79E1B).copy(alpha = 0.92f),
                                    radius = r,
                                    center = Offset(rx, cy),
                                )
                                drawOval(
                                    color = Color(0xFFFF5F00),
                                    topLeft = Offset((lx + rx) / 2f - r * 0.38f, cy - r * 0.80f),
                                    size = Size(r * 0.76f, r * 1.60f),
                                )
                            }
                            if (!compact) {
                                Text(
                                    text = "spendly pay",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 7.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = cardInkMuted,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!compact) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
                pageSpacing = 10.dp,
            ) { page ->
                val slide = slides[page]
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, semantic.surfaceBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(slide.accent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = slide.icon,
                                contentDescription = null,
                                tint = slide.accent,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = slide.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = slide.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                slides.forEachIndexed { idx, _ ->
                    val selected = pagerState.currentPage == idx
                    Surface(
                        onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (selected) 22.dp else 7.dp),
                    ) {}
                }
            }
        }
    }
}

@Composable
private fun AuthSignInControls(
    isCheckingSession: Boolean,
    compact: Boolean,
    onDarkBackground: Boolean,
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit,
    onAuthError: (String) -> Unit,
) {
    AnimatedVisibility(visible = isCheckingSession) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("auth_checking_session"),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 1.8.dp,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Restoring your Google session…",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    GoogleSignInButton(
        onAuthSuccess = onAuthSuccess,
        onAuthError = onAuthError,
        enabled = !isCheckingSession,
        onDarkBackground = onDarkBackground,
        modifier = if (compact) Modifier.height(46.dp) else Modifier,
    )

    OutlinedButton(
        onClick = onContinueAsGuest,
        enabled = !isCheckingSession,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 44.dp else 50.dp)
            .pressBounce(enabled = !isCheckingSession, pressScale = 0.98f)
            .testTag("guest_sign_in_button"),
    ) {
        Icon(
            imageVector = Icons.Rounded.PersonOutline,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Continue as Guest",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        )
    }

    if (!compact) {
        Text(
            text = "Sign in with Google for cloud sync, or try locally in Guest mode.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AuthErrorBanner(
    authError: String?,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(visible = authError != null) {
        authError?.let { errorMsg ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_error_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = "Sign-in error",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .pressBounce(pressScale = 0.9f)
                            .testTag("auth_error_dismiss"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss error",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
