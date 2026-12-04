package com.example

import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.SeleniaViewModel
import com.example.ui.theme.ApplicationTheme
import com.example.ui.theme.CalculatorTheme
import com.example.ui.theme.LocalEnterpriseRgb
import com.example.ui.theme.LocalCalculatorTheme
import com.example.ui.theme.LocalInstrumentDepth
import com.example.ui.theme.InstrumentTheme
import com.example.ui.theme.CosmicLightColorScheme
import com.example.ui.theme.LunarGold
import com.example.domain.AppearanceMode
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import org.junit.Assert.assertFalse
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h900dp")
class UiAccessibilityRegressionTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val host = ReleaseComposeHost()

    @After
    fun closeHost() = host.close()

    @Test
    fun calculatorRetainsLegacyPrimaryAndDisablesEnterpriseRgb() {
        host.setContent {
            ApplicationTheme(mode = AppearanceMode.DARK) {
                Column {
                    Text(if (LocalEnterpriseRgb.current) "enterprise_rgb_on" else "enterprise_rgb_off")
                    CalculatorTheme {
                        Text(if (!LocalEnterpriseRgb.current && LocalCalculatorTheme.current &&
                            MaterialTheme.colorScheme.primary == LunarGold)
                            "calculator_isolated" else "calculator_palette_changed")
                    }
                }
            }
        }
        compose.onNodeWithText("enterprise_rgb_off").assertIsDisplayed()
        compose.onNodeWithText("calculator_isolated").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w400dp-h900dp-notnight")
    fun instrumentDepthDoesNotLeakIntoCalculatorInEitherAppearance() {
        host.setContent {
            Column {
                for (mode in listOf(AppearanceMode.DARK, AppearanceMode.LIGHT, AppearanceMode.SYSTEM)) {
                    ApplicationTheme(mode = mode) {
                        InstrumentTheme {
                            Text(if (LocalInstrumentDepth.current) "instrument_${mode.name}" else "instrument_missing")
                            CalculatorTheme {
                                val expectedPrimary = if (mode == AppearanceMode.DARK) LunarGold
                                    else CosmicLightColorScheme.primary
                                Text(if (!LocalInstrumentDepth.current && LocalCalculatorTheme.current &&
                                    MaterialTheme.colorScheme.primary == expectedPrimary)
                                    "calculator_${mode.name}" else "calculator_changed")
                            }
                        }
                    }
                }
            }
        }
        for (mode in listOf(AppearanceMode.DARK, AppearanceMode.LIGHT, AppearanceMode.SYSTEM)) {
            compose.onNodeWithText("instrument_${mode.name}").assertIsDisplayed()
            compose.onNodeWithText("calculator_${mode.name}").assertIsDisplayed()
        }
    }

    @Test
    fun settingsControlExistingStateAndAboutShowsActualVersion() {
        val vm = SeleniaViewModel()
        host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
        compose.onNodeWithTag("open_settings").performClick()
        compose.onNodeWithTag("settings_content").performScrollToNode(hasTestTag("settings_format_24h"))
        compose.onNodeWithTag("settings_format_24h").performScrollTo().assertIsOn().performClick().assertIsOff()
        assertFalse(vm.uiState.value.is24HourFormat)
        compose.onNodeWithTag("settings_content").performScrollToNode(hasTestTag("open_about"))
        compose.onNodeWithTag("open_about").performScrollTo().performClick()
        compose.onNodeWithTag("about_dashboard").performScrollToNode(hasTestTag("about_version"))
        compose.onNodeWithTag("about_version").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Versión ${BuildConfig.VERSION_NAME} (código ${BuildConfig.VERSION_CODE})")
            .assertIsDisplayed()
        for (tag in listOf("about_source", "about_privacy", "about_credits", "about_nasa", "about_license")) {
            compose.onNodeWithTag("about_dashboard").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).assertExists()
        }
        compose.onNodeWithTag("about_dashboard").performScrollToNode(hasTestTag("about_bottom_spacer"))
        compose.onNodeWithTag("about_bottom_spacer").assertIsDisplayed()
        compose.onNodeWithTag("about_final_notice").assertIsDisplayed()
    }

    @Test
    fun appearanceAndFeedbackControlsUpdateRealState() {
        val vm = SeleniaViewModel()
        host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
        compose.onNodeWithTag("open_settings").performClick()
        compose.onNodeWithTag("settings_content").performScrollToNode(hasTestTag("appearance_light"))
        compose.onNodeWithTag("appearance_light").performScrollTo().performClick().assertIsSelected()
        org.junit.Assert.assertEquals(com.example.domain.AppearanceMode.LIGHT, vm.uiState.value.appearanceMode)
        compose.onNodeWithTag("settings_content").performScrollToNode(hasTestTag("settings_animations"))
        compose.onNodeWithTag("settings_animations").performScrollTo().assertIsOn().performClick().assertIsOff()
        compose.onNodeWithTag("settings_content").performScrollToNode(hasTestTag("settings_haptics"))
        compose.onNodeWithTag("settings_haptics").performScrollTo().assertIsOn().performClick().assertIsOff()
        assertFalse(vm.uiState.value.animationsEnabled)
        assertFalse(vm.uiState.value.hapticsEnabled)
    }

    @Test
    fun converterTabPerformsActualCalculation() {
        val vm = SeleniaViewModel()
        host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
        compose.onNodeWithTag("nav_tab_calculator").performClick()
        compose.onNodeWithTag("calculator_dashboard").performScrollToNode(hasTestTag("calculator_reference_tab_2"))
        compose.onNodeWithTag("calculator_reference_tab_2").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithTag("calculator_dashboard").performScrollToNode(hasTestTag("converter_value"))
        compose.onNodeWithTag("converter_value").performScrollTo().performTextReplacement("2.5")
        compose.onNodeWithTag("converter_result").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("2500 m").assertIsDisplayed()
        compose.onNodeWithTag("calculator_dashboard").performScrollToNode(hasTestTag("calculator_reference_tab_0"))
        compose.onNodeWithTag("calculator_reference_tab_0").performScrollTo().performClick()
        compose.onNodeWithTag("calculator_dashboard").performScrollToNode(hasTestTag("calc_result_display"))
        compose.onNodeWithTag("calc_result_display").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun settingsOwnBackupAndCalendarLinksToIt() {
        val vm = SeleniaViewModel()
        host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
        compose.onNodeWithTag("calendar_reference_tab_2").assertDoesNotExist()
        compose.onNodeWithTag("calendar_screen_list").performScrollToNode(hasTestTag("calendar_open_data_settings"))
        compose.onNodeWithTag("calendar_open_data_settings").performScrollTo().performClick()
        compose.onNodeWithTag("settings_content").performScrollToNode(hasTestTag("export_backup_button"))
        compose.onNodeWithTag("export_backup_button").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("import_backup_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun calendarAndMoonShareSelectedDateAcrossNavigation() {
        val vm = SeleniaViewModel()
        val date = com.example.domain.SimpleDate(2026, 12, 3)
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = context.getSharedPreferences("toduno_calendar_ui", android.content.Context.MODE_PRIVATE)
        prefs.edit().remove("view_mode").commit()
        try {
            vm.selectDate(date)
            host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
            compose.onNodeWithTag("calendar_screen_list").performScrollToNode(hasTestTag("calendar_open_moon"))
            compose.onNodeWithTag("calendar_open_moon").performScrollTo().performClick()
            compose.onNodeWithTag("moon_observatory_list").performScrollToNode(hasTestTag("moon_open_calendar"))
            compose.onNodeWithTag("moon_open_calendar").performScrollTo().performClick()
            compose.waitForIdle()
            assertEquals(date, vm.uiState.value.selectedDate)
            assertEquals(com.example.ui.AppDestination.CALENDAR, vm.uiState.value.currentDestination)
            assertEquals("DAY", prefs.getString("view_mode", null))
            compose.onNodeWithTag("calendar_screen_list").performScrollToNode(hasTestTag("calendar_period_next"))
            compose.onNodeWithTag("calendar_period_next").assertIsDisplayed()
        } finally { prefs.edit().remove("view_mode").commit() }
    }

    @Test
    fun calendarViewSelectorShowsSixModesAndSavesSelection() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = context.getSharedPreferences("toduno_calendar_ui", android.content.Context.MODE_PRIVATE)
        prefs.edit().remove("view_mode").commit()
        val vm = SeleniaViewModel()
        try {
            host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
            val expected = listOf("day", "week", "month", "month_and_day", "year", "agenda")
            for (mode in expected) {
                compose.onNodeWithTag("calendar_screen_list").performScrollToNode(hasTestTag("calendar_view_selector"))
                compose.onNodeWithTag("calendar_view_selector").performScrollTo().performClick()
                for (option in expected) compose.onNodeWithTag("calendar_view_$option").assertExists()
                compose.onNodeWithTag("calendar_view_$mode").performScrollTo().performClick()
                compose.waitForIdle()
                assertEquals(mode.uppercase(java.util.Locale.ROOT), prefs.getString("view_mode", null))
                when (mode) {
                    "day", "week", "year" -> {
                        compose.onNodeWithTag("calendar_screen_list").performScrollToNode(hasTestTag("calendar_period_next"))
                        compose.onNodeWithTag("calendar_period_next").assertIsDisplayed()
                    }
                    "month" -> {
                        compose.onNodeWithTag("calendar_screen_list").performScrollToNode(hasTestTag("calendar_open_selected_day"))
                        compose.onNodeWithTag("calendar_open_selected_day").assertIsDisplayed()
                    }
                    "month_and_day" -> {
                        compose.onNodeWithTag("calendar_screen_list").performScrollToNode(hasTestTag("calendar_month_grid"))
                        compose.onNodeWithTag("calendar_month_grid").assertIsDisplayed()
                    }
                    "agenda" -> compose.onNodeWithText("No hay eventos registrados").assertExists()
                }
            }
        } finally {
            prefs.edit().remove("view_mode").commit()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1200dp-h1000dp")
    fun clockDialChoiceSurvivesNavigation() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = com.example.ui.screens.ClockDialVisibilityStore.preferences(context)
        prefs.edit().clear().commit()
        try {
            val vm = SeleniaViewModel()
            host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
            compose.onNodeWithTag("nav_tab_clock").performClick()
            compose.onNodeWithTag("world_clock_list").performScrollToNode(hasTestTag("analog_astronomical_clock"))
            compose.onNodeWithTag("analog_astronomical_clock").assertExists()
            compose.onNodeWithTag("toggle_analog_clock").performScrollTo()
            val dialCenter = compose.onNodeWithTag("toggle_analog_clock").fetchSemanticsNode().boundsInRoot.center
            val titleCenter = compose.onNodeWithTag("clock_local_heading").fetchSemanticsNode().boundsInRoot.center
            val formatCenter = compose.onNodeWithTag("toggle_clock_format_chip").fetchSemanticsNode().boundsInRoot.center
            assertEquals(titleCenter.y, dialCenter.y, 2f)
            assertEquals(formatCenter.y, dialCenter.y, 2f)
            assertTrue(titleCenter.x < dialCenter.x && dialCenter.x < formatCenter.x)
            compose.onNodeWithTag("toggle_analog_clock").performClick()
            compose.onNodeWithTag("analog_astronomical_clock").assertDoesNotExist()
            compose.onNodeWithTag("clock_subtab_stopwatch").performClick()
            compose.onNodeWithTag("clock_subtab_world").performClick()
            compose.onNodeWithTag("world_clock_list").performScrollToNode(hasTestTag("toggle_analog_clock"))
            compose.onNodeWithTag("analog_astronomical_clock").assertDoesNotExist()
            compose.onNodeWithTag("toggle_analog_clock").performScrollTo().performClick()
            compose.onNodeWithTag("analog_astronomical_clock").assertExists()
            assertEquals(true, com.example.ui.screens.ClockDialVisibilityStore.read(prefs))
        } finally { prefs.edit().clear().commit() }
    }

    @Test
    fun clockSeparatesAlarmAndAstronomyPages() {
        val vm = SeleniaViewModel()
        host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
        compose.onNodeWithTag("nav_tab_clock").performClick()
        compose.onNodeWithTag("clock_subtab_world").assertIsSelected()
        compose.onNodeWithTag("clock_subtab_alarm").performClick().assertIsSelected()
        compose.onNodeWithTag("clock_alarm_list").performScrollToNode(hasTestTag("new_recurring_alarm"))
        compose.onNodeWithTag("new_recurring_alarm").assertExists()
        compose.onNodeWithTag("clock_subtab_astronomy").performClick().assertIsSelected()
        compose.onNodeWithTag("clock_astronomy_list").performScrollToNode(hasTestTag("digital_clock_display"))
        compose.onNodeWithTag("digital_clock_display").assertIsDisplayed()
        compose.onNodeWithTag("clock_subtab_stopwatch").performClick().assertIsSelected()
        compose.onNodeWithTag("stopwatch_content_list").performScrollToNode(hasTestTag("stopwatch_start_pause_button"))
        compose.onNodeWithTag("stopwatch_start_pause_button").assertIsDisplayed()
        compose.onNodeWithTag("clock_subtab_timer").performClick().assertIsSelected()
        compose.onNodeWithTag("timer_content_list").performScrollToNode(hasTestTag("timer_start_pause_button"))
        compose.onNodeWithTag("timer_start_pause_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun countrySelectorSearchPersistsChoiceWithoutChangingOtherPreferences() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = context.getSharedPreferences("toduno_calendar_ui", android.content.Context.MODE_PRIVATE)
        val previous = prefs.getString("fest_country", null)
        val previousHoliday = prefs.getBoolean("fest_holidays", true)
        prefs.edit().putString("fest_country", "PE").commit()
        try {
            host.setContent {
                ApplicationTheme {
                    val (options, update) = com.example.ui.components.rememberFestivityOptions()
                    com.example.ui.components.CalendarCountrySelector(options.countryCode) { code ->
                        update(options.copy(countryCode = code, countryCatalog = null))
                    }
                }
            }
            compose.onNodeWithTag("calendar_country_selector").performClick()
            compose.onNodeWithTag("calendar_country_panel").assertExists()
            compose.onNodeWithTag("calendar_country_search").performTextReplacement("no-such-country-123")
            compose.onNodeWithTag("calendar_country_empty").assertExists()
            compose.onNodeWithTag("calendar_country_search").performTextReplacement("Mexico")
            compose.onNodeWithTag("calendar_country_MX").performClick()
            compose.waitForIdle()
            assertEquals("MX", prefs.getString("fest_country", null))
            assertEquals(previousHoliday, prefs.getBoolean("fest_holidays", true))
            compose.onNodeWithTag("calendar_country_panel").assertDoesNotExist()
            compose.onNodeWithTag("calendar_country_selector").performClick()
            compose.onNodeWithTag("calendar_country_search").performTextReplacement("España")
            compose.onNodeWithTag("calendar_country_ES").performClick()
            compose.waitForIdle()
            assertEquals("ES", prefs.getString("fest_country", null))
            compose.onNodeWithTag("calendar_country_panel").assertDoesNotExist()
            assertEquals(previousHoliday, prefs.getBoolean("fest_holidays", true))
        } finally {
            val edit = prefs.edit()
            if (previous == null) edit.remove("fest_country") else edit.putString("fest_country", previous)
            edit.commit()
        }
    }

    @Test
    fun calendarKeepsDayNotesEditorInNotesTabOnly() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = context.getSharedPreferences("toduno_calendar_ui", android.content.Context.MODE_PRIVATE)
        val previous = prefs.getString("view_mode", null)
        prefs.edit().putString("view_mode", "MONTH_AND_DAY").commit()
        val vm = SeleniaViewModel()
        val selected = com.example.domain.SimpleDate(2026, 12, 4)
        try {
            vm.selectDate(selected)
            host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
            compose.onNodeWithTag("calendar_country_status").assertDoesNotExist()
            compose.onNodeWithText("Vista del calendario").assertDoesNotExist()
            compose.onNodeWithTag("calendar_screen_list").performScrollToNode(hasTestTag("calendar_selected_date_summary"))
            compose.onNodeWithTag("calendar_selected_date_summary").assertExists()
            compose.onNodeWithTag("calendar_notes_day_panel").assertDoesNotExist()
            compose.onNodeWithTag("calendar_screen_list").performScrollToNode(hasTestTag("calendar_reference_tab_1"))
            compose.onNodeWithTag("calendar_reference_tab_1").performClick()
            compose.onNodeWithTag("calendar_view_selector").assertDoesNotExist()
            compose.onNodeWithTag("calendar_screen_list").performScrollToNode(hasTestTag("toggle_add_note_button"))
            compose.onNodeWithTag("calendar_notes_day_panel").assertExists()
            compose.onNodeWithTag("toggle_add_note_button").performScrollTo().performClick()
            compose.onNodeWithTag("calendar_note_input").performScrollTo().assertIsDisplayed()
            assertEquals(selected, vm.uiState.value.selectedDate)
            assertEquals("MONTH_AND_DAY", prefs.getString("view_mode", null))
        } finally {
            val edit = prefs.edit()
            if (previous == null) edit.remove("view_mode") else edit.putString("view_mode", previous)
            edit.commit()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h1200dp")
    fun wideCalendarAlignsViewSelectorWithTabs() {
        val vm = SeleniaViewModel()
        host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
        compose.onNodeWithTag("calendar_header_row").assertExists()
        val tab = compose.onNodeWithTag("calendar_reference_tab_0").fetchSemanticsNode().boundsInRoot
        val selector = compose.onNodeWithTag("calendar_view_selector").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(selector.left >= tab.right)
        org.junit.Assert.assertTrue(kotlin.math.abs(selector.center.y - tab.center.y) <= 8f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h1200dp-notnight")
    fun navigationRailUsesPureBlackAndIvoryAcrossThemes() = assertNavigationRailThemes(CosmicLightColorScheme.background)

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h1200dp-night")
    fun navigationRailAutomaticFollowsDarkSystem() = assertNavigationRailThemes(Color.Black)

    private fun assertNavigationRailThemes(systemBackground: Color) {
        val vm = SeleniaViewModel()
        vm.setAppearanceMode(AppearanceMode.DARK)
        host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
        fun assertRailColor(expected: Color) {
            compose.waitForIdle()
            val node = compose.onNodeWithTag("main_navigation_rail").fetchSemanticsNode()
            assertEquals(expected, node.config[NavigationRailBackgroundKey])
        }
        assertRailColor(Color.Black)
        compose.runOnIdle { vm.setAppearanceMode(AppearanceMode.LIGHT) }
        assertRailColor(CosmicLightColorScheme.background)
        compose.runOnIdle { vm.setAppearanceMode(AppearanceMode.SYSTEM) }
        assertRailColor(systemBackground)
        compose.onNodeWithTag("nav_tab_calculator").performClick()
        assertRailColor(systemBackground)
        compose.runOnIdle { vm.setAppearanceMode(AppearanceMode.LIGHT) }
        assertRailColor(CosmicLightColorScheme.background)
        compose.runOnIdle { vm.setAppearanceMode(AppearanceMode.DARK) }
        assertRailColor(Color.Black)
    }

    @Test
    fun calendarDisplaysLunarAgeInDaysHoursAndMinutes() {
        val vm = SeleniaViewModel()
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = context.getSharedPreferences("toduno_calendar_ui", android.content.Context.MODE_PRIVATE)
        val previous = prefs.getString("view_mode", null)
        prefs.edit().putString("view_mode", "MONTH_AND_DAY").commit()
        try {
            vm.selectDate(com.example.domain.SimpleDate(2026, 12, 4))
            val expected = com.example.ui.components.formatLunarAge(vm.uiState.value.selectedDayLunarInfo.lunarAgeDays)
            host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
            compose.onNodeWithTag("calendar_screen_list").performScrollToNode(hasTestTag("calendar_selected_lunar_age"))
            compose.onNodeWithTag("calendar_selected_lunar_age").assertTextEquals(expected)
            org.junit.Assert.assertTrue(Regex("[0-9]+ d [0-9]+ h [0-9]+ min de edad lunar").matches(expected))
        } finally {
            val edit = prefs.edit()
            if (previous == null) edit.remove("view_mode") else edit.putString("view_mode", previous)
            edit.commit()
        }
    }

    @Test
    fun upcomingPhaseDatesAreOwnedByCalendarNotMoon() {
        val vm = SeleniaViewModel()
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = context.getSharedPreferences("toduno_calendar_ui", android.content.Context.MODE_PRIVATE)
        prefs.edit().remove("view_mode").commit()
        try {
            val date = com.example.domain.SimpleDate(2026, 12, 3)
            vm.selectDate(date)
            val phases = vm.uiState.value.upcomingMajorPhases
            assertEquals(4, phases.size)
            host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
            compose.onNodeWithTag("calendar_screen_list").performScrollToNode(hasTestTag("calendar_upcoming_phases"))
            compose.onNodeWithTag("calendar_upcoming_phases").assertExists()
            for (phase in phases) {
                compose.onNodeWithTag("calendar_upcoming_phase_" + phase.date.storageKey).assertExists()
            }
            val next = phases.last().date
            compose.onNodeWithTag("calendar_upcoming_phase_" + next.storageKey).performScrollTo().performClick()
            compose.waitForIdle()
            assertEquals(next, vm.uiState.value.selectedDate)
            compose.onNodeWithTag("nav_tab_moon").performClick()
            compose.onNodeWithTag("calendar_upcoming_phases").assertDoesNotExist()
            compose.onNodeWithTag("upcoming_phase_" + next.storageKey).assertDoesNotExist()
            compose.onNodeWithTag("moon_reference_tab_1").performScrollTo().performClick()
            compose.onNodeWithTag("upcoming_phase_" + next.storageKey).assertDoesNotExist()
        } finally { prefs.edit().remove("view_mode").commit() }
    }

    @Test
    fun selectedCalendarDayExposesSelectionSemantics() {
        val vm = SeleniaViewModel()
        val selectedTag = "calendar_day_${vm.uiState.value.selectedDate.storageKey}"
        host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
        compose.onNodeWithTag("calendar_screen_list").performScrollToNode(hasTestTag(selectedTag))
        compose.onNodeWithTag(selectedTag).assertIsSelected()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1200dp-h1000dp")
    fun premiumCalculatorKeysPreserveArithmeticAndBackspace() {
        val vm = SeleniaViewModel()
        host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
        compose.onNodeWithTag("nav_tab_calculator").performClick()
        for (tag in listOf("key_clear", "key_2", "key_plus", "key_4", "key_backspace", "key_3", "key_equals")) {
            compose.onNodeWithTag("calculator_dashboard").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performScrollTo().performClick()
        }
        compose.runOnIdle { assertEquals("5", vm.uiState.value.liveResultPreview) }
        compose.onNodeWithTag("calculator_dashboard").performScrollToNode(hasTestTag("calc_result_display"))
        compose.onNodeWithTag("calc_result_display").performScrollTo().assertTextEquals("= 5")
        compose.onNodeWithTag("calc_result_display").performClick()
        compose.runOnIdle { assertEquals("5", vm.uiState.value.liveResultPreview) }
        // Confirmation must work even when the already-previewed value is unchanged.
        compose.onNodeWithTag("calculator_dashboard").performScrollToNode(hasTestTag("key_equals"))
        compose.onNodeWithTag("key_equals").performScrollTo().performClick()
        compose.onNodeWithTag("calculator_dashboard").performScrollToNode(hasTestTag("calc_result_display"))
        compose.onNodeWithTag("calc_result_display").performScrollTo().assertTextEquals("= 5")
        compose.runOnIdle { assertEquals("5", vm.uiState.value.liveResultPreview) }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1200dp-h1000dp")
    fun expandedCalculatorShowsKeypadAndHistory() {
        val vm = SeleniaViewModel()
        host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
        compose.onNodeWithTag("nav_tab_calculator").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("calculator_dashboard").performScrollToNode(hasTestTag("calc_keypad_panel"))
        compose.onNodeWithTag("calc_keypad_panel").assertIsDisplayed()
        compose.onNodeWithTag("calc_history_panel").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1000dp-h900dp")
    fun wideNavigationRetainsSettingsAndFourModules() {
        val vm = SeleniaViewModel()
        host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
        for (tag in listOf("nav_tab_calendar", "nav_tab_moon", "nav_tab_clock", "nav_tab_calculator", "open_settings")) {
            compose.onNodeWithTag(tag).assertIsDisplayed()
        }
    }
}
