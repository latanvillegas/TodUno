package com.example.ui.components

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.SeleniaUiState
import java.util.Locale
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalCalculatorTheme
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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

/** Seven 48 dp touch targets plus six 4 dp gaps; scale for larger phase labels. */
internal fun calendarGridMinWidth(fontScale: Float): Float =
    7f * maxOf(48f, 32f * fontScale) + 6f * 4f

/** A 3:2 panel split fits portrait tablets without shrinking calendar cells. */
internal fun referencePanelCount(widthDp: Float, fontScale: Float): Int =
    if (widthDp >= 680f && fontScale <= 1.15f) 5 else 1

@Composable
internal fun PremiumDashboard(
    modifier: Modifier = Modifier,
    tag: String? = null,
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 12.dp,
    spacing: Dp = 16.dp,
    allowTwoPane: Boolean = true,
    referencePanels: Boolean = false,
    content: LazyGridScope.() -> Unit
) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val fontScale = LocalDensity.current.fontScale
        val columns = if (referencePanels && allowTwoPane) referencePanelCount(maxWidth.value, fontScale)
            else dashboardColumnCount(maxWidth.value, fontScale, allowTwoPane)
        val width = if (columns > 1) 1440.dp else 760.dp
        val densePanels = referencePanels && columns == 5 && maxWidth < 840.dp
        val panelPadding = if (densePanels) minOf(horizontalPadding, 8.dp) else horizontalPadding
        val panelGap = if (densePanels) minOf(spacing, 8.dp) else spacing
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.widthIn(max = width).fillMaxSize()
                .then(if (tag != null) Modifier.testTag(tag) else Modifier),
            contentPadding = PaddingValues(horizontal = panelPadding, vertical = verticalPadding),
            verticalArrangement = Arrangement.spacedBy(panelGap),
            horizontalArrangement = Arrangement.spacedBy(panelGap),
            content = content
        )
    }
}

internal fun LazyGridScope.fullWidthItem(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

internal fun LazyGridScope.mainPanelItem(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(if (maxLineSpan == 5) 3 else maxLineSpan) }) { content() }
}

internal fun LazyGridScope.sidePanelItem(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(if (maxLineSpan == 5) 2 else maxLineSpan) }) { content() }
}

internal fun LazyGridScope.focusableSidePanelItem(key: String, focused: Boolean, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(if (!focused && maxLineSpan == 5) 2 else maxLineSpan) }) { content() }
}

internal fun LazyGridScope.focusableMainPanelItem(key: String, focused: Boolean, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(if (!focused && maxLineSpan == 5) 3 else maxLineSpan) }) { content() }
}

/** Artwork is cropped from the owner-supplied mockup; never used as data. */
@Composable
internal fun PremiumSectionHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val dark = LocalAppDarkTheme.current
    val shape = MaterialTheme.shapes.large
    val calculator = LocalCalculatorTheme.current
    val frame = enterpriseRgbBorder(!calculator)
    val accent = enterpriseRgbAccent()
    BoxWithConstraints(
        modifier.fillMaxWidth().heightIn(min = if (calculator) 124.dp else 132.dp)
            .shadow(if (calculator) 0.dp else 3.dp, shape).clip(shape)
            .background(colors.surface).border(frame, shape)
    ) {
        val wide = maxWidth >= 600.dp && LocalDensity.current.fontScale <= 1.15f
        Image(
            painter = painterResource(R.drawable.cosmic_reference_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxWidth(if (wide) .52f else 1f)
                .height(if (wide) 156.dp else 140.dp)
        )
        Box(Modifier.matchParentSize().background(
            if (dark) Brush.horizontalGradient(listOf(
                colors.background, colors.background.copy(alpha = if (wide) .86f else .96f),
                colors.background.copy(alpha = if (wide) .10f else .76f)
            )) else Brush.horizontalGradient(listOf(colors.surface, colors.surface.copy(alpha = .97f),
                colors.surface.copy(alpha = if (wide) .50f else .90f)))
        ))
        Column(
            Modifier.fillMaxWidth(if (wide) .64f else 1f).padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!calculator) Box(Modifier.size(34.dp, 4.dp).clip(MaterialTheme.shapes.small)
                .background(accent))
            Text(title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold,
                color = colors.onSurface, modifier = Modifier.semantics { heading() })
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun CosmicReferenceCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    colors: CardColors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    rgbHighlight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val calculator = LocalCalculatorTheme.current
    val dark = LocalAppDarkTheme.current
    Card(modifier = modifier, shape = shape, colors = colors,
        elevation = CardDefaults.cardElevation(defaultElevation = if (calculator) 0.dp else 2.dp),
        border = enterpriseRgbBorder(rgbHighlight)) {
        Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(
            if (calculator) listOf(scheme.surfaceVariant.copy(alpha = .35f), Color.Transparent)
            else listOf(scheme.surfaceVariant.copy(alpha = if (dark) .72f else .38f),
                scheme.surfaceVariant.copy(alpha = .12f), Color.Transparent)
        )), content = content)
    }
}

@Composable
internal fun AdaptiveHeroPair(first: @Composable () -> Unit, second: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 520.dp && LocalDensity.current.fontScale <= 1.15f) {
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

/** Progress is derived from the selected date, not the reference image. */
@Composable
internal fun ReferenceCycleGauge(state: SeleniaUiState, modifier: Modifier = Modifier) {
    val fraction = state.selectedDayLunarInfo.phaseFraction.toFloat().coerceIn(0f, 1f)
    val colors = MaterialTheme.colorScheme
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(144.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxSize(),
                color = colors.primary, trackColor = colors.secondaryContainer, strokeWidth = 9.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("%.1f d".format(Locale.US, state.selectedDayLunarInfo.lunarAgeDays),
                    style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
                Text("%.1f%%".format(Locale.US, fraction * 100f),
                    style = MaterialTheme.typography.titleMedium, color = colors.primary)
                Text(stringResource(R.string.reference_cycle_label), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReferenceTabs(labels: List<String>, selected: Int, tag: String, onSelect: (Int) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        labels.forEachIndexed { index, label ->
            FilterChip(selected = selected == index, onClick = { onSelect(index) },
                label = { Text(label) },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = if (LocalCalculatorTheme.current)
                        MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = if (LocalCalculatorTheme.current)
                        MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer),
                modifier = Modifier.heightIn(min = 48.dp).testTag("${tag}_$index"))
        }
    }
}
