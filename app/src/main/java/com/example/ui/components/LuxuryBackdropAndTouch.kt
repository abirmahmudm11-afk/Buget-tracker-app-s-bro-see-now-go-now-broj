package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SpendlyTheme
import com.example.ui.theme.SpendlyTokens

/**
 * Crisp tactile press-scale feedback for interactive buttons and chips.
 */
fun Modifier.pressBounce(
    enabled: Boolean = true,
    pressScale: Float = 0.96f,
    hapticOnPress: Boolean = false,
): Modifier = composed {
    if (!enabled) return@composed this

    val haptic = LocalHapticFeedback.current
    var isPressed by remember { mutableStateOf(false) }

    val animScale by animateFloatAsState(
        targetValue = if (isPressed) pressScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "buttonPressBounce",
    )

    this
        .pointerInput(enabled, hapticOnPress) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                isPressed = true
                if (hapticOnPress) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.none { it.pressed }) {
                        break
                    }
                }
                isPressed = false
            }
        }
        .graphicsLayer {
            scaleX = animScale
            scaleY = animScale
        }
}

/**
 * Subtle flat press response for cards — avoids distracting 3D tilt on standard UI containers.
 */
fun Modifier.touchSpringCard(
    enabled: Boolean = true,
    pressScale: Float = 0.988f,
    @Suppress("UNUSED_PARAMETER") maxTiltDeg: Float = 0f,
    hapticOnPress: Boolean = false,
): Modifier = pressBounce(
    enabled = enabled,
    pressScale = pressScale,
    hapticOnPress = hapticOnPress,
)

/**
 * Calm, clean app background surface without distracting grids or glowing blobs.
 */
@Composable
fun LuxuryVaultBackdrop(
    modifier: Modifier = Modifier,
    prominent: Boolean = false,
) {
    val bgColor = MaterialTheme.colorScheme.background
    val topWash = MaterialTheme.colorScheme.primary.copy(
        alpha = if (prominent) 0.025f else 0.0f,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .then(
                if (prominent) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(topWash, Color.Transparent),
                        )
                    )
                } else {
                    Modifier
                }
            ),
    )
}

/**
 * Clean elevated dark slate stage behind 3D Wallet Card decks.
 */
@Composable
fun WalletDeckStage(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val semantic = SpendlyTheme.semantic
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SpendlyTokens.HeroRadius),
        color = semantic.heroSurface,
        border = BorderStroke(1.dp, semantic.heroBorder),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            semantic.heroSurfaceElevated,
                            semantic.heroSurface,
                        ),
                    ),
                )
                .padding(horizontal = 12.dp, vertical = 14.dp),
            content = content,
        )
    }
}
