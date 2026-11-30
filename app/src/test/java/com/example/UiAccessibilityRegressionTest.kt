package com.example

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
    fun settingsControlExistingStateAndAboutShowsActualVersion() {
        val vm = SeleniaViewModel()
        host.setContent { ApplicationTheme { SeleniaApp(viewModel = vm) } }
        compose.onNodeWithTag("open_settings").performClick()
        compose.onNodeWithTag("settings_format_24h").assertIsOn().performClick().assertIsOff()
        assertFalse(vm.uiState.value.is24HourFormat)
        compose.onNodeWithTag("settings_content").performScrollToNode(hasTestTag("open_about"))
        compose.onNodeWithTag("open_about").performClick()
        compose.onNodeWithTag("about_version").assertIsDisplayed()
        compose.onNodeWithText("Versión ${BuildConfig.VERSION_NAME} (código ${BuildConfig.VERSION_CODE})")
            .assertIsDisplayed()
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
