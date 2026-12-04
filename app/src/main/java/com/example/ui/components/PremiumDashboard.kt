package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonColors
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
        val panelGap = if (densePanels) minOf(spacing, 8.dp) else if (instrument) maxOf(spacing, 12.dp) else spacing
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

/** Instrument heading; the calculator keeps its original compact layout. */
@Composable
internal fun PremiumSectionHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val instrument = LocalInstrumentDepth.current && !LocalCalculatorTheme.current
    Column(modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(if (instrument) 4.dp else 2.dp)) {
        if (instrument) Box(Modifier.width(48.dp).height(4.dp)
            .clip(MaterialTheme.shapes.extraSmall).background(Brush.horizontalGradient(listOf(colors.primary, colors.secondary))))
        Text(title, style = if (instrument) MaterialTheme.typography.headlineMedium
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
    // AMOLED cards use restrained static optical depth; light cards retain
    // the original emphasis-only treatment.
    val panelModifier = if (instrument && (rgbHighlight || LocalAppDarkTheme.current)) Modifier.fillMaxWidth().background(
        instrumentSurfaceBrush(base = colors.containerColor, emphasized = rgbHighlight)
    ) else Modifier.fillMaxWidth()
    val edge = if (instrument) instrumentSurfaceBorder(emphasized = rgbHighlight) else null
    Card(modifier = modifier, shape = shape, colors = colors, border = edge,
        elevation = CardDefaults.cardElevation(defaultElevation =
            if (!instrument) 0.dp else if (rgbHighlight) 6.dp else 3.dp)) {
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

/** Accent actions are specific to the AMOLED instruments; retain the light and calculator defaults. */
@Composable
internal fun referenceActionColors(violet: Boolean = false): ButtonColors =
    if (LocalAppDarkTheme.current && !LocalCalculatorTheme.current) {
        ButtonDefaults.filledTonalButtonColors(
            containerColor = if (violet) CosmicActionViolet else CosmicActionCobalt,
            contentColor = Color.White
        )
    } else ButtonDefaults.filledTonalButtonColors()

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
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        labels.forEachIndexed { index, label ->
            FilterChip(selected = selected == index, onClick = { onSelect(index) },
                label = { Text(label) },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(
                    if (LocalInstrumentDepth.current && !LocalCalculatorTheme.current) 12.dp else 22.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    selectedContainerColor = if (LocalAppDarkTheme.current && !LocalCalculatorTheme.current)
                        CosmicActionCobalt else Color(0xFF1646C6),
                    selectedLabelColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp).testTag("${tag}_$index"))
        }
    }
}
