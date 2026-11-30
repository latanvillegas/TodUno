package com.example.ui.components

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
    onDismiss: () -> Unit
) {
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        if (granted) viewModel.setLunarAlertsEnabled(true)
    }
    if (showAbout) {
        TodUnoAboutDialog(onDismiss = { showAbout = false })
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()).testTag("settings_content"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SettingsToggle(stringResource(R.string.settings_hemisphere), state.isNorthernHemisphere,
                    "settings_northern_hemisphere") { if (it != state.isNorthernHemisphere) viewModel.toggleHemisphere() }
                SettingsToggle(stringResource(R.string.settings_24h), state.is24HourFormat,
                    "settings_format_24h") { if (it != state.is24HourFormat) viewModel.toggle24HourFormat() }
                SettingsToggle(stringResource(R.string.settings_radians), state.isRadiansMode,
                    "settings_radians") { if (it != state.isRadiansMode) viewModel.toggleRadiansMode() }
                SettingsToggle(stringResource(R.string.settings_lunar_alerts), state.lunarAlertsEnabled,
                    "settings_lunar_alerts") { enabled ->
                    permissionDenied = false
                    if (enabled && Build.VERSION.SDK_INT >= 33 &&
                        !SeleniaAlertManager.hasNotificationPermission(context)) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.setLunarAlertsEnabled(enabled)
                    }
                }
                if (permissionDenied) {
                    Text(stringResource(R.string.settings_notification_denied),
                        color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = { showAbout = true }, modifier = Modifier.testTag("open_about")) {
                    Text(stringResource(R.string.about_title))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_done_button)) }
        }
    )
}

@Composable
private fun SettingsToggle(label: String, checked: Boolean, tag: String, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 8.dp).testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun TodUnoAboutDialog(onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    var linkFailed by rememberSaveable { mutableStateOf(false) }
    fun openLink(url: String) {
        linkFailed = runCatching { uriHandler.openUri(url) }.isFailure
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.about_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    modifier = Modifier.testTag("about_version"))
                Text(stringResource(R.string.subtitle_observatory))
                Text(stringResource(R.string.about_repository_label))
                TextButton(onClick = { openLink("https://github.com/latanvillegas/TodUno") }) {
                    Text(stringResource(R.string.about_source))
                }
                TextButton(onClick = { openLink("https://github.com/latanvillegas/TodUno/issues") }) {
                    Text(stringResource(R.string.about_support))
                }
                TextButton(onClick = { openLink("https://github.com/latanvillegas/TodUno/blob/main/docs/PRIVACY_POLICY.md") }) {
                    Text(stringResource(R.string.about_privacy))
                }
                if (linkFailed) Text(stringResource(R.string.about_link_error),
                    color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_done_button)) }
        }
    )
}
