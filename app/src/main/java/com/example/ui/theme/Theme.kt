package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorMixHighest = androidx.compose.ui.graphics.Color(0xFF451B15)

private val EsportsDarkColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = TextPrimary,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = TextPrimary,
    secondary = GoldAccent,
    onSecondary = ObsidianBg,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = GoldAccent,
    tertiary = CrimsonBright,
    onTertiary = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = MahoganySurface,
    onSurface = TextPrimary,
    surfaceVariant = EmberSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = MahoganySurface,
    surfaceContainer = EmberSurface,
    surfaceContainerHigh = EmberSurfaceHigh,
    surfaceContainerHighest = ColorMixHighest,
    outline = EmberBorder,
    outlineVariant = EmberBorderSubtle,
    error = CrimsonBright,
    onError = TextPrimary,
    errorContainer = CrimsonContainer,
    onErrorContainer = TextPrimary,
)

private val EsportsShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun SevenHTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = EsportsDarkColorScheme,
        typography = AppTypography,
        shapes = EsportsShapes,
        content = content,
    )
}
