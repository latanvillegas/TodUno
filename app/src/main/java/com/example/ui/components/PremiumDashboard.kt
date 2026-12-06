package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.ChipColors
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonDefaults
import com.example.ui.theme.CosmicActionCobalt
import com.example.ui.theme.CosmicActionViolet
import androidx.compose.foundation.layout.width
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
import com.example.ui.theme.LocalInstrumentDepth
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
import androidx.compose.ui.graphics.lerp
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

/** Narrow layouts use local constraints, not a device model or a global scale. */
internal fun compactInstrument(widthDp: Float, fontScale: Float): Boolean =
    widthDp < 400f && fontScale <= 1.15f

internal data class MonthGridLayout(val width: Float, val gap: Float, val cell: Float, val scroll: Boolean)

internal fun monthGridLayout(available: Float, fontScale: Float): MonthGridLayout {
    val compact = compactInstrument(available, fontScale)
    val gap = if (compact) 1f else 4f
    // Narrow phones may fit seven 40 dp columns; keep tall day targets and
    // fall back to the original 48 dp scrollable layout for enlarged text.
    val min = if (compact) 7f * 40f + 6f * gap else calendarGridMinWidth(fontScale)
    val width = if (available >= min) available else maxOf(available, calendarGridMinWidth(fontScale))
    val actualGap = if (available >= min) gap else 4f
    return MonthGridLayout(width, actualGap, (width - 6f * actualGap) / 7f, width > available)
}

internal val LocalCompactInstrument = staticCompositionLocalOf { false }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdaptiveTabStrip(compact: Boolean, content: @Composable () -> Unit) {
    if (compact) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically) { content() }
    else FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
}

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
    horizontalPadding: Dp = 8.dp,
    verticalPadding: Dp = 6.dp,
    spacing: Dp = 8.dp,
    allowTwoPane: Boolean = true,
    referencePanels: Boolean = false,
    content: LazyGridScope.() -> Unit
) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val fontScale = LocalDensity.current.fontScale
        val columns = if (referencePanels && allowTwoPane) referencePanelCount(maxWidth.value, fontScale)
            else dashboardColumnCount(maxWidth.value, fontScale, allowTwoPane)
        val width = maxWidth
        val densePanels = referencePanels && columns == 5 && maxWidth < 840.dp
        val panelPadding = if (densePanels) minOf(horizontalPadding, 8.dp) else horizontalPadding
        val instrument = LocalInstrumentDepth.current && !LocalCalculatorTheme.current
        val panelGap = if (compactInstrument(maxWidth.value - 2f * panelPadding.value, fontScale)) minOf(spacing, 6.dp)
            else if (densePanels) minOf(spacing, 8.dp) else if (instrument) maxOf(spacing, 12.dp) else spacing
        CompositionLocalProvider(LocalCompactInstrument provides compactInstrument(maxWidth.value - 2f * panelPadding.value, fontScale)) {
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

/** Instrument heading; the calculator keeps its original compact layout. */
@Composable
internal fun PremiumSectionHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val instrument = LocalInstrumentDepth.current && !LocalCalculatorTheme.current
    val compact = LocalCompactInstrument.current
    Column(modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(if (instrument) 4.dp else 2.dp)) {
        if (instrument) Box(Modifier.width(48.dp).height(4.dp)
            .clip(MaterialTheme.shapes.extraSmall).background(Brush.horizontalGradient(listOf(colors.primary, colors.secondary))))
        Text(title, style = if (compact) MaterialTheme.typography.titleLarge.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontSize = 22.sp, lineHeight = 26.sp)
            else if (instrument) MaterialTheme.typography.headlineMedium
            else MaterialTheme.typography.titleLarge.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif), fontWeight = FontWeight.SemiBold,
            color = colors.onSurface, modifier = Modifier.semantics { heading() })
        if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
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
    val instrument = LocalInstrumentDepth.current && !LocalCalculatorTheme.current
    // Both reference themes use subtle depth; the calculator remains isolated.
    val panelModifier = if (instrument) Modifier.fillMaxWidth().background(
        instrumentSurfaceBrush(base = colors.containerColor, emphasized = rgbHighlight)
    ) else Modifier.fillMaxWidth()
    val edge = if (instrument) instrumentSurfaceBorder(emphasized = rgbHighlight) else null
    Card(modifier = modifier, shape = shape, colors = colors, border = edge,
        elevation = CardDefaults.cardElevation(defaultElevation =
            if (!instrument || LocalAppDarkTheme.current) 0.dp else if (rgbHighlight) 5.dp else 3.dp)) {
        Column(panelModifier, content = content)
    }
}

@Composable
internal fun AdaptiveHeroPair(first: @Composable () -> Unit, second: @Composable () -> Unit, stacked: Boolean = false) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (!stacked && maxWidth >= 340.dp && LocalDensity.current.fontScale <= 1.15f) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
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

/** Static optical gradients keep the text contrast stable at every stop. */
internal fun referenceActionStops(dark: Boolean, violet: Boolean): List<Color> =
    if (violet) listOf(Color(0xFF5638D6), CosmicActionViolet, Color(0xFF30209F))
    else if (dark) listOf(Color(0xFF145CCB), CosmicActionCobalt, Color(0xFF0032B8))
    else listOf(Color(0xFF1646C6), Color(0xFF0034CA), Color(0xFF0031B6))

@Composable
internal fun ReferenceActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    violet: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val dark = LocalAppDarkTheme.current
    val shape = RoundedCornerShape(24.dp)
    val stops = referenceActionStops(dark, violet)
    val background = Brush.verticalGradient(stops)
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp).clip(shape)
            .background(background)
            .border(1.dp, if (dark) Color(0xFF5989C6) else stops.first(), shape),
        shape = shape,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = Color.Transparent, contentColor = Color.White
        ),
        content = content
    )
}

/** Outlined selected tabs, with no accent fill across the AMOLED canvas. */
@Composable
internal fun referenceTabColors(): SelectableChipColors {
    val colors = MaterialTheme.colorScheme
    return FilterChipDefaults.filterChipColors(
        containerColor = colors.surface,
        labelColor = colors.onSurface,
        selectedContainerColor = colors.surface,
        selectedLabelColor = colors.primary,
        selectedLeadingIconColor = colors.primary
    )
}

@Composable
internal fun referenceControlBorder(selected: Boolean): BorderStroke =
    BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant)

@Composable
internal fun referenceAssistColors(accent: Boolean = false): ChipColors {
    val colors = MaterialTheme.colorScheme
    return AssistChipDefaults.assistChipColors(
        containerColor = colors.surface,
        labelColor = if (accent) colors.primary else colors.onSurface,
        leadingIconContentColor = colors.primary
    )
}

/** Progress is derived from the selected date, not the reference image. */
@Composable
internal fun ReferenceCycleGauge(state: SeleniaUiState, modifier: Modifier = Modifier) {
    val fraction = state.selectedDayLunarInfo.phaseFraction.toFloat().coerceIn(0f, 1f)
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        androidx.compose.material3.LinearProgressIndicator(progress = { fraction },
            modifier = Modifier.fillMaxWidth(), color = colors.primary, trackColor = colors.surfaceVariant)
        Text("%.1f d · %.1f%%".format(Locale.US, state.selectedDayLunarInfo.lunarAgeDays, fraction * 100f),
            style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReferenceTabs(labels: List<String>, selected: Int, tag: String, onSelect: (Int) -> Unit) {
    AdaptiveTabStrip(LocalCompactInstrument.current && labels.size > 2) {
        labels.forEachIndexed { index, label ->
            val calculator = LocalCalculatorTheme.current
            val active = selected == index
            FilterChip(selected = active, onClick = { onSelect(index) },
                label = { Text(label) },
                shape = RoundedCornerShape(22.dp),
                colors = if (calculator) FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    selectedContainerColor = Color(0xFF1646C6), selectedLabelColor = Color.White
                ) else referenceTabColors(),
                border = if (calculator) FilterChipDefaults.filterChipBorder(enabled = true, selected = active)
                    else referenceControlBorder(active),
                modifier = Modifier.heightIn(min = 48.dp).testTag("${tag}_$index"))
        }
    }
}
