package com.example

import androidx.compose.ui.unit.Dp
import com.example.ui.components.TodUnoQuickSettings
import com.example.ui.components.enterpriseRgbBorder
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import com.example.ui.theme.LocalAppDarkTheme
import com.example.domain.AppearanceMode
import com.example.ui.theme.CosmicDarkColorScheme
import com.example.ui.theme.CosmicLightColorScheme
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import com.example.ui.theme.LocalAppAnimations
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextOverflow
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.SeleniaRepository
import com.example.notifications.SeleniaAlertManager
import com.example.ui.AppDestination
import com.example.ui.SeleniaUiState
import com.example.ui.SeleniaViewModel
import com.example.ui.components.SeleniaModule3DIcon
import com.example.ui.components.TodUnoSettingsDialog
import com.example.voice.VoiceAssistantDialog
import com.example.voice.VoiceAssistantEntry
import com.example.voice.VoiceAnnouncements
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.ClockScreen
import com.example.ui.screens.MoonObservatoryScreen
import com.example.ui.theme.ApplicationTheme
import com.example.ui.theme.InstrumentTheme
import com.example.ui.theme.LocalInstrumentDepth
import com.example.widget.SeleniaMoonWidgetProvider

class MainActivity : ComponentActivity() {
    override fun onResume() {
        super.onResume()
        val app = applicationContext
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            com.example.notifications.RecurringAlarmStore.reconcile(app)
            com.example.notifications.ParallelTimerStore.reconcile(app)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        SeleniaAlertManager.ensureChannels(applicationContext)
        SeleniaMoonWidgetProvider.refreshAllWidgets(applicationContext)

        setContent {
            val appCtx = LocalContext.current.applicationContext
            val repository = remember(appCtx) {
                SeleniaRepository.getInstance(appCtx)
            }
            val viewModel: SeleniaViewModel = viewModel(
                factory = SeleniaViewModel.provideFactory(repository, appCtx)
            )

            val appearance by viewModel.uiState.collectAsStateWithLifecycle()
            val darkBars = appearance.appearanceMode.isDark(isSystemInDarkTheme())
            LaunchedEffect(darkBars) {
                val style = if (darkBars) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.BLACK)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            SeleniaApp(viewModel = viewModel)
        }
    }
}

private data class NavItemSpec(
    val destination: AppDestination,
    val labelRes: Int,
    val testTag: String
)

private val NAV_ITEMS = listOf(
    NavItemSpec(
        destination = AppDestination.CALENDAR,
        labelRes = R.string.nav_calendar,
        testTag = "nav_tab_calendar"
    ),
    NavItemSpec(
        destination = AppDestination.MOON_OBSERVATORY,
        labelRes = R.string.nav_moon,
        testTag = "nav_tab_moon"
    ),
    NavItemSpec(
        destination = AppDestination.CLOCK,
        labelRes = R.string.nav_clock,
        testTag = "nav_tab_clock"
    ),
    NavItemSpec(
        destination = AppDestination.CALCULATOR,
        labelRes = R.string.nav_calculator,
        testTag = "nav_tab_calculator"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeleniaApp(
    viewModel: SeleniaViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val timeReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                viewModel.onSystemTimeOrZoneChanged()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(timeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(timeReceiver, filter)
            }
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { context.unregisterReceiver(timeReceiver) }
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ApplicationTheme(uiState.appearanceMode, uiState.animationsEnabled, uiState.hapticsEnabled) {
        val observer = com.example.ui.components.rememberObserverCoordinates()
        androidx.compose.runtime.CompositionLocalProvider(com.example.ui.components.LocalObserverCoordinates provides observer) {
            InstrumentTheme(enabled = uiState.currentDestination != AppDestination.CALCULATOR) {
                SeleniaNavigation(uiState, viewModel)
            }
        }
    }
}

// Navigation follows the shared appearance: warm light for Claro, AMOLED for Oscuro, Android theme for Automático.
internal val NavigationRailBackgroundKey = SemanticsPropertyKey<Color>("NavigationRailBackground")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeleniaNavigation(uiState: SeleniaUiState, viewModel: SeleniaViewModel) {
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showVoice by rememberSaveable { mutableStateOf(false) }
    VoiceAnnouncements(uiState, suspended = showVoice || showSettings)
    if (showVoice) VoiceAssistantDialog(uiState, viewModel) { showVoice = false }
    BackHandler(enabled = showSettings || uiState.currentDestination != AppDestination.CALENDAR) {
        if (showSettings) showSettings = false else viewModel.navigateTo(AppDestination.CALENDAR)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWideScreen = maxWidth >= 600.dp
        val illustratedRail = false
        val railWidth = if (maxWidth >= 940.dp) 136.dp else 120.dp
        val standardRailWidth = if (LocalDensity.current.fontScale <= 1.15f) 80.dp else 96.dp
        if (showSettings && !illustratedRail) {
            InstrumentTheme {
                TodUnoSettingsDialog(uiState, viewModel, onDismiss = { showSettings = false })
            }
        }

        if (isWideScreen) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                if (illustratedRail) {
                    ReferenceNavigationRail(uiState.currentDestination, showSettings, railWidth, {
                        showSettings = false
                        viewModel.navigateTo(it)
                    }) {
                        showSettings = true
                    }
                } else {
                    val railDark = LocalAppDarkTheme.current
                    val railColors = if (railDark) CosmicDarkColorScheme else CosmicLightColorScheme
                    val railBackground = railColors.background
                    CompositionLocalProvider(LocalAppDarkTheme provides railDark) {
                      MaterialTheme(colorScheme = railColors) {
                        NavigationRail(
                        containerColor = railBackground,
                        contentColor = railColors.onBackground,
                        modifier = Modifier.width(standardRailWidth).fillMaxHeight()
                            .semantics { this[NavigationRailBackgroundKey] = railBackground }
                            .testTag("main_navigation_rail"),
                        header = {
                            Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleSmall,
                                    color = if (railDark) railColors.onBackground else MaterialTheme.colorScheme.primary)
                                SettingsEntry { showSettings = true }
                                VoiceAssistantEntry { showVoice = true }
                            }
                        }
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = uiState.currentDestination == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.destination) },
                                icon = {
                                    SeleniaModule3DIcon(
                                        destination = item.destination,
                                        selected = selected,
                                        size = if (selected) 30.dp else 26.dp
                                    )
                                },
                                label = {
                                    Text(stringResource(item.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall)
                                },
                                colors = if (railDark) NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.Unspecified,
                                    selectedTextColor = railColors.onPrimaryContainer,
                                    indicatorColor = railColors.primaryContainer,
                                    unselectedIconColor = Color.Unspecified,
                                    unselectedTextColor = railColors.onBackground
                                ) else NavigationRailItemDefaults.colors(),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                      }
                    }
                }

                if (showSettings && illustratedRail) {
                    TodUnoSettingsDialog(uiState, viewModel, onDismiss = { showSettings = false },
                        inline = true, modifier = Modifier.weight(1f).fillMaxHeight())
                } else {
                    SeleniaMainContent(
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenSettings = { showSettings = true },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        title = { Text(stringResource(R.string.app_name)) },
                        actions = { VoiceAssistantEntry { showVoice = true }; SettingsEntry { showSettings = true } }
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.background,
                        tonalElevation = 0.dp
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = uiState.currentDestination == item.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.destination) },
                                icon = {
                                    SeleniaModule3DIcon(
                                        destination = item.destination,
                                        selected = selected,
                                        size = if (selected) 30.dp else 26.dp
                                    )
                                },
                                label = { Text(stringResource(item.labelRes), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.Unspecified,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = Color.Unspecified,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                SeleniaMainContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    onOpenSettings = { showSettings = true },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun ReferenceNavigationRail(
    destination: AppDestination,
    settingsOpen: Boolean,
    railWidth: Dp,
    onNavigate: (AppDestination) -> Unit,
    onSettings: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.width(railWidth).fillMaxHeight().background(Brush.verticalGradient(listOf(
        colors.surfaceVariant, colors.surface, colors.background)))) {
        if (LocalAppDarkTheme.current) {
            Image(
                painter = painterResource(R.drawable.cosmic_reference_rail), contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.64f)
            )
        }
        Column(
            Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(8.dp)
                .selectableGroup(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null,
                modifier = Modifier.size(64.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge,
                color = colors.onSurface)
            Text(stringResource(R.string.reference_nav_subtitle), style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
            NAV_ITEMS.forEach { item ->
                val selected = !settingsOpen && destination == item.destination
                val shape = RoundedCornerShape(16.dp)
                val frame = if (selected && item.destination != AppDestination.CALCULATOR)
                    enterpriseRgbBorder(true) else BorderStroke(1.dp, if (selected) colors.primary else Color.Transparent)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(shape)
                        .background(Brush.verticalGradient(if (selected) listOf(colors.primaryContainer, colors.surfaceVariant)
                            else listOf(Color.Transparent, Color.Transparent)))
                        .border(frame, shape)
                        .selectable(selected, role = Role.Tab, onClick = { onNavigate(item.destination) })
                        .padding(horizontal = 8.dp, vertical = 6.dp).testTag(item.testTag),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SeleniaModule3DIcon(destination = item.destination, selected = selected, size = 24.dp)
                    Text(stringResource(item.labelRes), modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                }
            }
            val shape = RoundedCornerShape(16.dp)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(shape)
                    .background(if (settingsOpen) colors.primaryContainer else Color.Transparent)
                    .border(1.dp, if (settingsOpen) colors.primary else Color.Transparent, shape)
                    .selectable(settingsOpen, role = Role.Tab, onClick = onSettings)
                    .padding(horizontal = 8.dp).testTag("open_settings"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Settings, contentDescription = null, tint = colors.primary)
                Text(stringResource(R.string.settings_title), color = colors.onSurface,
                    style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun SettingsEntry(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.testTag("open_settings")) {
        if (LocalInstrumentDepth.current) {
            Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings_title),
                tint = MaterialTheme.colorScheme.primary)
        } else {
            Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings_title))
        }
    }
}

@Composable
private fun SeleniaMainContent(
    uiState: SeleniaUiState,
    viewModel: SeleniaViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var requestedDayKey by rememberSaveable { mutableStateOf<String?>(null) }
    var openSelectedMoon by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.currentDestination) {
        if (uiState.currentDestination != AppDestination.CALENDAR) requestedDayKey = null
        if (uiState.currentDestination != AppDestination.MOON_OBSERVATORY) openSelectedMoon = false
    }
    Crossfade(
        targetState = uiState.currentDestination,
        animationSpec = if (LocalAppAnimations.current) tween(220) else snap(),
        label = "SeleniaDestinationCrossfade",
        modifier = modifier.fillMaxSize()
    ) { destination ->
        when (destination) {
            AppDestination.CALENDAR -> CalendarScreen(
                uiState = uiState,
                onSelectDate = viewModel::selectDate,
                onChangeMonth = viewModel::changeMonth,
                onJumpToYearMonth = viewModel::jumpToYearMonth,
                onJumpToToday = viewModel::jumpToToday,
                onAddNote = viewModel::addNoteForSelectedDate,
                onUpdateNote = viewModel::updateNote,
                onDeleteNote = viewModel::deleteNote,
                onOpenMoon = {
                    openSelectedMoon = true
                    viewModel.navigateTo(AppDestination.MOON_OBSERVATORY)
                },
                onOpenSettings = onOpenSettings,
                requestedDayKey = requestedDayKey,
                onOpenSelectedDayHandled = { requestedDayKey = null },
                onCreateRepetitions = viewModel::createAgendaRepetitions,
                onChangeSeries = viewModel::changeAgendaSeries
            )

            AppDestination.MOON_OBSERVATORY -> MoonObservatoryScreen(
                uiState = uiState,
                onStepDay = viewModel::stepSelectedDay,
                onJumpToToday = viewModel::jumpToToday,
                onSelectDate = viewModel::selectDate,
                onToggleHemisphere = viewModel::toggleHemisphere,
                onSetLunarAlertsEnabled = viewModel::setLunarAlertsEnabled,
                onOpenCalendar = { date ->
                    val targetDate = com.example.ui.CalendarNavigationTarget.from(uiState).select(date).date
                    requestedDayKey = targetDate.storageKey
                    viewModel.selectDate(targetDate)
                    viewModel.navigateTo(AppDestination.CALENDAR)
                },
                openSelectedMoon = openSelectedMoon,
                onOpenSelectedMoonHandled = { openSelectedMoon = false }
            )

            AppDestination.CLOCK -> ClockScreen(
                uiState = uiState,
                onSelectSubTab = viewModel::selectClockSubTab,
                onToggle24HourFormat = viewModel::toggle24HourFormat,
                onToggleWorldCity = viewModel::toggleWorldCity,
                onToggleStopwatch = viewModel::toggleStopwatch,
                onLapStopwatch = viewModel::lapStopwatch,
                onResetStopwatch = viewModel::resetStopwatch,
                onSelectTimerPreset = viewModel::selectTimerPresetSeconds,
                onSetCustomTimerDuration = viewModel::setCustomTimerDuration,
                onAdjustTimerSeconds = viewModel::adjustTimerSeconds,
                onToggleTimer = viewModel::toggleTimerStartPause,
                onResetTimer = viewModel::resetTimer,
                onTimerReachedZero = viewModel::onForegroundTimerReachedZero
            )

            AppDestination.CALCULATOR -> CalculatorScreen(
                uiState = uiState,
                onToggleRadiansMode = viewModel::toggleRadiansMode,
                onToggleInverseTrigMode = viewModel::toggleInverseTrigMode,
                onInputToken = viewModel::onCalculatorInput,
                onInsertLastAnswer = viewModel::onInsertLastAnswer,
                onClear = viewModel::onCalculatorClear,
                onBackspace = viewModel::onCalculatorBackspace,
                onEvaluate = viewModel::onCalculatorEvaluate,
                onUseHistoryItem = viewModel::useHistoryItem,
                onClearHistory = viewModel::clearHistory,
                onExpressionChanged = viewModel::onCalculatorExpressionChanged,
                onMemoryChange = viewModel::changeScientificMemory
            )
        }
    }
}
