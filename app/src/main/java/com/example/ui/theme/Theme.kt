package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.domain.AppearanceMode
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CalculatorDarkColorScheme = darkColorScheme(
    primary = LunarGold,
    onPrimary = OnLunarGold,
    primaryContainer = LunarGoldContainer,
    onPrimaryContainer = LunarGoldBright,
    secondary = CelestialCyan,
    onSecondary = OnCelestialCyan,
    secondaryContainer = CelestialCyanContainer,
    onSecondaryContainer = CelestialCyan,
    tertiary = AuroraMint,
    onTertiary = MidnightCosmos,
    background = AmoledPureBlack,
    onBackground = StarlightWhite,
    surface = DeepObservatory,
    onSurface = StarlightWhite,
    surfaceVariant = ElevatedAstrolabe,
    onSurfaceVariant = MoonstoneSilver,
    outline = MutedSlate,
    outlineVariant = SoftNebula,
    error = EclipseCoral
)

// Cosmic surfaces for the non-calculator modules. The calculator retains its exact legacy palette.
internal val CosmicDarkColorScheme = darkColorScheme(
    primary = EnterpriseCyan,
    onPrimary = Color(0xFF002333),
    primaryContainer = Color(0xFF103B50),
    onPrimaryContainer = Color(0xFFB5E9FF),
    secondary = EnterpriseViolet,
    onSecondary = Color(0xFF2D174F),
    secondaryContainer = Color(0xFF382A60),
    onSecondaryContainer = Color(0xFFE3D8FF),
    tertiary = EnterpriseGold,
    onTertiary = Color(0xFF382900),
    tertiaryContainer = Color(0xFF4D3B13),
    onTertiaryContainer = Color(0xFFFFE5A0),
    background = CosmicBackground,
    onBackground = EnterpriseText,
    surface = CosmicSurface,
    onSurface = EnterpriseText,
    surfaceVariant = CosmicElevated,
    onSurfaceVariant = EnterpriseMuted,
    outline = CosmicOutline,
    outlineVariant = CosmicBorder,
    error = Color(0xFFFFB4A9),
    onError = Color(0xFF690007),
    errorContainer = Color(0xFF7F2223),
    onErrorContainer = Color(0xFFFFDAD6)
)

internal val CosmicLightColorScheme = lightColorScheme(
    primary = Color(0xFF006087),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC5EBFF),
    onPrimaryContainer = Color(0xFF002D42),
    secondary = Color(0xFF6249A2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8DFFF),
    onSecondaryContainer = Color(0xFF302052),
    tertiary = Color(0xFF765A0F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE8AA),
    onTertiaryContainer = Color(0xFF382900),
    background = Color(0xFFF3F6FC),
    onBackground = Color(0xFF14213B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14213B),
    surfaceVariant = Color(0xFFE3EAF5),
    onSurfaceVariant = Color(0xFF40516D),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFFB1BED0),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

internal val LocalAppDarkTheme = staticCompositionLocalOf { true }
internal val LocalCalculatorTheme = staticCompositionLocalOf { false }
internal val LocalEnterpriseRgb = staticCompositionLocalOf { false }

internal fun enterpriseRgbEnabled(mode: AppearanceMode, dark: Boolean, sdk: Int): Boolean =
    dark && (mode != AppearanceMode.SYSTEM || sdk < 31)
internal val LocalAppAnimations = staticCompositionLocalOf { true }
internal val LocalAppHaptics = staticCompositionLocalOf { true }

// Reference panels use restrained corners, but the calculator keeps its original shapes.
private val ReferenceShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val SeleniaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ApplicationTheme(
    mode: AppearanceMode = AppearanceMode.DARK,
    animationsEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val dark = mode.isDark(isSystemInDarkTheme())
    val context = LocalContext.current
    // The explicit Light and Dark modes retain the enterprise brand palette.
    val scheme = when {
        mode == AppearanceMode.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> CosmicDarkColorScheme
        else -> CosmicLightColorScheme
    }
    CompositionLocalProvider(
        LocalAppDarkTheme provides dark,
        LocalEnterpriseRgb provides enterpriseRgbEnabled(mode, dark, Build.VERSION.SDK_INT),
        LocalAppAnimations provides animationsEnabled,
        LocalAppHaptics provides hapticsEnabled
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = EnterpriseTypography,
            shapes = ReferenceShapes,
            content = content
        )
    }
}

/** Do not alter the calculator key colors or its original Material color roles. */
@Composable
fun CalculatorTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppDarkTheme provides true, LocalCalculatorTheme provides true,
        LocalEnterpriseRgb provides false) {
        MaterialTheme(
            colorScheme = CalculatorDarkColorScheme,
            typography = Typography,
            shapes = SeleniaShapes,
            content = content
        )
    }
}
