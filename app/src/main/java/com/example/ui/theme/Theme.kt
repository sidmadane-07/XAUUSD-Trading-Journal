package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GoldTerminalColorScheme = darkColorScheme(
    primary = MetallicGold,
    onPrimary = ObsidianBlack,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = BrightGold,
    secondary = ProfitEmerald,
    onSecondary = ObsidianBlack,
    secondaryContainer = ProfitEmeraldBg,
    onSecondaryContainer = ProfitEmeraldBright,
    tertiary = BrightGold,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = IvoryText,
    surface = DeepNavyBg,
    onSurface = IvoryText,
    surfaceVariant = NavySurface,
    onSurfaceVariant = SlateMutedText,
    surfaceContainerLow = DeepNavyBg,
    surfaceContainer = NavySurface,
    surfaceContainerHigh = NavySurfaceElevated,
    outline = GlassNavyBorder,
    outlineVariant = DividerNavy,
    error = LossCrimson,
    onError = IvoryText,
    errorContainer = LossCrimsonBg,
    onErrorContainer = LossCrimsonBright
)

val GoldTerminalShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GoldJournalProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GoldTerminalColorScheme,
        typography = AppTypography,
        shapes = GoldTerminalShapes,
        content = content
    )
}
