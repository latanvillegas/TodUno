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

// Neutral OLED surfaces, shared by the instrument and calculator shells.
private val AmoledPanel = Color(0xFF080808)
private val AmoledRaised = Color(0xFF101010)
private val AmoledHighest = Color(0xFF181818)

internal val CalculatorDarkColorScheme = darkColorScheme(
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
    surface = AmoledPureBlack,
    onSurface = StarlightWhite,
    surfaceVariant = AmoledRaised,
    onSurfaceVariant = MoonstoneSilver,
    outline = CosmicOutline,
    outlineVariant = CosmicBorder,
    surfaceTint = AmoledPureBlack,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = AmoledPureBlack,
    surfaceContainer = AmoledPanel,
    surfaceContainerHigh = AmoledRaised,
    surfaceContainerHighest = AmoledHighest,
    error = EclipseCoral
)

// Dark-only action colors keep white labels readable; cyan remains the telemetry accent.
internal val CosmicActionCobalt = Color(0xFF1748DF)
internal val CosmicActionViolet = Color(0xFF4825C7)

// Shared Cosmic Almanac palette: warm ivory / cobalt and true black AMOLED.
internal val CosmicDarkColorScheme = darkColorScheme(
    primary = Color(0xFF6BD5FF),
    onPrimary = Color(0xFF002233),
    primaryContainer = Color(0xFF102B59),
    onPrimaryContainer = Color(0xFFE1ECFF),
    secondary = Color(0xFFC2AEFF),
    onSecondary = Color(0xFF24134B),
    secondaryContainer = Color(0xFF25305B),
    onSecondaryContainer = Color(0xFFE6ECFF),
    tertiary = Color(0xFFFFD166),
    onTertiary = Color(0xFF382900),
    tertiaryContainer = Color(0xFF4D3B13),
    onTertiaryContainer = Color(0xFFFFE5A0),
    background = AmoledPureBlack,
    onBackground = Color(0xFFF5F3EC),
    surface = AmoledPureBlack,
    onSurface = Color(0xFFF5F3EC),
    surfaceVariant = AmoledRaised,
    onSurfaceVariant = Color(0xFFC3CDD9),
    outline = CosmicOutline,
    outlineVariant = CosmicBorder,
    surfaceTint = AmoledPureBlack,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = AmoledPureBlack,
    surfaceContainer = AmoledPanel,
    surfaceContainerHigh = AmoledRaised,
    surfaceContainerHighest = AmoledHighest,
    error = Color(0xFFFFA5B5),
    onError = Color(0xFF690007),
    errorContainer = Color(0xFF7F2223),
    onErrorContainer = Color(0xFFFFDAD6)
)

internal val CosmicLightColorScheme = lightColorScheme(
    primary = Color(0xFF1646C6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FF),
    onPrimaryContainer = Color(0xFF142D69),
    secondary = Color(0xFF5331A8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE1E8FA),
    onSecondaryContainer = Color(0xFF20345E),
    tertiary = Color(0xFF79510C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE8AA),
    onTertiaryContainer = Color(0xFF382900),
    background = Color(0xFFF8F2E6),
    onBackground = Color(0xFF171C26),
    surface = Color(0xFFFFFAF2),
    onSurface = Color(0xFF171C26),
    surfaceVariant = Color(0xFFEFE3D0),
    onSurfaceVariant = Color(0xFF4A463F),
    outline = Color(0xFF827667),
    outlineVariant = Color(0xFFD6C8B5),
    surfaceTint = Color(0xFF1646C6),
    surfaceContainerLowest = Color(0xFFFFFCF7),
    surfaceContainerLow = Color(0xFFFFFAF2),
    surfaceContainer = Color(0xFFF8F2E6),
    surfaceContainerHigh = Color(0xFFF2E8D8),
    surfaceContainerHighest = Color(0xFFEFE3D0),
    error = Color(0xFF9D1532),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

internal val InstrumentDarkColorScheme = CosmicDarkColorScheme
internal val InstrumentLightColorScheme = CosmicLightColorScheme

internal val LocalInstrumentDepth = staticCompositionLocalOf { false }
internal val LocalAppDarkTheme = staticCompositionLocalOf { true }
internal val LocalCalculatorTheme = staticCompositionLocalOf { false }
internal val LocalEnterpriseRgb = staticCompositionLocalOf { false }

@Suppress("UNUSED_PARAMETER")
internal fun enterpriseRgbEnabled(mode: AppearanceMode, dark: Boolean, sdk: Int): Boolean = false
internal val LocalAppAnimations = staticCompositionLocalOf { true }
internal val LocalAppHaptics = staticCompositionLocalOf { true }

// Reference panels use restrained corners, but the calculator keeps its original shapes.
private val ReferenceShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(12.dp)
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
    mode: AppearanceMode = AppearanceMode.SYSTEM,
    animationsEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val dark = mode.isDark(isSystemInDarkTheme())
    // Automatic follows system brightness without dynamic wallpaper colors.
    val scheme = if (dark) CosmicDarkColorScheme else CosmicLightColorScheme
    CompositionLocalProvider(
        LocalAppDarkTheme provides dark,
        LocalEnterpriseRgb provides false,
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

private val InstrumentShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

/** Keep the same composition boundary across destination changes. */
@Composable
internal fun InstrumentTheme(enabled: Boolean = true, content: @Composable () -> Unit) {
    val active = enabled && !LocalCalculatorTheme.current
    val scheme = if (!active) MaterialTheme.colorScheme
        else if (LocalAppDarkTheme.current) InstrumentDarkColorScheme else InstrumentLightColorScheme
    val shapes = if (active) InstrumentShapes else MaterialTheme.shapes
    CompositionLocalProvider(LocalInstrumentDepth provides active) {
        MaterialTheme(colorScheme = scheme, shapes = shapes, content = content)
    }
}

/** Calculator key brushes are independent of the application brightness. */
@Composable
fun CalculatorTheme(content: @Composable () -> Unit) {
    val dark = LocalAppDarkTheme.current
    CompositionLocalProvider(LocalCalculatorTheme provides true,
        LocalInstrumentDepth provides false, LocalEnterpriseRgb provides false) {
        MaterialTheme(
            colorScheme = if (dark) CalculatorDarkColorScheme else CosmicLightColorScheme,
            typography = Typography,
            shapes = SeleniaShapes,
            content = content
        )
    }
}
