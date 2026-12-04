package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.ClockDialVisibilityStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24])
class ClockDialVisibilityTest {
    @Test fun visibleByDefaultAndBothChoicesPersist() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ClockDialVisibilityStore.preferences(context)
        prefs.edit().clear().commit()
        try {
            assertTrue(ClockDialVisibilityStore.read(prefs))
            ClockDialVisibilityStore.save(prefs, false)
            assertFalse(ClockDialVisibilityStore.read(ClockDialVisibilityStore.preferences(context)))
            ClockDialVisibilityStore.save(prefs, true)
            assertTrue(ClockDialVisibilityStore.read(ClockDialVisibilityStore.preferences(context)))
        } finally {
            prefs.edit().clear().commit()
        }
    }
}
