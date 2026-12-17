package com.sebastianstrus.chesshub.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val ColorScheme = darkColorScheme(
    primary = HubColors.Gold,
    onPrimary = HubColors.Background,
    primaryContainer = HubColors.GoldDark,
    onPrimaryContainer = HubColors.TextPrimary,
    secondary = HubColors.Gold,
    onSecondary = HubColors.Background,
    secondaryContainer = HubColors.Border,
    onSecondaryContainer = HubColors.TextPrimary,
    background = HubColors.Background,
    onBackground = HubColors.TextPrimary,
    surface = HubColors.Surface,
    onSurface = HubColors.TextPrimary,
    surfaceVariant = HubColors.SurfaceElevated,
    onSurfaceVariant = HubColors.TextSecondary,
    surfaceContainerLowest = HubColors.Background,
    surfaceContainerLow = HubColors.Surface,
    surfaceContainer = HubColors.SurfaceElevated,
    surfaceContainerHigh = HubColors.SurfaceElevated,
    surfaceContainerHighest = HubColors.Border,
    outline = HubColors.TextTertiary,
    outlineVariant = HubColors.Border,
    error = HubColors.Danger,
    onError = HubColors.TextPrimary,
)

private val Type = Typography(
    headlineSmall = HubType.sans(20, HubType.SemiBold),
    titleLarge = HubType.sans(20, HubType.SemiBold),
    titleMedium = HubType.sans(17, HubType.SemiBold),
    titleSmall = HubType.sans(15, HubType.SemiBold),
    bodyLarge = HubType.sans(16),
    bodyMedium = HubType.sans(14),
    bodySmall = HubType.sans(12),
    labelLarge = HubType.sans(15, HubType.SemiBold),
    labelMedium = HubType.sans(12, HubType.SemiBold),
    labelSmall = HubType.sans(11, HubType.SemiBold),
)

private val HubShapes = Shapes(
    small = RoundedCornerShape(Radius.sm),
    medium = RoundedCornerShape(Radius.md),
    large = RoundedCornerShape(Radius.lg),
    extraLarge = RoundedCornerShape(Radius.xxl),
)

@Composable
fun ChessHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ColorScheme, typography = Type, shapes = HubShapes) {
        CompositionLocalProvider(LocalContentColor provides HubColors.TextPrimary, content = content)
    }
}
