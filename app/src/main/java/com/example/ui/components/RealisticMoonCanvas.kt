package com.example.ui.components

import kotlin.random.Random
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.domain.MoonPhaseType
import com.example.ui.theme.LocalEnterpriseRgb
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// Precomputed unit-circle chord lookup table for the terminator path.
private const val TERMINATOR_STEPS = 44
private val UNIT_T = FloatArray(TERMINATOR_STEPS + 1) { i ->
    -1f + (2f * i / TERMINATOR_STEPS.toFloat())
}
private val UNIT_HALF_CHORD = FloatArray(TERMINATOR_STEPS + 1) { i ->
    val t = UNIT_T[i]
    sqrt((1f - t * t).coerceAtLeast(0f))
}
private val COORDINATE_RING_STROKE = Stroke(width = 1.3f)

// Deterministic illustrative regolith, not a georeferenced lunar surface map.
// Generate once; draw only on the large observatory sphere, clipped to the illuminated limb.
private data class RegolithMark(val x: Float, val y: Float, val radius: Float, val opacity: Float)
private val REGOLITH_MARKS = run {
    val random = Random(6192)
    List(180) {
        val angle = random.nextDouble() * 2.0 * PI
        val distance = sqrt(random.nextDouble()) * 0.91
        RegolithMark(
            x = (cos(angle) * distance).toFloat(),
            y = (sin(angle) * distance).toFloat(),
            radius = (0.005 + random.nextDouble() * 0.021).toFloat(),
            opacity = (0.035 + random.nextDouble() * 0.12).toFloat()
        )
    }
}

// Multiscale relief: normalized, deterministic, illustrative and independent of display size.
internal data class LunarReliefMark(
    val x: Float, val y: Float, val radius: Float, val compression: Float, val angleDegrees: Float
)

internal fun generateLunarRelief(): List<LunarReliefMark> {
    val random = Random(40219)
    return List(96) {
        val angle = random.nextDouble() * 2.0 * PI
        val radial = sqrt(random.nextDouble()) * 0.90
        val sizeFactor = random.nextDouble()
        LunarReliefMark(
            x = (cos(angle) * radial).toFloat(),
            y = (sin(angle) * radial).toFloat(),
            radius = (0.011 + 0.057 * sizeFactor * sizeFactor * sizeFactor).toFloat(),
            compression = sqrt(1.0 - radial * radial).toFloat().coerceAtLeast(0.38f),
            angleDegrees = Math.toDegrees(angle).toFloat()
        )
    }
}

private val LUNAR_RELIEF = generateLunarRelief()

private data class ProjectedRelief(
    val center: Offset, val boundsOrigin: Offset, val boundsSize: Size,
    val rotationDegrees: Float, val rimStroke: Stroke, val litArcStart: Float,
    val shadow: Color, val highlight: Color
)

// Precomputed 12-tick astrolabe ring angles (every 30 degrees)
private val ASTROLABE_COS = FloatArray(12) { i -> cos(i * PI / 6.0).toFloat() }
private val ASTROLABE_SIN = FloatArray(12) { i -> sin(i * PI / 6.0).toFloat() }

// Precomputed 6-ray Tycho ejecta angles
private val TYCHO_RAY_COS = FloatArray(6) { i -> cos((-0.75 + i * 0.30) * PI).toFloat() }
private val TYCHO_RAY_ABS_SIN = FloatArray(6) { i -> abs(sin((-0.75 + i * 0.30) * PI)).toFloat() }


/**
 * Returns the recommended 3D astronomical color palette for a given [MoonPhaseType] in the calendar.
 */
fun MoonPhaseType.recommendedCalendarLitColor(): Color = when (this) {
    MoonPhaseType.NEW_MOON -> Color(0xFF4DD0E1)
    MoonPhaseType.WAXING_CRESCENT -> Color(0xFFFFE082)
    MoonPhaseType.FIRST_QUARTER -> Color(0xFFFFD54F)
    MoonPhaseType.WAXING_GIBBOUS -> Color(0xFFFFCA28)
    MoonPhaseType.FULL_MOON -> Color(0xFFFFB300)
    MoonPhaseType.WANING_GIBBOUS -> Color(0xFF80DEEA)
    MoonPhaseType.LAST_QUARTER -> Color(0xFF4DD0E1)
    MoonPhaseType.WANING_CRESCENT -> Color(0xFF26C6DA)
}

/**
 * Renders a realistic 3D astronomical Moon disk using [drawWithCache] so all native Skia [Brush]
 * shaders, [Stroke] instances, and terminator [Path] geometry are cached across scroll and frame redraws
 * to reduce work during redraws.
 */
@Composable
fun RealisticMoonCanvas(
    phaseFraction: Double,
    modifier: Modifier = Modifier,
    isNorthernHemisphere: Boolean = true,
    showAmbientGlow: Boolean = true,
    litColor: Color = Color(0xFFF3E6C8),
    litHighlightColor: Color = Color(0xFFFFFFFF),
    shadowColor: Color = Color(0xFF0F1932),
    coronaSecondaryColor: Color = Color(0xFF80DEEA),
    compactRelief: Boolean = false,
    illuminationPercent: Double? = null,
    naturalDisk: Boolean = false,
    naturalTexture: ImageBitmap? = null
) {
    val opticalRingEnabled = naturalDisk && showAmbientGlow && LocalEnterpriseRgb.current
    val cachedLitPath = remember { Path() }
    val lighterShadowColor = remember(shadowColor) { shadowColor.lighter(0.16f) }
    val deepLitTone = remember(litColor) { litColor.darker(0.28f) }
    val rimColor = remember(litColor) { litColor.copy(alpha = 0.56f) }

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val minDim = size.minDimension
                if (minDim <= 0f) {
                    return@drawWithCache onDrawBehind {}
                }
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = if (showAmbientGlow) minDim * (if (naturalDisk) .39f else .37f) else minDim * .45f
                val isLargeObservatoryMoon = radius > 45f

                // Use the calculated selenocentric illuminated fraction when available.
                val illuminationRatio = lunarIlluminatedFraction(phaseFraction, illuminationPercent).toFloat()
                val limbSign = lunarLimbSign(phaseFraction, isNorthernHemisphere)
                val effectiveWaxing = limbSign > 0f
                val opticalBezel = if (opticalRingEnabled) Brush.sweepGradient(
                    colors = SapphireRgbStops.map { it.copy(alpha = .68f) }.let { it + it.first() },
                    center = center
                ) else null
                val opticalStroke = Stroke(width = (minDim * .009f).coerceAtLeast(1f))

                val glowBrush = if (showAmbientGlow) {
                    val glowAlpha = if (naturalDisk) .05f + .10f * illuminationRatio
                        else .20f + .32f * illuminationRatio
                    Brush.radialGradient(
                        colors = listOf(
                            litColor.copy(alpha = glowAlpha),
                            coronaSecondaryColor.copy(alpha = glowAlpha * 0.42f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius * 1.48f
                    )
                } else {
                    null
                }

                val darkSphereBrush = Brush.radialGradient(
                    colors = listOf(
                        lighterShadowColor,
                        shadowColor,
                        Color(0xFF060A17)
                    ),
                    center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                    radius = radius * 1.25f
                )

                val litSphereBrush = Brush.radialGradient(
                    colors = listOf(
                        litHighlightColor,
                        litColor,
                        deepLitTone
                    ),
                    center = if (naturalDisk) Offset(
                        center.x + radius * .34f * limbSign *
                            sqrt((1f - (2f * illuminationRatio - 1f) * (2f * illuminationRatio - 1f)).coerceAtLeast(0f)),
                        center.y
                    ) else Offset(center.x - radius * .22f, center.y - radius * .22f),
                    radius = radius * (if (naturalDisk) 1.40f else 1.22f)
                )

                val effectiveRimAlpha = if (illuminationRatio < 0.08f) 0.75f else 0.50f
                val rimBrush = Brush.sweepGradient(
                    colors = listOf(
                        rimColor.copy(alpha = effectiveRimAlpha),
                        coronaSecondaryColor.copy(alpha = effectiveRimAlpha * 0.7f),
                        rimColor.copy(alpha = effectiveRimAlpha)
                    ),
                    center = center
                )
                val rimStroke = Stroke(width = (minDim * if (naturalDisk) .007f else .026f).coerceAtLeast(.6f))

                populateIlluminatedMoonPath(
                    targetPath = cachedLitPath,
                    center = center,
                    radius = radius,
                    illuminationRatio = illuminationRatio,
                    limbSign = limbSign
                )

                val orientation = if (isNorthernHemisphere) 1f else -1f
                val lightDirection = if (effectiveWaxing) 0f else 180f
                val reliefContrast = .32f + .68f *
                    sqrt((1f - (2f * illuminationRatio - 1f) * (2f * illuminationRatio - 1f)).coerceAtLeast(0f))
                // Build projection and paint data only when the draw cache is invalidated.
                val projectedRelief = if (naturalTexture == null && isLargeObservatoryMoon && showAmbientGlow) {
                    LUNAR_RELIEF.map { mark ->
                        val point = Offset(center.x + mark.x * radius * orientation,
                            center.y + mark.y * radius * orientation)
                        val r = mark.radius * radius
                        val width = r * mark.compression
                        val angle = mark.angleDegrees + if (isNorthernHemisphere) 0f else 180f
                        ProjectedRelief(point, Offset(point.x - width, point.y - r),
                            Size(width * 2f, r * 2f), angle, Stroke((r * 0.24f).coerceAtLeast(0.65f)),
                            lightDirection - angle - 64f,
                            Color(0xFF302D2B).copy(alpha = 0.29f * reliefContrast),
                            litHighlightColor.copy(alpha = 0.44f * reliefContrast))
                    }
                } else emptyList()
                val ringColor = litColor.copy(alpha = 0.30f)
                val cardinalTickColor = litColor.copy(alpha = 0.65f)
                val minorTickColor = coronaSecondaryColor.copy(alpha = 0.40f)

                onDrawBehind {
                    // 1. Optional atmospheric starlight, lunar corona glow & telescope astrolabe bezel
                    if (glowBrush != null) {
                        drawCircle(
                            brush = glowBrush,
                            radius = radius * 1.48f,
                            center = center
                        )

                        val ringRadius = radius * 1.18f
                        if (opticalBezel != null) {
                            drawCircle(brush = opticalBezel, radius = radius * 1.23f,
                                center = center, style = opticalStroke)
                        }
                        drawCircle(
                            color = ringColor,
                            radius = ringRadius,
                            center = center,
                            style = COORDINATE_RING_STROKE
                        )

                        if (isLargeObservatoryMoon) {
                            for (i in 0 until 12) {
                                val isCardinal = i % 3 == 0
                                val innerR = if (isCardinal) ringRadius * 0.94f else ringRadius * 0.97f
                                val outerR = if (isCardinal) ringRadius * 1.06f else ringRadius * 1.03f
                                val cosA = ASTROLABE_COS[i]
                                val sinA = ASTROLABE_SIN[i]
                                drawLine(
                                    color = if (isCardinal) cardinalTickColor else minorTickColor,
                                    start = Offset(center.x + cosA * innerR, center.y + sinA * innerR),
                                    end = Offset(center.x + cosA * outerR, center.y + sinA * outerR),
                                    strokeWidth = if (isCardinal) 2.2f else 1.2f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }

                    // The map already contains the projected disk and phase shading.
                    if (naturalTexture != null) {
                        val diameter = (2f * radius).roundToInt().coerceAtLeast(1)
                        drawImage(naturalTexture,
                            dstOffset = IntOffset((center.x - radius).roundToInt(), (center.y - radius).roundToInt()),
                            dstSize = IntSize(diameter, diameter))
                    } else {
                    // 2. Base 3D dark lunar sphere (earthshine / night side)
                    drawCircle(
                        brush = darkSphereBrush,
                        radius = radius,
                        center = center
                    )

                    rotate(if (isNorthernHemisphere) 0f else 180f, center) {
                        drawLunarMaria(
                            center = center,
                            radius = radius,
                            alpha = 0.12f,
                            isIlluminatedSide = false,
                            litHighlightColor = litHighlightColor
                        )
                    }

                    // 3. Illuminated spherical portion clipped to prebuilt terminator Path
                    clipPath(cachedLitPath) {
                        drawCircle(
                            brush = litSphereBrush,
                            radius = radius,
                            center = center
                        )
                        rotate(if (isNorthernHemisphere) 0f else 180f, center) {
                            drawLunarMaria(
                                center = center,
                                radius = radius,
                                alpha = 0.24f,
                                isIlluminatedSide = true,
                                litHighlightColor = litHighlightColor
                            )
                        }
                        if (compactRelief) {
                            // Three scaled crater rims retain visible depth without dense regolith work.
                            draw3DCrater(Offset(center.x - radius * .21f * orientation, center.y + radius * .39f * orientation),
                                radius * .15f, litHighlightColor, .34f)
                            draw3DCrater(Offset(center.x + radius * .35f * orientation, center.y - radius * .22f * orientation),
                                radius * .12f, litHighlightColor, .32f)
                            draw3DCrater(Offset(center.x - radius * .39f * orientation, center.y - radius * .30f * orientation),
                                radius * .10f, litHighlightColor, .30f)
                        }
                        if (isLargeObservatoryMoon && showAmbientGlow) {
                            for (mark in REGOLITH_MARKS) {
                                val point = Offset(center.x + mark.x * radius * orientation,
                                    center.y + mark.y * radius * orientation)
                                val markRadius = mark.radius * radius
                                drawCircle(Color(0xFF38332E).copy(alpha = mark.opacity), markRadius, point)
                                drawCircle(litHighlightColor.copy(alpha = mark.opacity * .85f),
                                    markRadius * .68f, Offset(point.x + markRadius * .28f * (if (effectiveWaxing) 1f else -1f),
                                        point.y + markRadius * .30f))
                            }
                            for (crater in projectedRelief) {
                                rotate(crater.rotationDegrees, crater.center) {
                                    drawOval(color = crater.shadow, topLeft = crater.boundsOrigin, size = crater.boundsSize)
                                    drawArc(color = crater.highlight, startAngle = crater.litArcStart,
                                        sweepAngle = 128f, useCenter = false, topLeft = crater.boundsOrigin,
                                        size = crater.boundsSize, style = crater.rimStroke)
                                    drawArc(color = crater.shadow, startAngle = crater.litArcStart + 180f,
                                        sweepAngle = 128f, useCenter = false, topLeft = crater.boundsOrigin,
                                        size = crater.boundsSize, style = crater.rimStroke)
                                }
                            }
                        }
                    }

                    }

                    // The optical RGB bezel is outside the body; the natural disk
                    // has only a restrained neutral limb, not an artificial colored rim.
                    if (naturalDisk) {
                        drawCircle(color = litColor.copy(alpha = .22f), radius = radius,
                            center = center, style = rimStroke)
                    } else {
                        drawCircle(brush = rimBrush, radius = radius, center = center, style = rimStroke)
                    }
                }
            }
    )
}

/** Calendar-only tinted sphere with a compact relief budget and no size-reducing corona. */
@Composable
internal fun CalendarMoon3D(phaseType: MoonPhaseType, phaseFraction: Double,
    isNorthernHemisphere: Boolean, modifier: Modifier = Modifier,
    illuminationPercent: Double? = null) {
    val tint = phaseType.enterpriseCalendarColor()
    RealisticMoonCanvas(
        phaseFraction = phaseFraction,
        modifier = modifier,
        isNorthernHemisphere = isNorthernHemisphere,
        showAmbientGlow = false,
        litColor = tint,
        litHighlightColor = tint.lighter(.40f),
        coronaSecondaryColor = tint,
        compactRelief = true,
        illuminationPercent = illuminationPercent
    )
}

/** LROC-derived texture with procedural fallback; phase and lighting are simulated. */
@Composable
internal fun NaturalLunarDisk(phaseFraction: Double, illuminationPercent: Double,
    isNorthernHemisphere: Boolean, showInstrumentBezel: Boolean = true,
    modifier: Modifier = Modifier, texture: ImageBitmap? = null) {
    RealisticMoonCanvas(
        phaseFraction = phaseFraction, modifier = modifier,
        isNorthernHemisphere = isNorthernHemisphere,
        showAmbientGlow = showInstrumentBezel,
        litColor = Color(0xFFE6B64C),
        litHighlightColor = Color(0xFFFFE3A0),
        shadowColor = Color(0xFF13284F),
        coronaSecondaryColor = Color(0xFF7BA3E3),
        compactRelief = !showInstrumentBezel,
        illuminationPercent = illuminationPercent,
        naturalDisk = true,
        naturalTexture = texture
    )
}

private fun DrawScope.drawLunarMaria(
    center: Offset,
    radius: Float,
    alpha: Float,
    isIlluminatedSide: Boolean,
    litHighlightColor: Color
) {
    val mareColor = Color(0xFF4E4944).copy(alpha = alpha)
    drawCircle(
        color = mareColor,
        radius = radius * 0.28f,
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.18f)
    )
    drawCircle(
        color = mareColor,
        radius = radius * 0.22f,
        center = Offset(center.x + radius * 0.20f, center.y - radius * 0.12f)
    )
    drawCircle(
        color = mareColor,
        radius = radius * 0.19f,
        center = Offset(center.x + radius * 0.32f, center.y + radius * 0.08f)
    )
    drawCircle(
        color = mareColor,
        radius = radius * 0.11f,
        center = Offset(center.x + radius * 0.58f, center.y - radius * 0.16f)
    )
    drawCircle(
        color = mareColor,
        radius = radius * 0.20f,
        center = Offset(center.x - radius * 0.15f, center.y + radius * 0.32f)
    )

    if (radius > 28f && isIlluminatedSide) {
        val tychoCenter = Offset(center.x - radius * 0.06f, center.y + radius * 0.54f)
        val copernicusCenter = Offset(center.x - radius * 0.22f, center.y + radius * 0.05f)
        val platoCenter = Offset(center.x - radius * 0.14f, center.y - radius * 0.58f)

        if (radius > 45f) {
            val rayColor = litHighlightColor.copy(alpha = alpha * 0.75f)
            val rayLen = radius * 0.55f
            for (i in 0 until 6) {
                drawLine(
                    color = rayColor,
                    start = tychoCenter,
                    end = Offset(
                        tychoCenter.x + TYCHO_RAY_COS[i] * rayLen,
                        tychoCenter.y - TYCHO_RAY_ABS_SIN[i] * rayLen
                    ),
                    strokeWidth = 1.4f,
                    cap = StrokeCap.Round
                )
            }
        }

        draw3DCrater(tychoCenter, radius * 0.085f, litHighlightColor, alpha)
        draw3DCrater(copernicusCenter, radius * 0.095f, litHighlightColor, alpha)
        draw3DCrater(platoCenter, radius * 0.075f, litHighlightColor, alpha)
    }
}

private fun DrawScope.draw3DCrater(
    craterCenter: Offset,
    craterRadius: Float,
    highlightColor: Color,
    baseAlpha: Float
) {
    drawCircle(
        color = Color(0xFF2B2623).copy(alpha = baseAlpha * 1.1f),
        radius = craterRadius,
        center = Offset(craterCenter.x - craterRadius * 0.15f, craterCenter.y - craterRadius * 0.15f)
    )
    drawCircle(
        color = highlightColor.copy(alpha = (baseAlpha * 1.8f).coerceAtMost(0.65f)),
        radius = craterRadius * 0.92f,
        center = Offset(craterCenter.x + craterRadius * 0.12f, craterCenter.y + craterRadius * 0.12f),
        style = Stroke(width = (craterRadius * 0.28f).coerceAtLeast(1f))
    )
    drawCircle(
        color = highlightColor.copy(alpha = (baseAlpha * 1.9f).coerceAtMost(0.75f)),
        radius = craterRadius * 0.25f,
        center = craterCenter
    )
}

internal fun lunarIlluminatedFraction(phaseFraction: Double, illuminationPercent: Double?): Double {
    val measured = illuminationPercent?.takeIf { it.isFinite() }
    if (measured != null) return (measured / 100.0).coerceIn(0.0, 1.0)
    val p = normalizedLunarPhase(phaseFraction)
    return ((1.0 - cos(2.0 * PI * p)) / 2.0).coerceIn(0.0, 1.0)
}

private fun normalizedLunarPhase(phaseFraction: Double): Double {
    if (!phaseFraction.isFinite()) return 0.0
    val p = phaseFraction % 1.0
    return if (p < 0.0) p + 1.0 else p
}

/** Simplified hemisphere orientation, not a local parallactic or libration model. */
internal fun lunarLimbSign(phaseFraction: Double, isNorthernHemisphere: Boolean): Float {
    val waxing = normalizedLunarPhase(phaseFraction) <= .5
    return if (waxing == isNorthernHemisphere) 1f else -1f
}

private fun populateIlluminatedMoonPath(
    targetPath: Path,
    center: Offset,
    radius: Float,
    illuminationRatio: Float,
    limbSign: Float
) {
    targetPath.reset()
    val terminatorScale = (1f - 2f * illuminationRatio) * limbSign

    for (i in 0..TERMINATOR_STEPS) {
        val y = center.y + UNIT_T[i] * radius
        val halfChord = radius * UNIT_HALF_CHORD[i]
        val xLimb = center.x + halfChord * limbSign
        if (i == 0) {
            targetPath.moveTo(xLimb, y)
        } else {
            targetPath.lineTo(xLimb, y)
        }
    }

    for (i in TERMINATOR_STEPS downTo 0) {
        val y = center.y + UNIT_T[i] * radius
        val halfChord = radius * UNIT_HALF_CHORD[i]
        val xTerminator = center.x + halfChord * terminatorScale
        targetPath.lineTo(xTerminator, y)
    }

    targetPath.close()
}

private fun Color.lighter(factor: Float): Color {
    return Color(
        red = (red + (1f - red) * factor).coerceIn(0f, 1f),
        green = (green + (1f - green) * factor).coerceIn(0f, 1f),
        blue = (blue + (1f - blue) * factor).coerceIn(0f, 1f),
        alpha = alpha
    )
}

private fun Color.darker(factor: Float): Color {
    val scale = (1f - factor).coerceIn(0f, 1f)
    return Color(
        red = (red * scale).coerceIn(0f, 1f),
        green = (green * scale).coerceIn(0f, 1f),
        blue = (blue * scale).coerceIn(0f, 1f),
        alpha = alpha
    )
}
