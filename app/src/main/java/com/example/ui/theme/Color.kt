package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Palette — Apple HIG Inset Grouped Canvas (#F2F2F7), Pure Elevated White & System Blue
val LightBackground = Color(0xFFF2F2F7)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceLow = Color(0xFFF6F6FA)
val LightSurfaceContainer = Color(0xFFEBEBF0)
val LightSurfaceHigh = Color(0xFFE2E2EA)

val LightPrimary = Color(0xFF0066CC)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFE5F1FF)
val LightOnPrimaryContainer = Color(0xFF00366E)

val LightSecondary = Color(0xFF1C1C1E)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFE8E8ED)
val LightOnSecondaryContainer = Color(0xFF1C1C1E)

val LightTertiary = Color(0xFF0B8A56)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFE1F6EC)
val LightOnTertiaryContainer = Color(0xFF054B2E)

val LightOnSurface = Color(0xFF111216)
val LightOnSurfaceVariant = Color(0xFF4B505C)
val LightOutline = Color(0xFF7B818E)
val LightOutlineVariant = Color(0xFFD6D6DE)

val LightError = Color(0xFFD92D20)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFEE4E2)
val LightOnErrorContainer = Color(0xFF7A271A)

// Dark Palette — True Apple OLED Black Canvas (#000000), Elevated Graphite (#1C1C1E / #2C2C2E) & System Azure
val DarkBackground = Color(0xFF000000)
val DarkSurface = Color(0xFF1C1C1E)
val DarkSurfaceLow = Color(0xFF161618)
val DarkSurfaceContainer = Color(0xFF262629)
val DarkSurfaceHigh = Color(0xFF323236)

val DarkPrimary = Color(0xFF4DA3FF)
val DarkOnPrimary = Color(0xFF00244D)
val DarkPrimaryContainer = Color(0xFF103156)
val DarkOnPrimaryContainer = Color(0xFFDCEEFF)

val DarkSecondary = Color(0xFFE5E5EA)
val DarkOnSecondary = Color(0xFF1C1C1E)
val DarkSecondaryContainer = Color(0xFF2C2C2E)
val DarkOnSecondaryContainer = Color(0xFFF2F2F7)

val DarkTertiary = Color(0xFF30D158)
val DarkOnTertiary = Color(0xFF042D12)
val DarkTertiaryContainer = Color(0xFF113820)
val DarkOnTertiaryContainer = Color(0xFFCFFBE0)

val DarkOnSurface = Color(0xFFF5F5F7)
val DarkOnSurfaceVariant = Color(0xFFA8A8B3)
val DarkOutline = Color(0xFF7C7C86)
val DarkOutlineVariant = Color(0xFF38383D)

val DarkError = Color(0xFFFF453A)
val DarkOnError = Color(0xFF470804)
val DarkErrorContainer = Color(0xFF42171A)
val DarkOnErrorContainer = Color(0xFFFFE5E3)

@Immutable
data class SpendlySemanticColors(
    val isDark: Boolean,
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val transfer: Color,
    val transferContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val slateAccent: Color,
    val slateContainer: Color,
    val heroSurface: Color,
    val heroSurfaceElevated: Color,
    val heroBorder: Color,
    val heroAccent: Color,
    val heroGold: Color,
    val heroWarn: Color,
    val onHeroSurface: Color,
    val onHeroSurfaceMuted: Color,
    val onHeroWell: Color,
    val surfaceBorder: Color,
)

val LightSemanticColors = SpendlySemanticColors(
    isDark = false,
    income = Color(0xFF0B8A56),
    incomeContainer = Color(0xFFE1F6EC),
    expense = Color(0xFFD92D20),
    expenseContainer = Color(0xFFFEE4E2),
    transfer = Color(0xFF0066CC),
    transferContainer = Color(0xFFE5F1FF),
    warning = Color(0xFFC26A00),
    warningContainer = Color(0xFFFEF0C7),
    slateAccent = Color(0xFF4B505C),
    slateContainer = Color(0xFFEEEEF2),
    heroSurface = Color(0xFFFFFFFF),
    heroSurfaceElevated = Color(0xFFF7FAFF),
    heroBorder = Color(0xFFDCDCE3),
    heroAccent = Color(0xFF0B8A56),
    heroGold = Color(0xFF0066CC),
    heroWarn = Color(0xFFC26A00),
    onHeroSurface = Color(0xFF111216),
    onHeroSurfaceMuted = Color(0xFF4B505C),
    onHeroWell = Color(0xFFF2F2F7),
    surfaceBorder = Color(0xFFE0E0E7),
)

val DarkSemanticColors = SpendlySemanticColors(
    isDark = true,
    income = Color(0xFF30D158),
    incomeContainer = Color(0xFF113820),
    expense = Color(0xFFFF453A),
    expenseContainer = Color(0xFF42171A),
    transfer = Color(0xFF4DA3FF),
    transferContainer = Color(0xFF103156),
    warning = Color(0xFFFFD60A),
    warningContainer = Color(0xFF3A310B),
    slateAccent = Color(0xFFA8A8B3),
    slateContainer = Color(0xFF262629),
    heroSurface = Color(0xFF1C1C1E),
    heroSurfaceElevated = Color(0xFF262629),
    heroBorder = Color(0xFF38383D),
    heroAccent = Color(0xFF30D158),
    heroGold = Color(0xFF4DA3FF),
    heroWarn = Color(0xFFFFD60A),
    onHeroSurface = Color(0xFFF5F5F7),
    onHeroSurfaceMuted = Color(0xFFA8A8B3),
    onHeroWell = Color(0xFF2C2C2E),
    surfaceBorder = Color(0xFF323237),
)

val LocalSpendlyColors = staticCompositionLocalOf { LightSemanticColors }

fun categoryColorPair(iconKey: String?, isDark: Boolean = false): Pair<Color, Color> {
    if (isDark) {
        return when (iconKey) {
            "groceries" -> Color(0xFF34D399) to Color(0xFF103326)
            "dining" -> Color(0xFFFB923C) to Color(0xFF3B2214)
            "housing" -> Color(0xFF66A6DC) to Color(0xFF132D47)
            "transport" -> Color(0xFF4BBAD6) to Color(0xFF11303B)
            "utilities" -> Color(0xFFFBBF24) to Color(0xFF3A2B11)
            "shopping" -> Color(0xFFF87171) to Color(0xFF3E191C)
            "health" -> Color(0xFF4ADE80) to Color(0xFF133620)
            "travel" -> Color(0xFFA78BFA) to Color(0xFF262042)
            "salary" -> Color(0xFF34D399) to Color(0xFF103326)
            "freelance" -> Color(0xFF66A6DC) to Color(0xFF132D47)
            "interest" -> Color(0xFFFBBF24) to Color(0xFF3A2B11)
            else -> Color(0xFF66A6DC) to Color(0xFF132D47)
        }
    }
    return when (iconKey) {
        "groceries" -> Color(0xFF0B7A5C) to Color(0xFFE2F5EE)
        "dining" -> Color(0xFFEA580C) to Color(0xFFFFEDE2)
        "housing" -> Color(0xFF0B4F8A) to Color(0xFFEAF2FA)
        "transport" -> Color(0xFF0D7C9E) to Color(0xFFE2F4F9)
        "utilities" -> Color(0xFFD97706) to Color(0xFFFEF3C7)
        "shopping" -> Color(0xFFDC2626) to Color(0xFFFEECEC)
        "health" -> Color(0xFF16A34A) to Color(0xFFE4F7EA)
        "travel" -> Color(0xFF7C3AED) to Color(0xFFF1E9FE)
        "salary" -> Color(0xFF0B7A5C) to Color(0xFFE2F5EE)
        "freelance" -> Color(0xFF0B4F8A) to Color(0xFFEAF2FA)
        "interest" -> Color(0xFFD97706) to Color(0xFFFEF3C7)
        else -> Color(0xFF0B4F8A) to Color(0xFFEAF2FA)
    }
}
