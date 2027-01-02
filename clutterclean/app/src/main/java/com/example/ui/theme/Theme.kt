package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ForestTeal,
    onPrimary = OnForestTeal,
    primaryContainer = MintMist,
    onPrimaryContainer = OnMintMist,
    secondary = TerracottaAmber,
    onSecondary = OnTerracottaAmber,
    secondaryContainer = PeachCream,
    onSecondaryContainer = OnPeachCream,
    tertiary = SlateIndigo,
    onTertiary = OnSlateIndigo,
    tertiaryContainer = SkySlate,
    onTertiaryContainer = OnSkySlate,
    background = LinenBackground,
    onBackground = CharcoalInk,
    surface = CrispSurface,
    onSurface = CharcoalInk,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = MutedPineInk,
    surfaceContainerLowest = CrispSurface,
    surfaceContainerLow = ColorTokens.surfaceLowLight,
    surfaceContainer = ColorTokens.surfaceMidLight,
    surfaceContainerHigh = SoftSurfaceVariant,
    outline = SageOutline,
    outlineVariant = SubtleOutlineVariant,
    error = WarmError,
    onError = OnForestTeal,
    errorContainer = WarmErrorContainer,
    onErrorContainer = OnWarmErrorContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkMintPrimary,
    onPrimary = OnDarkMintPrimary,
    primaryContainer = DarkForestContainer,
    onPrimaryContainer = OnDarkForestContainer,
    secondary = DarkAmberSecondary,
    onSecondary = OnDarkAmberSecondary,
    secondaryContainer = DarkAmberContainer,
    onSecondaryContainer = OnDarkAmberContainer,
    tertiary = DarkSlateTertiary,
    onTertiary = OnDarkSlateTertiary,
    tertiaryContainer = DarkSlateContainer,
    onTertiaryContainer = OnDarkSlateContainer,
    background = PineBackground,
    onBackground = PineInk,
    surface = PineSurface,
    onSurface = PineInk,
    surfaceVariant = PineSurfaceVariant,
    onSurfaceVariant = PineMutedInk,
    surfaceContainerLowest = PineBackground,
    surfaceContainerLow = PineSurface,
    surfaceContainer = ColorTokens.surfaceMidDark,
    surfaceContainerHigh = PineSurfaceVariant,
    outline = PineOutline,
    outlineVariant = PineOutlineVariant,
    error = DarkError,
    onError = OnDarkErrorContainer,
    errorContainer = DarkErrorContainer,
    onErrorContainer = OnDarkErrorContainer,
)

private object ColorTokens {
    val surfaceLowLight = androidx.compose.ui.graphics.Color(0xFFF2F5F3)
    val surfaceMidLight = androidx.compose.ui.graphics.Color(0xFFEDF1EF)
    val surfaceMidDark = androidx.compose.ui.graphics.Color(0xFF1D2825)
}

val TidyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TidySweepTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = TidyShapes,
        content = content,
    )
}
