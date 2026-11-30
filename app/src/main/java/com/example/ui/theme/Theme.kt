package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
private val CosmicDarkColorScheme = darkColorScheme(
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
    background = CosmicBackground,
    onBackground = StarlightWhite,
    surface = CosmicSurface,
    onSurface = StarlightWhite,
    surfaceVariant = CosmicElevated,
    onSurfaceVariant = MoonstoneSilver,
    outline = CosmicOutline,
    outlineVariant = CosmicBorder,
    error = EclipseCoral
)

private val CosmicLightColorScheme = lightColorScheme(
    primary = Color(0xFF795400),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE7A6),
    onPrimaryContainer = Color(0xFF352400),
    secondary = Color(0xFF00617D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC0EAF8),
    onSecondaryContainer = Color(0xFF00384B),
    tertiary = Color(0xFF15684F),
    onTertiary = Color.White,
    background = Color(0xFFF3F6FC),
    onBackground = Color(0xFF14213B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14213B),
    surfaceVariant = Color(0xFFE3EAF5),
    onSurfaceVariant = Color(0xFF40516D),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFFB1BED0),
    error = Color(0xFFB3261E),
    onError = Color.White
)

internal val LocalAppDarkTheme = staticCompositionLocalOf { true }
internal val LocalAppAnimations = staticCompositionLocalOf { true }
internal val LocalAppHaptics = staticCompositionLocalOf { true }

// Reference panels use restrained corners, but the calculator keeps its original shapes.
private val ReferenceShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(18.dp)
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
    CompositionLocalProvider(
        LocalAppDarkTheme provides dark,
        LocalAppAnimations provides animationsEnabled,
        LocalAppHaptics provides hapticsEnabled
    ) {
        MaterialTheme(
            colorScheme = if (dark) CosmicDarkColorScheme else CosmicLightColorScheme,
            typography = Typography,
            shapes = ReferenceShapes,
            content = content
        )
    }
}

/** Do not alter the calculator key colors or its original Material color roles. */
@Composable
fun CalculatorTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppDarkTheme provides true) {
        MaterialTheme(
            colorScheme = CalculatorDarkColorScheme,
            typography = Typography,
            shapes = SeleniaShapes,
            content = content
        )
    }
}
