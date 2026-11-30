package com.example

import android.content.ComponentName
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Shadows

/**
 * Host Compose in a simulated Activity registered only in the test process.
 * AGP release host tests do not merge the debug ui-test-manifest into the app.
 * Database, backup and bitmap tests need no Activity at all.
 */
internal class ReleaseComposeHost : AutoCloseable {
    private var scenario: ActivityScenario<ComponentActivity>? = null

    fun setContent(content: @Composable () -> Unit) {
        check(scenario == null) { "Compose host already launched" }
        val context = ApplicationProvider.getApplicationContext<Context>()
        val component = ComponentName(context, ComponentActivity::class.java)
        val packageManager = Shadows.shadowOf(context.packageManager)
        packageManager.addActivityIfNotPresent(component)
        val activity = ActivityScenario.launch(ComponentActivity::class.java)
        scenario = activity
        activity.onActivity { it.setContent(content = content) }
    }

    override fun close() {
        val activity = scenario
        scenario = null
        activity?.close()
    }
}
