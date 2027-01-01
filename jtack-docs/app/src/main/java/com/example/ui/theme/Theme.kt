package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class TechDocsExtendedColors(
    val hairline: Color,
    val inlineCodeBg: Color,
    val inlineCodeText: Color,
    val codeSurface: Color,
    val codeHeader: Color,
    val codeBorder: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val mutedSurface: Color,
)

private val LightExtendedColors = TechDocsExtendedColors(
    hairline = BorderLight,
    inlineCodeBg = SurfaceMutedLight,
    inlineCodeText = CobaltDeep,
    codeSurface = CodeBackground,
    codeHeader = CodeHeaderBackground,
    codeBorder = CodeBorder,
    success = EmeraldAccent,
    successContainer = EmeraldContainerLight,
    warning = AmberAccent,
    warningContainer = AmberContainerLight,
    info = BlueprintBlue,
    infoContainer = SkyTint,
    danger = RoseError,
    dangerContainer = RoseContainerLight,
    mutedSurface = SurfaceMutedLight,
)

private val DarkExtendedColors = TechDocsExtendedColors(
    hairline = BorderDark,
    inlineCodeBg = Color(0xFF1E293B),
    inlineCodeText = BlueprintBlueBright,
    codeSurface = Color(0xFF131C2E),
    codeHeader = Color(0xFF1A253B),
    codeBorder = Color(0xFF334155),
    success = EmeraldBright,
    successContainer = EmeraldContainerDark,
    warning = Color(0xFFFBBF24),
    warningContainer = AmberContainerDark,
    info = BlueprintBlueBright,
    infoContainer = SkyTintDark,
    danger = RoseErrorBright,
    dangerContainer = RoseContainerDark,
    mutedSurface = SurfaceMutedDark,
)

val LocalTechDocsColors = staticCompositionLocalOf { LightExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = BlueprintBlueBright,
    onPrimary = InkNavy,
    primaryContainer = SkyTintDark,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = IndigoBright,
    onSecondary = InkNavy,
    secondaryContainer = Color(0xFF1E1B4B),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = Color(0xFFFBBF24),
    onTertiary = InkNavy,
    background = PaperDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceCardDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceMutedDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = BorderDark,
    outlineVariant = Color(0xFF1C2536),
    error = RoseErrorBright,
    onError = InkNavy,
    errorContainer = RoseContainerDark,
    onErrorContainer = Color(0xFFFECACA),
)

private val LightColorScheme = lightColorScheme(
    primary = BlueprintBlue,
    onPrimary = Color.White,
    primaryContainer = SkyTint,
    onPrimaryContainer = CobaltDeep,
    secondary = IndigoAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEEF2FF),
    onSecondaryContainer = Color(0xFF312E81),
    tertiary = AmberAccent,
    onTertiary = Color.White,
    background = PaperLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceCardLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceMutedLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = BorderLight,
    outlineVariant = Color(0xFFE8EEF5),
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseContainerLight,
    onErrorContainer = Color(0xFF7F1D1D),
)

private val TechDocsShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun TechDocsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalTechDocsColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TechDocsTypography,
            shapes = TechDocsShapes,
            content = content,
        )
    }
}

object TechDocsThemeTokens {
    val extended: TechDocsExtendedColors
        @Composable get() = LocalTechDocsColors.current
}
