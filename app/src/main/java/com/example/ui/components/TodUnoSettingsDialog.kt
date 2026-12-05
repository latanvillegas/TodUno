package com.example.ui.components

import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.example.ui.AppDestination
import com.example.voice.VoiceAssistantDialog
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import com.example.domain.AppearanceMode
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.notifications.SeleniaAlertManager
import com.example.ui.SeleniaUiState
import com.example.ui.SeleniaViewModel

@Composable
internal fun TodUnoSettingsDialog(
    state: SeleniaUiState,
    viewModel: SeleniaViewModel,
    onDismiss: () -> Unit,
    inline: Boolean = false,
    modifier: Modifier = Modifier
) {
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var showVoice by rememberSaveable { mutableStateOf(false) }
    var showReset by rememberSaveable { mutableStateOf(false) }
    var resetInProgress by androidx.compose.runtime.remember { mutableStateOf(false) }
    var resetMessage by rememberSaveable { mutableStateOf(false) }
    var resetFailed by rememberSaveable { mutableStateOf(false) }
    val resetScope = rememberCoroutineScope()
    val body: @Composable () -> Unit = {
        BackHandler(enabled = inline && showAbout) { showAbout = false }
        if (showVoice) VoiceAssistantDialog(state, viewModel, startInSettings = true) { showVoice = false }
        if (showReset) {
            AlertDialog(
                onDismissRequest = { if (!resetInProgress) showReset = false },
                title = { Text(stringResource(R.string.reference_reset_title)) },
                text = { Text(stringResource(R.string.reference_reset_confirmation)) },
                confirmButton = {
                    TextButton(enabled = !resetInProgress, onClick = {
                        resetInProgress = true
                        resetScope.launch {
                            try {
                                viewModel.resetGeneralPreferences()
                                resetFailed = false
                                resetMessage = true
                                showReset = false
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                resetFailed = true
                                resetMessage = false
                                showReset = false
                            } finally {
                                resetInProgress = false
                            }
                        }
                    }, modifier = Modifier.testTag("confirm_reset_preferences")) {
                        Text(stringResource(R.string.reference_reset_title))
                    }
                },
                dismissButton = { TextButton(enabled = !resetInProgress, onClick = { showReset = false }) {
                    Text(stringResource(android.R.string.cancel))
                } }
            )
        }
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(if (showAbout) R.string.about_title else R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { if (showAbout) showAbout = false else onDismiss() }) {
                        Text(stringResource(R.string.dialog_done_button))
                    }
                }
                if (showAbout) {
                    PremiumDashboard(
                        modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding(),
                        tag = "about_dashboard",
                        allowTwoPane = false,
                        verticalPadding = 12.dp,
                        spacing = 12.dp
                    ) {
                        fullWidthItem("about_content") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReferenceTabs(listOf("Preferencias", "Acerca de"), 1,
                                    "settings_reference_tab") { if (it == 0) showAbout = false }
                                TodUnoAboutContent()
                            }
                        }
                        fullWidthItem("about_bottom_spacer") {
                            Spacer(Modifier.fillMaxWidth().height(48.dp).testTag("about_bottom_spacer"))
                        }
                    }
                } else {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                      val wide = referencePanelCount(maxWidth.value, LocalDensity.current.fontScale) == 5
                      PremiumDashboard(tag = "settings_content", horizontalPadding = 4.dp, referencePanels = true) {
                        fullWidthItem("settings_heading") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PremiumSectionHeader(stringResource(R.string.premium_settings_title), stringResource(R.string.premium_settings_subtitle))
                                ReferenceTabs(listOf("Preferencias", "Acerca de"), 0,
                                    "settings_reference_tab") { if (it == 1) showAbout = true }
                            }
                        }
                        mainPanelItem("settings_preferences") {
                          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SettingsSection(stringResource(R.string.premium_appearance)) {
                                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AppearanceMode.entries.forEach { mode ->
                                        val selected = mode == state.appearanceMode
                                        val label = stringResource(when (mode) {
                                            AppearanceMode.DARK -> R.string.premium_theme_dark
                                            AppearanceMode.LIGHT -> R.string.premium_theme_light
                                            AppearanceMode.SYSTEM -> R.string.premium_theme_system
                                        })
                                        Row(
                                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                                .clip(MaterialTheme.shapes.medium)
                                                .background(instrumentSurfaceBrush(
                                                    base = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                                    emphasized = selected))
                                                .border(instrumentSurfaceBorder(emphasized = selected), MaterialTheme.shapes.medium)
                                                .selectable(selected = selected, role = Role.RadioButton,
                                                    onClick = { viewModel.setAppearanceMode(mode) })
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                .testTag("appearance_" + mode.name.lowercase(java.util.Locale.ROOT)),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            RadioButton(selected = selected, onClick = null)
                                            Text(label, style = MaterialTheme.typography.bodyLarge,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                                        }
                                    }
                                }
                                Text("Automático: sigue el tema de Android. Claro: marfil. Oscuro: negro puro AMOLED.",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(stringResource(R.string.premium_calculator_theme_note),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            SettingsSection(stringResource(R.string.premium_feedback), MaterialTheme.colorScheme.secondary) {
                                SettingsToggle(stringResource(R.string.premium_animations), state.animationsEnabled,
                                    "settings_animations", viewModel::setAnimationsEnabled)
                                SettingsToggle(stringResource(R.string.premium_haptics), state.hapticsEnabled,
                                    "settings_haptics", viewModel::setHapticsEnabled)
                                Text(stringResource(R.string.premium_feedback_note), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            SettingsSection(stringResource(R.string.premium_settings_astronomy), MaterialTheme.colorScheme.secondary) {
                                Text(if (state.isNorthernHemisphere) "Hemisferio norte" else "Hemisferio sur",
                                    style = MaterialTheme.typography.bodyMedium)
                                Text(if (state.lunarAlertsEnabled) "Alertas lunares activadas" else "Alertas lunares desactivadas",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FilledTonalButton(onClick = {
                                    viewModel.navigateTo(AppDestination.MOON_OBSERVATORY)
                                    onDismiss()
                                }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .testTag("settings_open_moon")) { Text("Configurar en Luna") }
                            }
                            SettingsSection(stringResource(R.string.premium_settings_formats), MaterialTheme.colorScheme.primary) {
                                SettingsToggle(stringResource(R.string.settings_24h), state.is24HourFormat,
                                    "settings_format_24h") { if (it != state.is24HourFormat) viewModel.toggle24HourFormat() }
                                SettingsToggle(stringResource(R.string.settings_radians), state.isRadiansMode,
                                    "settings_radians") { if (it != state.isRadiansMode) viewModel.toggleRadiansMode() }
                            }
                            SettingsSection("Voz y asistente", MaterialTheme.colorScheme.secondary) {
                                Text("Asistente ligero para hora, fecha, Luna y cálculos. Reconocimiento local de Android, voz básica integrada y motores externos opcionales.",
                                    style = MaterialTheme.typography.bodySmall)
                                FilledTonalButton(onClick = { showVoice = true },
                                    modifier = Modifier.fillMaxWidth().testTag("settings_voice_assistant")) { Text("Abrir asistente y ajustes de voz") }
                            }
                            SettingsSection("Calendario y festividades", MaterialTheme.colorScheme.secondary) {
                                val (options, changeOptions) = rememberFestivityOptions()
                                CalendarCountrySelector(options.countryCode) { code ->
                                    changeOptions(options.copy(countryCode = code, countryCatalog = null))
                                }
                                SettingsToggle("Feriados nacionales", options.holidays, "fest_holidays") { changeOptions(options.copy(holidays = it)) }
                                SettingsToggle("Celebraciones culturales", options.cultural, "fest_cultural") { changeOptions(options.copy(cultural = it)) }
                                SettingsToggle("Fechas internacionales", options.international, "fest_international") { changeOptions(options.copy(international = it)) }
                                SettingsToggle("Celebraciones religiosas", options.religious, "fest_religious") { changeOptions(options.copy(religious = it)) }
                                SettingsToggle("Indicadores de notas personales", options.personal, "fest_personal") { changeOptions(options.copy(personal = it)) }
                                Text(calendarCatalogStatus(options, state.selectedDate.year),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            SettingsSection(stringResource(R.string.premium_settings_information), MaterialTheme.colorScheme.tertiary) {
                                Text(stringResource(R.string.premium_settings_local_data), style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LocalTransferPanel(state, viewModel)
                                if (!wide) TextButton(onClick = { showAbout = true }, modifier = Modifier.testTag("open_about")) {
                                    Text(stringResource(R.string.about_title))
                                }
                                OutlinedButton(onClick = { showReset = true }, enabled = !resetInProgress,
                                    modifier = Modifier.fillMaxWidth().testTag("reset_preferences")) {
                                    Text(stringResource(R.string.reference_reset_title), color = MaterialTheme.colorScheme.error)
                                }
                                if (resetMessage) Text(stringResource(R.string.reference_reset_success),
                                    color = MaterialTheme.colorScheme.secondary)
                                if (resetFailed) Text(stringResource(R.string.reference_reset_error),
                                    color = MaterialTheme.colorScheme.error)
                            }
                          }
                        }
                        if (wide) sidePanelItem("settings_about") { TodUnoAboutContent() }
                      }
                    }
                }
            }
        }
    }
    if (inline) Box(modifier) { body() }
    else Dialog(
        onDismissRequest = { if (showAbout) showAbout = false else onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) { body() }
}


@Composable
private fun SettingsSection(title: String, accent: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit) {
    CosmicReferenceCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.width(4.dp).height(26.dp).clip(MaterialTheme.shapes.extraSmall).background(accent))
                Text(title, style = MaterialTheme.typography.titleLarge, color = accent,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).semantics { heading() })
            }
            content()
        }
    }
}

@Composable
private fun SettingsToggle(label: String, checked: Boolean, tag: String, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(instrumentSurfaceBrush(accent = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
            .border(instrumentSurfaceBorder(), MaterialTheme.shapes.medium)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 12.dp, vertical = 8.dp).testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun AboutLink(label: String, tag: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text("↗", color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clearAndSetSemantics {})
        }
    }
}

@Composable
private fun TodUnoAboutContent() {
    val uriHandler = LocalUriHandler.current
    var linkFailed by rememberSaveable { mutableStateOf(false) }
    fun openLink(url: String) {
        linkFailed = runCatching { uriHandler.openUri(url) }.isFailure
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CosmicReferenceCard(modifier = Modifier.fillMaxWidth().testTag("about_identity"), rgbHighlight = true) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AdaptiveHeroPair(
                    first = {
                        Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null,
                            modifier = Modifier.size(120.dp))
                    },
                    second = {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                                Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp).testTag("about_version"))
                            }
                            Text(stringResource(R.string.subtitle_observatory),
                                style = MaterialTheme.typography.bodyMedium)
                            Text(stringResource(R.string.about_repository_label),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                )
            }
        }
        val project: @Composable () -> Unit = {
            SettingsSection("Proyecto y soporte") {
                AboutLink(stringResource(R.string.about_source), "about_source") {
                    openLink("https://github.com/latanvillegas/TodUno")
                }
                AboutLink(stringResource(R.string.premium_changelog), "about_changelog") {
                    openLink("https://github.com/latanvillegas/TodUno/blob/main/CHANGELOG.md")
                }
                AboutLink(stringResource(R.string.about_support), "about_support") {
                    openLink("https://github.com/latanvillegas/TodUno/issues")
                }
                AboutLink(stringResource(R.string.about_privacy), "about_privacy") {
                    openLink("https://github.com/latanvillegas/TodUno/blob/main/docs/PRIVACY_POLICY.md")
                }
                AboutLink(stringResource(R.string.about_documentation), "about_documentation") {
                    openLink("https://github.com/latanvillegas/TodUno/tree/main/docs")
                }
            }
        }
        val credits: @Composable () -> Unit = {
            SettingsSection(stringResource(R.string.about_credits_title), MaterialTheme.colorScheme.tertiary) {
                Text("Tecnología y cálculo", style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.testTag("about_credits").semantics { heading() })
                Text(stringResource(R.string.about_credits_stack), style = MaterialTheme.typography.bodySmall)
                Text("Astronomy Engine v2.1.19 · Don Cross · MIT", style = MaterialTheme.typography.bodyMedium)
                AboutLink("Código y licencia de Astronomy Engine", "about_astronomy_engine") {
                    openLink("https://github.com/cosinekitty/astronomy")
                }
                AboutLink(stringResource(R.string.about_credits_androidx), "about_androidx") {
                    openLink("https://developer.android.com/jetpack/androidx")
                }
                AboutLink(stringResource(R.string.about_credits_kotlin), "about_kotlin") {
                    openLink("https://github.com/JetBrains/kotlin")
                }
                AboutLink(stringResource(R.string.about_credits_coroutines), "about_coroutines") {
                    openLink("https://github.com/Kotlin/kotlinx.coroutines")
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Astronomía y recursos lunares", style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { heading() })
                Text("Textura y relieve lunar visual: NASA Scientific Visualization Studio, Ernie Wright; equipos LRO/LROC y LOLA. Recursos distribuidos por physics-lab. Sin patrocinio de NASA.",
                    style = MaterialTheme.typography.bodySmall)
                AboutLink("NASA CGI Moon Kit", "about_nasa") {
                    openLink("https://svs.gsfc.nasa.gov/4720/")
                }
                AboutLink("Procedencia de la textura derivada", "about_lunar_texture") {
                    openLink("https://github.com/MaxwellLee/physics-lab/blob/71807f8e5f3f8cfd29630ea46e4cf00d15693bc5/assets/textures/SOURCES.md")
                }
                AboutLink(stringResource(R.string.about_credits_solar), "about_solar_reference") {
                    openLink("https://aa.usno.navy.mil/faq/sun_approx")
                }
            }
        }
        val legal: @Composable () -> Unit = {
            SettingsSection(stringResource(R.string.about_license_title)) {
                Column(Modifier.testTag("about_license"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.about_license_unassigned), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.about_notices_pending), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("about_final_notice"))
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 680.dp && LocalDensity.current.fontScale <= 1.15f) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        project()
                        legal()
                    }
                    Column(Modifier.weight(1f)) { credits() }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    project()
                    credits()
                    legal()
                }
            }
        }
        if (linkFailed) Text(stringResource(R.string.about_link_error), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
internal fun TodUnoQuickSettings(state: SeleniaUiState, viewModel: SeleniaViewModel, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        if (granted) viewModel.setLunarAlertsEnabled(true)
    }
    SettingsSection(stringResource(R.string.reference_quick_settings)) {
        SettingsToggle(stringResource(R.string.settings_hemisphere), state.isNorthernHemisphere,
            "quick_hemisphere") { if (it != state.isNorthernHemisphere) viewModel.toggleHemisphere() }
        SettingsToggle(stringResource(R.string.settings_24h), state.is24HourFormat,
            "quick_24h") { if (it != state.is24HourFormat) viewModel.toggle24HourFormat() }
        SettingsToggle(stringResource(R.string.settings_radians), state.isRadiansMode,
            "quick_radians") { if (it != state.isRadiansMode) viewModel.toggleRadiansMode() }
        SettingsToggle(stringResource(R.string.settings_lunar_alerts), state.lunarAlertsEnabled,
            "quick_alerts") { enabled ->
            permissionDenied = false
            if (enabled && Build.VERSION.SDK_INT >= 33 &&
                !SeleniaAlertManager.hasNotificationPermission(context)) {
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else viewModel.setLunarAlertsEnabled(enabled)
        }
        if (permissionDenied) Text(stringResource(R.string.settings_notification_denied),
            color = MaterialTheme.colorScheme.error)
        TextButton(onClick = onOpenSettings, modifier = Modifier.testTag("quick_open_settings")) {
            Text(stringResource(R.string.settings_title))
        }
    }
}
