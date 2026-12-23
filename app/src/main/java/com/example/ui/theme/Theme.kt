package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RelayLightColors = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = CobaltOnPrimary,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = CobaltOnContainer,
    secondary = MintSecondary,
    onSecondary = MintOnSecondary,
    secondaryContainer = MintContainer,
    onSecondaryContainer = MintOnContainer,
    tertiary = CoralTertiary,
    onTertiary = CoralOnTertiary,
    tertiaryContainer = CoralContainer,
    onTertiaryContainer = CoralOnContainer,
    background = PorcelainBg,
    onBackground = InkText,
    surface = WhiteSurface,
    onSurface = InkText,
    surfaceVariant = SurfaceLow,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = WhiteSurface,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceLow,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHighest,
    outline = HairlineBorder,
    outlineVariant = HairlineSubtle,
    error = DangerRed,
    onError = CobaltOnPrimary,
    errorContainer = DangerContainer,
    onErrorContainer = OnDangerContainer
)

private val RelayDarkColors = darkColorScheme(
    primary = CobaltDarkPrimary,
    onPrimary = CobaltDarkOnPrimary,
    primaryContainer = CobaltDarkContainer,
    onPrimaryContainer = CobaltDarkOnContainer,
    secondary = MintDarkSecondary,
    onSecondary = MintDarkOnSecondary,
    secondaryContainer = MintDarkContainer,
    onSecondaryContainer = MintDarkOnContainer,
    tertiary = CoralDarkTertiary,
    onTertiary = CoralDarkOnTertiary,
    tertiaryContainer = CoralDarkContainer,
    onTertiaryContainer = CoralDarkOnContainer,
    background = ObsidianBg,
    onBackground = MistText,
    surface = NavySurface,
    onSurface = MistText,
    surfaceVariant = NavySurfaceHigh,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = NavySurfaceLow,
    surfaceContainer = NavySurface,
    surfaceContainerHigh = NavySurfaceHigh,
    surfaceContainerHighest = NavySurfaceHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    error = DangerDark,
    onError = CobaltDarkOnPrimary,
    errorContainer = DangerDarkContainer,
    onErrorContainer = OnDangerDarkContainer
)

val RelayShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RelayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Intentionally use Relay's signature crisp porcelain/cobalt/mint/coral palette across all Android versions
    val colorScheme = if (darkTheme) RelayDarkColors else RelayLightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RelayTypography,
        shapes = RelayShapes,
        content = content
    )
}
