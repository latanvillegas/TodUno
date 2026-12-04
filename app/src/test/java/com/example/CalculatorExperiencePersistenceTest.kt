package com.example

import android.content.Context
import com.example.ui.screens.CalculatorExperience
import com.example.ui.screens.CalculatorExperienceStore
import com.example.ui.screens.CalculatorFinish
import com.example.ui.screens.CalculatorHaptics
import com.example.ui.screens.CalculatorSound
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24])
class CalculatorExperiencePersistenceTest {
    @Test fun preferencesRoundTripOnMinimumSupportedSdk() {
        val prefs = RuntimeEnvironment.getApplication().getSharedPreferences(
            "calculator_experience_regression", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        try {
            assertEquals(CalculatorExperience(), CalculatorExperienceStore.read(prefs))
            val selected = CalculatorExperience(CalculatorFinish.EMERALD, CalculatorSound.GLASS,
                CalculatorHaptics.MECHANICAL, tilt = true, lite = true)
            CalculatorExperienceStore.save(prefs, selected)
            assertEquals(selected, CalculatorExperienceStore.read(prefs))
            prefs.edit().putString("finish", "FUTURE_VERSION").commit()
            assertEquals(CalculatorFinish.ORIGINAL, CalculatorExperienceStore.read(prefs).finish)
            CalculatorExperienceStore.save(prefs, CalculatorExperience())
            assertEquals(CalculatorExperience(), CalculatorExperienceStore.read(prefs))
        } finally { prefs.edit().clear().commit() }
    }
}
