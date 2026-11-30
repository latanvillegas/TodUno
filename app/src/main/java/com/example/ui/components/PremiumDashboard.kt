package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Use the actual content width, not device category or orientation. */
internal fun dashboardColumnCount(widthDp: Float, fontScale: Float, allowTwoPane: Boolean = true): Int =
    if (allowTwoPane && widthDp >= 900f && fontScale <= 1.15f) 2 else 1

@Composable
internal fun PremiumDashboard(
    modifier: Modifier = Modifier,
    tag: String? = null,
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 12.dp,
    spacing: Dp = 16.dp,
    allowTwoPane: Boolean = true,
    content: LazyGridScope.() -> Unit
) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val columns = dashboardColumnCount(maxWidth.value, LocalDensity.current.fontScale, allowTwoPane)
        val width = if (columns == 2) 1320.dp else 720.dp
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.widthIn(max = width).fillMaxSize()
                .then(if (tag != null) Modifier.testTag(tag) else Modifier),
            contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalArrangement = Arrangement.spacedBy(spacing),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            content = content
        )
    }
}

internal fun LazyGridScope.fullWidthItem(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

/** Static orbital accents are decorative, not astronomical position data. */
@Composable
internal fun PremiumSectionHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    Box(modifier.fillMaxWidth().clip(shape)
        .background(Brush.horizontalGradient(listOf(colors.surface, colors.background)))
        .border(1.dp, colors.outlineVariant, shape)) {
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(size.width * .91f, size.height * .18f)
            val radius = size.height * .72f
            drawCircle(colors.secondary.copy(alpha = .09f), radius, center)
            drawCircle(colors.secondary.copy(alpha = .20f), radius, center, style = Stroke(1.dp.toPx()))
            drawCircle(colors.primary.copy(alpha = .18f), radius * .73f, center, style = Stroke(1.dp.toPx()))
            drawCircle(colors.primary.copy(alpha = .72f), 2.dp.toPx(), Offset(center.x - radius, center.y))
            drawCircle(colors.secondary.copy(alpha = .58f), 1.5.dp.toPx(), Offset(size.width * .76f, size.height * .26f))
        }
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold,
                color = colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun AdaptiveHeroPair(first: @Composable () -> Unit, second: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 680.dp && LocalDensity.current.fontScale <= 1.15f) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(.42f), horizontalAlignment = Alignment.CenterHorizontally) { first() }
                Column(Modifier.weight(.58f), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)) { second() }
            }
        } else {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                first()
                second()
            }
        }
    }
}
