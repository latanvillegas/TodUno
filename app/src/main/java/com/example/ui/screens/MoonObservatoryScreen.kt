package com.example.ui.screens

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.instrumentSurfaceBorder
import com.example.ui.components.instrumentSurfaceBrush
import androidx.compose.runtime.mutableStateOf
import com.example.ui.components.ReferenceTabs
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.ui.components.ReferenceAstronomyTools
import com.example.ui.components.ReferenceObserverPosition
import com.example.ui.components.ReferenceCycleGauge
import com.example.ui.components.CosmicReferenceCard
import com.example.ui.components.enterpriseRgbHalo
import com.example.ui.components.mainPanelItem
import com.example.ui.components.sidePanelItem
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.components.AdaptiveHeroPair
import com.example.ui.components.PremiumDashboard
import com.example.ui.components.PremiumSectionHeader
import com.example.ui.components.fullWidthItem
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CelestialEventKind
import com.example.domain.LunarAstronomer
import com.example.domain.LunarEclipseKind
import com.example.domain.MoonPhaseType
import com.example.domain.SimpleDate
import com.example.domain.SolarEclipseKind
import com.example.notifications.SeleniaAlertManager
import com.example.ui.SeleniaUiState
import com.example.ui.components.MoonPhaseBadgeIcon
import com.example.ui.components.NaturalLunarDisk
import com.example.ui.components.rememberLunarTexture
import com.example.ui.components.SeleniaVectorIcons
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// Neutral regolith tone for auxiliary phase markers; event colors belong to badges.
private val SELENITE_PEARL_LIT = Color(0xFFC6C3BD)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoonObservatoryScreen(
    uiState: SeleniaUiState,
    onStepDay: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onSelectDate: (SimpleDate) -> Unit,
    onToggleHemisphere: () -> Unit,
    onSetLunarAlertsEnabled: (Boolean) -> Unit = {},
    onOpenCalendar: (SimpleDate) -> Unit = {},
    openSelectedMoon: Boolean = false,
    onOpenSelectedMoonHandled: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalAppHaptics.current
    var dragAccumulatedX by remember { mutableFloatStateOf(0f) }
    var referenceTab by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(openSelectedMoon) {
        if (openSelectedMoon) {
            referenceTab = 0
            onOpenSelectedMoonHandled()
        }
    }
    fun inspectDate(date: SimpleDate) {
        onSelectDate(date)
        referenceTab = 0
    }

    val lunarAlertsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetLunarAlertsEnabled(true)
        }
    }

    val info = uiState.selectedDayLunarInfo

    val moonLitColor = SELENITE_PEARL_LIT

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        PremiumDashboard(tag = "moon_observatory_list", referencePanels = true) {
            fullWidthItem("moon_heading") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PremiumSectionHeader(stringResource(R.string.premium_moon_title), stringResource(R.string.premium_moon_subtitle))
                    ReferenceTabs(listOf("Luna", "Ciclo lunar", "Fenómenos", "Efemérides"), referenceTab,
                        "moon_reference_tab") { referenceTab = it }
                }
            }
            // 1. Hero Realistic Selenite Lunar Sphere & Interactive Date Stepper
            if (referenceTab == 0) fullWidthItem("hero_moon") {
                CosmicReferenceCard(
                    rgbHighlight = false,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(uiState.selectedDate, hapticsEnabled) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragAccumulatedX = 0f },
                                onDragEnd = {
                                    if (dragAccumulatedX > 75f) {
                                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onStepDay(-1)
                                    } else if (dragAccumulatedX < -75f) {
                                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onStepDay(1)
                                    }
                                    dragAccumulatedX = 0f
                                }
                            ) { _, dragAmount ->
                                dragAccumulatedX += dragAmount
                            }
                        }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = true,
                                    onClick = onToggleHemisphere,
                                    label = {
                                        Text(
                                            if (uiState.isNorthernHemisphere) {
                                                stringResource(R.string.hemisphere_north)
                                            } else {
                                                stringResource(R.string.hemisphere_south)
                                            }
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = SeleniaVectorIcons.Public,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("hemisphere_toggle_chip")
                                )

                                FilterChip(
                                    selected = uiState.lunarAlertsEnabled,
                                    onClick = {
                                        if (!uiState.lunarAlertsEnabled) {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                !SeleniaAlertManager.hasNotificationPermission(context)
                                            ) {
                                                lunarAlertsPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                onSetLunarAlertsEnabled(true)
                                            }
                                        } else {
                                            onSetLunarAlertsEnabled(false)
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Notifications,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    label = { Text("Alertas") },
                                    modifier = Modifier.testTag("lunar_alerts_toggle_chip")
                                )
                            }

                            AssistChip(
                                onClick = onJumpToToday,
                                label = { Text(stringResource(R.string.today_button)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = SeleniaVectorIcons.Today,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("moon_today_button")
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        LunarHeroLayout(
                            first = {
                                val texture by rememberLunarTexture(info.phaseFraction, info.illuminationPercent,
                                    uiState.isNorthernHemisphere)
                                BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    val diskSize = minOf(maxWidth, 248.dp)
                                    Box(Modifier.size(diskSize).testTag("hero_moon_canvas").semantics {
                                        contentDescription = "Luna simulada, " + info.phaseType.spanishName
                                    }, contentAlignment = Alignment.Center) {
                                        NaturalLunarDisk(phaseFraction = info.phaseFraction,
                                            illuminationPercent = info.illuminationPercent,
                                            isNorthernHemisphere = uiState.isNorthernHemisphere,
                                            showInstrumentBezel = false, modifier = Modifier.fillMaxSize().padding(8.dp),
                                            texture = texture.image)
                                    }
                                }
                            },
                            second = {
                                Text(info.phaseType.spanishName,
                                    modifier = Modifier.testTag("moon_phase_name_text"),
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center)
        
                                Text(
                                    text = uiState.selectedDate.formatSpanishLong().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
        
                                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("%.1f%%".format(Locale.US, info.illuminationPercent),
                                        style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary)
                                    Text("Iluminación · " + com.example.ui.components.formatLunarAge(info.lunarAgeDays),
                                        style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    LinearProgressIndicator(progress = {
                                        (info.illuminationPercent / 100.0).toFloat().coerceIn(0f, 1f)
                                    }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant)
                                }
                                // Real astronomical phenomenon badges (only shown when physically occurring on this date)
                                if (info.lunarEclipseKind != LunarEclipseKind.NONE) {
                                    val eclipseBadgeText = when (info.lunarEclipseKind) {
                                        LunarEclipseKind.TOTAL -> "● ECLIPSE TOTAL DE LUNA (UMBRA TERRESTRE)"
                                        LunarEclipseKind.PARTIAL -> "◐ ECLIPSE PARCIAL DE LUNA"
                                        LunarEclipseKind.PENUMBRAL -> "◌ ECLIPSE LUNAR PENUMBRAL"
                                        LunarEclipseKind.NONE -> ""
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    AstronomicalPhenomenonBadge(
                                        text = eclipseBadgeText,
                                        accentColor = Color(0xFFFF7043),
                                        modifier = Modifier.testTag("active_lunar_eclipse_badge")
                                    )
                                }
        
                                if (info.solarEclipseKind != SolarEclipseKind.NONE) {
                                    val solarBadgeText = when (info.solarEclipseKind) {
                                        SolarEclipseKind.TOTAL -> "☀ ECLIPSE SOLAR TOTAL"
                                        SolarEclipseKind.ANNULAR -> "◎ ECLIPSE SOLAR ANULAR"
                                        SolarEclipseKind.HYBRID -> "◎ ECLIPSE SOLAR HÍBRIDO"
                                        SolarEclipseKind.PARTIAL -> "◐ ECLIPSE SOLAR PARCIAL"
                                        SolarEclipseKind.NONE -> ""
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    AstronomicalPhenomenonBadge(
                                        text = solarBadgeText,
                                        accentColor = Color(0xFF4DD0E1),
                                        modifier = Modifier.testTag("active_solar_eclipse_badge")
                                    )
                                }
        
                                if (info.isSupermoon) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    AstronomicalPhenomenonBadge(
                                        text = "★ SUPERLUNA DE PERIGEO (${info.distanceKm} km)",
                                        accentColor = Color(0xFFFFD54F),
                                        modifier = Modifier.testTag("active_supermoon_badge")
                                    )
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Text("Simulación de fase a las 12:00 UTC · textura lunar de referencia, orientación simplificada; no es imagen en directo.",
                            style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { onOpenCalendar(uiState.selectedDate) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("moon_open_calendar")) {
                            Text("Ver en Calendario")
                        }

                        // Date Stepper Row: -7d, -1d, [Relative Day Offset], +1d, +7d
                        val dayDeltaFromToday = remember(uiState.today, uiState.selectedDate) {
                            LunarAstronomer.daysBetween(uiState.today, uiState.selectedDate)
                        }
                        val relativeDayLabel = when {
                            dayDeltaFromToday == 0 -> "Hoy"
                            dayDeltaFromToday > 0 -> "+$dayDeltaFromToday d"
                            else -> "$dayDeltaFromToday d"
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AssistChip(
                                onClick = { onStepDay(-7) },
                                label = { Text(stringResource(R.string.jump_minus_7)) },
                                modifier = Modifier.testTag("moon_step_minus_7")
                            )
                            FilledTonalIconButton(
                                onClick = { onStepDay(-1) },
                                modifier = Modifier.testTag("moon_step_minus_1")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = stringResource(R.string.prev_day_desc)
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(
                                    text = relativeDayLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                            FilledTonalIconButton(
                                onClick = { onStepDay(1) },
                                modifier = Modifier.testTag("moon_step_plus_1")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.next_day_desc)
                                )
                            }
                            AssistChip(
                                onClick = { onStepDay(7) },
                                label = { Text(stringResource(R.string.jump_plus_7)) },
                                modifier = Modifier.testTag("moon_step_plus_7")
                            )
                        }
                    }
                }
            }

            // 2. 8-Phase Interactive Synodic Cycle Strip
            if (referenceTab == 1) fullWidthItem("synodic_strip") {
                CosmicReferenceCard(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.synodic_progress),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${(info.phaseFraction * 100).roundToInt()}% del ciclo",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        ReferenceCycleGauge(uiState)

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MoonPhaseType.entries.forEach { phase ->
                                val isActive = phase == info.phaseType
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isActive) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    MoonPhaseBadgeIcon(
                                        phaseType = phase,
                                        size = 24.dp,
                                        litColor = moonLitColor,
                                        southernHemisphere = !uiState.isNorthernHemisphere
                                    )
                                    Text(
                                        text = phase.shortLabel.take(6),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. 100% Real Global Astronomical Telemetry Grid (6 cards — zero simulated horizon guesses)
            if (referenceTab == 0) fullWidthItem("telemetry_grid") {
                CosmicReferenceCard(Modifier.fillMaxWidth().testTag("moon_telemetry_grid")) {
                  Column(Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Datos astronómicos", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold)
                    Text("Efemérides geocéntricas · 12:00 UTC",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AdaptiveTelemetryRow {
                        TelemetryStatCard(
                            label = stringResource(R.string.distance_earth_moon),
                            value = "${info.distanceKm} km",
                            subtitle = when {
                                info.distanceKm <= 363500 -> "Perigeo cercano"
                                info.distanceKm >= 401000 -> "Apogeo lejano"
                                else -> "Órbita elíptica media"
                            },
                            modifier = itemModifier
                        )
                        TelemetryStatCard(
                            label = stringResource(R.string.zodiac_constellation),
                            value = info.zodiacSign,
                            subtitle = "λ ${"%.1f".format(Locale.US, info.eclipticLongitudeDeg)}° (${"%.1f".format(Locale.US, info.zodiacDegreeInSign)}°)",
                            modifier = itemModifier
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AdaptiveTelemetryRow {
                        val arcSeconds = (info.angularDiameterArcmin * 60.0).roundToInt()
                        TelemetryStatCard(
                            label = stringResource(R.string.angular_diameter_label),
                            value = "${"%.1f".format(Locale.US, info.angularDiameterArcmin)}′",
                            subtitle = "$arcSeconds″ disco aparente",
                            modifier = itemModifier
                        )
                        val nodeSubtitle = when {
                            abs(info.eclipticLatitudeDeg) < 1.35 -> "Cerca de nodo dracónico"
                            info.eclipticLatitudeDeg > 0.0 -> "Norte de la eclíptica"
                            else -> "Sur de la eclíptica"
                        }
                        TelemetryStatCard(
                            label = stringResource(R.string.ecliptic_latitude_label),
                            value = "${"%+.2f".format(Locale.US, info.eclipticLatitudeDeg)}°",
                            subtitle = nodeSubtitle,
                            modifier = itemModifier
                        )
                    }
                  }
                }
            }

            // 4. Upcoming 4 Major Phases (exact Meeus Ch. 49 dates)
            if (referenceTab in 0..1) fullWidthItem("upcoming_phases") {
                CosmicReferenceCard(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (referenceTab == 0) "Próxima fase principal" else stringResource(R.string.upcoming_major_phases),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val displayedPhases = if (referenceTab == 0) uiState.upcomingMajorPhases.take(1)
                            else uiState.upcomingMajorPhases
                        displayedPhases.forEach { milestone ->
                            val deltaDays = LunarAstronomer.daysBetween(uiState.selectedDate, milestone.date)
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth().heightIn(min = 56.dp)
                                    .clickable(role = Role.Button) { inspectDate(milestone.date) }
                                    .testTag("upcoming_phase_${milestone.date.toStorageKey()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        MoonPhaseBadgeIcon(
                                            phaseType = milestone.phaseType,
                                            size = 34.dp,
                                            litColor = SELENITE_PEARL_LIT,
                                            southernHemisphere = !uiState.isNorthernHemisphere
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = milestone.phaseType.spanishName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = milestone.date.formatSpanishLong().replaceFirstChar { it.uppercase() },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = if (deltaDays == 0) "En esta fecha" else "En +$deltaDays d",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (referenceTab == 0) TextButton(onClick = { referenceTab = 1 },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .testTag("moon_open_cycle")) { Text("Ver todas las fases") }
                    }
                }
            }

            if (referenceTab == 0) fullWidthItem("moon_more_details") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { referenceTab = 2 }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Fenómenos")
                    }
                    FilledTonalButton(onClick = { referenceTab = 3 }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Efemérides")
                    }
                }
            }
            if (referenceTab == 1 && uiState.monthMilestones.isNotEmpty()) fullWidthItem("month_milestones") {
                CosmicReferenceCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Fases de ${LunarAstronomer.SPANISH_MONTHS[uiState.displayMonth - 1]} ${uiState.displayYear}",
                            style = MaterialTheme.typography.titleMedium)
                        uiState.monthMilestones.forEach { milestone ->
                            TextButton(onClick = { inspectDate(milestone.date) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .testTag("milestone_${milestone.date.storageKey}")) {
                                Text("${milestone.date.formatSpanishShort()} · ${milestone.phaseType.spanishName}")
                            }
                        }
                    }
                }
            }
            // All phenomenon detail belongs to this page.
            if (referenceTab == 2 && uiState.upcomingCelestialEvents.isNotEmpty()) {
                fullWidthItem("celestial_events") {
                    CosmicReferenceCard(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("celestial_events_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.upcoming_eclipses_supermoons),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Calculados astronómicamente a partir de la fecha seleccionada. Toca cualquiera para inspeccionarlo:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            uiState.upcomingCelestialEvents.forEach { event ->
                                val deltaDays = LunarAstronomer.daysBetween(uiState.selectedDate, event.date)
                                val badgeColor = when (event.kind) {
                                    CelestialEventKind.SUPERMOON -> Color(0xFFFFD54F)
                                    CelestialEventKind.LUNAR_ECLIPSE -> Color(0xFFFF7043)
                                    CelestialEventKind.SOLAR_ECLIPSE -> Color(0xFF4DD0E1)
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            width = 1.dp,
                                            color = badgeColor.copy(alpha = 0.45f),
                                            shape = MaterialTheme.shapes.medium
                                        )
                                        .clickable(role = Role.Button) { inspectDate(event.date) }
                                        .testTag("celestial_event_${event.date.toStorageKey()}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                MoonPhaseBadgeIcon(
                                                    phaseType = event.phaseType,
                                                    size = 28.dp,
                                                    litColor = badgeColor,
                                                    southernHemisphere = !uiState.isNorthernHemisphere
                                                )
                                                Column {
                                                    Text(
                                                        text = event.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = badgeColor
                                                    )
                                                    Text(
                                                        text = event.date.formatSpanishLong().replaceFirstChar { it.uppercase() },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                            Surface(
                                                color = badgeColor.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text(
                                                    text = when {
                                                        deltaDays == 0 -> "En fecha"
                                                        deltaDays > 0 -> "+${deltaDays}d"
                                                        else -> "${deltaDays}d"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = badgeColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = event.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = event.visibilityRegion,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        TextButton(onClick = { onOpenCalendar(event.date) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                                .testTag("moon_event_calendar_${event.date.storageKey}")) {
                                            Text("Ver en Calendario")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (referenceTab == 3) fullWidthItem("local_astronomy") { com.example.ui.components.LocalAstronomyPanel(uiState) }
            if (referenceTab == 3) fullWidthItem("reference_observer_position") {
                ReferenceObserverPosition(uiState)
            }
            if (referenceTab == 3) fullWidthItem("reference_astronomy_tools") {
                ReferenceAstronomyTools(uiState)
            }
            if (referenceTab == 2 && uiState.upcomingCelestialEvents.isEmpty()) fullWidthItem("events_empty") {
                Text(stringResource(R.string.reference_no_events))
            }
        }
    }
}

@Composable
private fun AstronomicalPhenomenonBadge(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accentColor.copy(alpha = 0.18f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.border(
            width = 1.dp,
            color = accentColor,
            shape = RoundedCornerShape(10.dp)
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (LocalAppDarkTheme.current) accentColor else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

// A full-width hero uses actual available width and font scale.
@Composable
private fun LunarHeroLayout(first: @Composable () -> Unit, second: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth.value / maxOf(1f, LocalDensity.current.fontScale) >= 420f) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(.40f), horizontalAlignment = Alignment.CenterHorizontally) { first() }
                Column(Modifier.weight(.60f), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)) { second() }
            }
        } else {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) { first(); second() }
        }
    }
}

@Composable
private fun AdaptiveTelemetryRow(content: @Composable TelemetrySlots.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth.value / maxOf(1f, LocalDensity.current.fontScale) >= 280f) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetrySlots(Modifier.weight(1f)).content()
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetrySlots(Modifier.fillMaxWidth()).content()
            }
        }
    }
}

private class TelemetrySlots(val itemModifier: Modifier)

@Composable
private fun TelemetryStatCard(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
    }
}
