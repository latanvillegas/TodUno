package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EnterpriseCoral
import com.example.ui.theme.EnterpriseCyan
import com.example.ui.theme.EnterpriseEmerald
import com.example.ui.theme.EnterpriseViolet
import com.example.ui.theme.LocalCalculatorTheme
import com.example.ui.theme.LocalEnterpriseRgb

/** Static optical RGB color accents, restricted to the branded dark appearance. */
internal val SapphireRgbStops = listOf(EnterpriseCoral, EnterpriseViolet, EnterpriseCyan, EnterpriseEmerald)

@Composable
internal fun enterpriseRgbAccent(): Brush {
    val scheme = MaterialTheme.colorScheme
    val enabled = LocalEnterpriseRgb.current && !LocalCalculatorTheme.current
    return remember(enabled, scheme.primary, scheme.secondary) {
        Brush.horizontalGradient(if (enabled) SapphireRgbStops else listOf(scheme.primary, scheme.secondary))
    }
}

@Composable
internal fun enterpriseRgbBorder(highlighted: Boolean): BorderStroke {
    val scheme = MaterialTheme.colorScheme
    val enabled = highlighted && LocalEnterpriseRgb.current && !LocalCalculatorTheme.current
    return remember(enabled, scheme.outlineVariant) {
        if (enabled) BorderStroke(1.dp, Brush.linearGradient(
            SapphireRgbStops.map { it.copy(alpha = .65f) }))
        else BorderStroke(1.dp, scheme.outlineVariant)
    }
}

/** Decorative static side lights behind the instruments; no timers, animation or blur layers. */
@Composable
internal fun Modifier.enterpriseRgbHalo(): Modifier {
    if (!LocalEnterpriseRgb.current || LocalCalculatorTheme.current) return this
    return drawWithCache {
        val dimension = size.minDimension
        if (dimension <= 0f) return@drawWithCache onDrawBehind {}
        val radius = dimension * .56f
        val lights = listOf(
            Brush.radialGradient(listOf(EnterpriseCoral.copy(alpha = .12f), Color.Transparent),
                center = Offset(size.width * .13f, size.height * .34f), radius = radius),
            Brush.radialGradient(listOf(EnterpriseCyan.copy(alpha = .23f), Color.Transparent),
                center = Offset(size.width * .84f, size.height * .28f), radius = radius),
            Brush.radialGradient(listOf(EnterpriseEmerald.copy(alpha = .13f), Color.Transparent),
                center = Offset(size.width * .55f, size.height * .90f), radius = radius)
        )
        onDrawBehind { lights.forEach { brush -> drawRect(brush = brush) } }
    }
}
