package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAppAnimations
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalAppHaptics

internal enum class CalculatorKeyKind { NUMERIC, OPERATOR, SCIENTIFIC, EQUAL, DANGER, BACKSPACE }

@Immutable
internal data class CalculatorKeyMaterial(
    val top: Color,
    val middle: Color,
    val bottom: Color,
    val rim: Color,
    val bevel: Color,
    val text: Color
)

private fun material(top: Long, middle: Long, bottom: Long, rim: Long, bevel: Long, text: Long) =
    CalculatorKeyMaterial(Color(top), Color(middle), Color(bottom), Color(rim), Color(bevel), Color(text))

private val darkMaterials = mapOf(
    CalculatorKeyKind.NUMERIC to material(0xFF414141, 0xFF292929, 0xFF171717, 0xFF080808, 0xFF777777, 0xFFF5F3EC),
    CalculatorKeyKind.OPERATOR to material(0xFF2156CF, 0xFF1646C6, 0xFF102B79, 0xFF071745, 0xFF75B6FF, 0xFFFFFFFF),
    CalculatorKeyKind.SCIENTIFIC to material(0xFF50349B, 0xFF39237E, 0xFF24134F, 0xFF130B29, 0xFFAF95FF, 0xFFFFFFFF),
    CalculatorKeyKind.EQUAL to material(0xFFFFE39A, 0xFFFFCA54, 0xFFD99524, 0xFF6D440C, 0xFFFFF1BB, 0xFF201500),
    CalculatorKeyKind.DANGER to material(0xFFB92B42, 0xFF992039, 0xFF6D1428, 0xFF3A0914, 0xFFFF91A0, 0xFFFFFFFF),
    CalculatorKeyKind.BACKSPACE to material(0xFF294759, 0xFF19313D, 0xFF102029, 0xFF080F14, 0xFF71CFEA, 0xFFB9F1FF)
)

private val lightMaterials = mapOf(
    CalculatorKeyKind.NUMERIC to material(0xFFFFFCF6, 0xFFF4EBDD, 0xFFE2D3BC, 0xFFB6A48C, 0xFFFFFFFF, 0xFF171C26),
    CalculatorKeyKind.OPERATOR to darkMaterials.getValue(CalculatorKeyKind.OPERATOR),
    CalculatorKeyKind.SCIENTIFIC to material(0xFFECE4FF, 0xFFDCD1F5, 0xFFC9B9E9, 0xFF9E8BBB, 0xFFFFFFFF, 0xFF34205E),
    CalculatorKeyKind.EQUAL to darkMaterials.getValue(CalculatorKeyKind.EQUAL),
    CalculatorKeyKind.DANGER to darkMaterials.getValue(CalculatorKeyKind.DANGER),
    CalculatorKeyKind.BACKSPACE to material(0xFFE2F3F9, 0xFFD4E9F0, 0xFFB9D6E1, 0xFF88AEBE, 0xFFFFFFFF, 0xFF12374A)
)

internal fun calculatorKeyMaterial(kind: CalculatorKeyKind, dark: Boolean,
    finish: CalculatorFinish = CalculatorFinish.ORIGINAL): CalculatorKeyMaterial =
    if (kind == CalculatorKeyKind.NUMERIC && finish != CalculatorFinish.ORIGINAL)
        finishedNumericKey(finish, dark)
    else (if (dark) darkMaterials else lightMaterials).getValue(kind)

internal fun calculatorResultColors(dark: Boolean): List<Color> =
    if (dark) listOf(Color(0xFFFFD675), Color(0xFF8C601D))
    else listOf(Color(0xFF1646C6), Color(0xFF0F286E))

internal fun calculatorDisplayBorder(dark: Boolean): Brush =
    Brush.verticalGradient(if (dark) listOf(Color(0xFFE5C16B), Color(0xFF58451F), Color(0xFF2F2F2F))
    else listOf(Color(0xFF91A8ED), Color(0xFF1646C6), Color(0xFFC8B9A6)))

/** Pure presentation: interaction never changes the measured touch target or calculation callback. */
@Composable
internal fun PremiumCalculatorKey(
    kind: CalculatorKeyKind,
    modifier: Modifier = Modifier,
    tag: String,
    spokenLabel: String,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit
) {
    val dark = LocalAppDarkTheme.current
    val experience = LocalCalculatorExperience.current
    val animations = LocalAppAnimations.current && !experience.lite
    val haptics = LocalAppHaptics.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val material = calculatorKeyMaterial(kind, dark, experience.finish)
    val sound = LocalCalculatorSound.current
    val shape = remember { RoundedCornerShape(16.dp) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressDepth by animateFloatAsState(
        targetValue = if (animations && pressed) 1f else 0f,
        animationSpec = if (!animations) snap() else if (pressed) tween(65)
            else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumHigh),
        label = "calculator-key-press"
    )
    val face = remember(material) {
        Brush.verticalGradient(0f to material.top, .20f to material.top,
            .38f to material.middle, 1f to material.bottom)
    }
    val edge = remember(material) {
        Brush.verticalGradient(listOf(material.bevel, material.rim))
    }
    val height = if (kind == CalculatorKeyKind.SCIENTIFIC) 48.dp else 54.dp

    Surface(
        onClick = {
            if (haptics) performCalculatorHaptic(context, haptic, experience.haptics, kind)
            sound(kind)
            onClick()
        },
        interactionSource = interaction,
        shape = shape,
        color = material.rim,
        modifier = modifier.heightIn(min = height)
            .semantics { contentDescription = spokenLabel }.testTag(tag)
    ) {
        Box(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            Box(
                modifier = Modifier.fillMaxWidth().heightIn(min = height - 4.dp)
                    .graphicsLayer {
                        val depth = pressDepth.coerceIn(0f, 1f)
                        translationY = 3.dp.toPx() * depth
                        scaleX = 1f - .025f * depth
                        scaleY = 1f - .025f * depth
                    }
                    .clip(shape).background(face)
                    .drawWithCache {
                        val marks = if (!experience.lite && experience.finish != CalculatorFinish.ORIGINAL)
                            List(24) { i -> Offset(size.width * ((i * 37 % 97) / 97f),
                                size.height * ((i * 53 % 89) / 89f)) } else emptyList()
                        onDrawBehind {
                            for (mark in marks) drawCircle(Color.White.copy(alpha = .045f),
                                radius = .65.dp.toPx(), center = mark)
                        }
                    }
                    .border(1.dp, edge, shape),
                contentAlignment = Alignment.Center
            ) {
                content(material.text)
            }
        }
    }
}
