package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BilalDarkColorScheme = darkColorScheme(
    primary = SovereignGold,
    onPrimary = ObsidianBlack,
    primaryContainer = GoldContainer,
    onPrimaryContainer = BrightGold,
    secondary = ElectricBlue,
    onSecondary = ObsidianBlack,
    secondaryContainer = ElevatedNavy,
    onSecondaryContainer = TextPrimary,
    tertiary = BullishEmerald,
    onTertiary = ObsidianBlack,
    tertiaryContainer = BullishContainer,
    onTertiaryContainer = BullishEmerald,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = DeepNavy,
    onSurface = TextPrimary,
    surfaceVariant = MidnightCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = DeepNavy,
    surfaceContainer = MidnightCard,
    surfaceContainerHigh = ElevatedNavy,
    surfaceContainerHighest = BorderNavy,
    outline = BorderNavy,
    outlineVariant = ColorTokens.SubtleDivider,
    error = BearishCrimson,
    onError = TextPrimary,
    errorContainer = BearishContainer,
    onErrorContainer = BearishCrimson
)

private object ColorTokens {
    val SubtleDivider = androidx.compose.ui.graphics.Color(0xFF1D2A4A)
}

val BilalShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BilalAiTraderTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BilalDarkColorScheme,
        typography = BilalTypography,
        shapes = BilalShapes,
        content = content
    )
}
