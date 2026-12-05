package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalAppAnimations
import androidx.compose.ui.graphics.graphicsLayer

private const val MAX_RESULT_SP = 48f
private const val MIN_RESULT_SP = 28f
internal const val EXTRUSION_STEPS = 6

@Immutable
internal data class CosmicNumeralMaterial(
    val face: List<Color>,
    val bodyNear: Color,
    val bodyFar: Color,
    val rim: Color,
    val shadow: Color
)

private val gold = CosmicNumeralMaterial(
    listOf(Color(0xFFFFF0BB), Color(0xFFDDA73E), Color(0xFFFFE7A2), Color(0xFFC48B30)),
    Color(0xFF9B691E), Color(0xFF50300B), Color(0xFFFFF2C7), Color(0xFF7B4D0A)
)
private val cobalt = CosmicNumeralMaterial(
    listOf(Color(0xFF1646C6), Color(0xFF102E95), Color(0xFF2451C3), Color(0xFF10266F)),
    Color(0xFF213E95), Color(0xFF0B1B50), Color(0xFF7999E5), Color(0xFF192749)
)

internal fun cosmicNumeralMaterial(dark: Boolean,
    finish: CalculatorFinish = CalculatorFinish.ORIGINAL): CosmicNumeralMaterial =
    if (finish == CalculatorFinish.ORIGINAL) { if (dark) gold else cobalt }
    else finishedNumeral(finish, dark)

/** Fit to the available viewport without shrinking below the accessible minimum.
 *  Remaining overflow is scrollable; the numeric representation is never shortened. */
internal fun fittedResultFontSp(availablePx: Float, naturalWidthPx: Float): Float {
    if (!availablePx.isFinite() || !naturalWidthPx.isFinite() || naturalWidthPx <= 0f) return MAX_RESULT_SP
    return (MAX_RESULT_SP * availablePx.coerceAtLeast(0f) / naturalWidthPx)
        .coerceIn(MIN_RESULT_SP, MAX_RESULT_SP)
}

/** Original 2.5D renderer. Uses the existing result string, not the evaluator.
 *  One fitted layout is reused for every paint pass. Motion is finite and optional. */
@OptIn(ExperimentalTextApi::class)
@Composable
internal fun CosmicExtrudedNumber(
    value: String,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    confirmation: Long = 0L
) {
    val dark = LocalAppDarkTheme.current
    val experience = LocalCalculatorExperience.current
    val material = cosmicNumeralMaterial(dark, experience.finish)
    val animations = LocalAppAnimations.current && !experience.lite
    val tilt = rememberCosmicTilt(experience.tilt && animations)
    val event = ResultMotionEvent(value, confirmation)
    var previousEvent by remember { mutableStateOf(event) }
    var motionKind by remember { mutableStateOf(ResultMotionKind.UPDATE) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(event, animations) {
        val nextMotion = resultMotionFor(previousEvent, event, animations)
        previousEvent = event
        if (nextMotion == null) {
            progress.snapTo(1f)
        } else {
            motionKind = nextMotion
            progress.snapTo(0f)
            progress.animateTo(1f, tween(nextMotion.durationMs, easing = LinearEasing))
        }
    }
    val isError = value == "Error"
    val error = MaterialTheme.colorScheme.error
    val style = MaterialTheme.typography.displayLarge.copy(
        fontSize = MAX_RESULT_SP.sp,
        lineHeight = (MAX_RESULT_SP * 1.18f).sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
        textDirection = TextDirection.Ltr
    )
    val display = remember(value) { AnnotatedString("= $value") }
    val measurer = rememberTextMeasurer(cacheSize = 4)
    val density = LocalDensity.current

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val availablePx = with(density) { maxWidth.toPx() - 12.dp.toPx() }
        val natural = measurer.measure(
            text = display, style = style, softWrap = false, maxLines = 1
        )
        val fontSp = fittedResultFontSp(availablePx, natural.size.width.toFloat())
        val layout = if (fontSp == MAX_RESULT_SP) natural else measurer.measure(
            text = display,
            style = style.copy(fontSize = fontSp.sp, lineHeight = (fontSp * 1.18f).sp),
            softWrap = false, maxLines = 1
        )
        val width = with(density) { layout.size.width.toDp() } + 12.dp
        val height = with(density) { layout.size.height.toDp() } + 12.dp
        val canExpand = width + 8.dp <= maxWidth

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(
                Modifier.size(width, maxOf(height, 48.dp))
                    .clickable(enabled = !isError && value.isNotBlank(), role = Role.Button, onClick = onCopy)
                    .semantics { text = display }
                    .testTag("calc_result_display")
                    .graphicsLayer {
                        val frame = if (animations) resultMotionFrame(motionKind, progress.value)
                            else ResultMotionFrame()
                        val factor = if (canExpand) frame.scale else frame.scale.coerceAtMost(1f)
                        scaleX = factor
                        scaleY = factor
                        translationX = frame.xDp.dp.toPx()
                        translationY = frame.yDp.dp.toPx()
                        rotationX = tilt.value.y * 5f + frame.rotationX
                        rotationY = tilt.value.x * 5f
                    }
                    .drawWithCache {
                        val origin = Offset(3.dp.toPx(), (size.height - layout.size.height) / 2f - 2.dp.toPx())
                        val depth = 4.dp.toPx()
                        val sideX = depth * .48f
                        val brush = Brush.verticalGradient(
                            0f to material.face[0],
                            .42f to material.face[1],
                            .60f to material.face[2],
                            1f to material.face[3],
                            startY = layout.getLineTop(0),
                            endY = layout.getLineBottom(0)
                        )
                        val leftLight = Brush.verticalGradient(
                            0f to material.face[2], .34f to material.face[0],
                            .60f to material.face[1], 1f to material.face[3],
                            startY = layout.getLineTop(0), endY = layout.getLineBottom(0))
                        val rightLight = Brush.verticalGradient(
                            0f to material.face[1], .45f to material.face[2],
                            .67f to material.face[0], 1f to material.face[3],
                            startY = layout.getLineTop(0), endY = layout.getLineBottom(0))
                        val sideColors = List(EXTRUSION_STEPS) { index ->
                            lerp(material.bodyNear, material.bodyFar, (index + 1f) / EXTRUSION_STEPS)
                        }
                        val shadow = Shadow(
                            color = material.shadow.copy(alpha = if (dark) .48f else .24f),
                            offset = Offset(sideX, depth),
                            blurRadius = 2.dp.toPx()
                        )
                        onDrawBehind {
                            if (isError) {
                                drawText(layout, color = error, topLeft = origin)
                            } else if (experience.lite) {
                                drawText(layout, color = material.face[0], topLeft = origin)
                            } else {
                                // Directional shadow, solid extruded side, bright rim,
                                // metallic front face and specular gradient band.
                                drawText(layout, color = material.bodyFar, topLeft = origin, shadow = shadow)
                                val extrusion = if (animations) resultMotionFrame(motionKind, progress.value).depthFactor else 1f
                                for (step in EXTRUSION_STEPS downTo 1) {
                                    val fraction = step.toFloat() / EXTRUSION_STEPS
                                    drawText(layout, color = sideColors[step - 1],
                                        topLeft = origin + Offset(sideX * fraction * extrusion, depth * fraction * extrusion))
                                }
                                drawText(layout, color = material.rim,
                                    topLeft = origin - Offset(.6.dp.toPx(), .6.dp.toPx()))
                                val light = tilt.value.x
                                drawText(layout, brush = when {
                                    light < -.18f -> leftLight
                                    light > .18f -> rightLight
                                    else -> brush
                                }, topLeft = origin)
                            }
                        }
                    }
            ) { /* drawing is cached by the modifier */ }
        }
    }
}
