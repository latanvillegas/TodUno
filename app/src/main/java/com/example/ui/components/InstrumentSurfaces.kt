package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAppDarkTheme

/** Bounded, static optical depth. No texture, blur or animation. */
internal fun instrumentSurfaceStops(base: Color, accent: Color, dark: Boolean, emphasized: Boolean): List<Color> {
    val strength = if (dark) { if (emphasized) .045f else .025f }
        else { if (emphasized) .035f else .015f }
    // Neutral depth prevents a blue wash over the black AMOLED canvas.
    return listOf(lerp(base, if (dark) Color.White else accent, strength), base,
        if (dark) lerp(base, Color.Black, .22f) else lerp(base, Color(0xFFE8D8C0), .18f))
}

@Composable
internal fun instrumentSurfaceBrush(
    base: Color = MaterialTheme.colorScheme.surface,
    accent: Color = MaterialTheme.colorScheme.primary,
    emphasized: Boolean = false
): Brush {
    val dark = LocalAppDarkTheme.current
    return remember(base, accent, dark, emphasized) {
        Brush.verticalGradient(instrumentSurfaceStops(base, accent, dark, emphasized))
    }
}

@Composable
internal fun instrumentSurfaceBorder(
    accent: Color = MaterialTheme.colorScheme.primary,
    emphasized: Boolean = false
): BorderStroke {
    val dark = LocalAppDarkTheme.current
    val outline = MaterialTheme.colorScheme.outlineVariant
    return remember(dark, outline, accent, emphasized) {
        BorderStroke(if (emphasized) 1.25.dp else 1.dp, Brush.verticalGradient(listOf(
            if (emphasized) accent.copy(alpha = if (dark) .88f else .72f)
            else if (dark) Color(0xFF34404B) else Color(0xFFFFFCF7),
            if (dark) outline.copy(alpha = .85f) else Color(0xFFD6C8B5)
        )))
    }
}
