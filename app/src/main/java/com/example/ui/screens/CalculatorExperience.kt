package com.example.ui.screens

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

internal enum class CalculatorFinish(val title: String) {
    ORIGINAL("Cosmic Original"), GOLD("Imperial Gold"), SAPPHIRE("Sapphire Crystal"),
    OBSIDIAN("Obsidian AMOLED"), TITANIUM("Titanium Platinum"), EMERALD("Emerald Crystal"),
    RUBY("Ruby Metallic"), IVORY("Ivory Ceramic"), AURORA("Aurora Spectrum"),
    MECHANICAL("Mechanical Pro")
}

internal enum class CalculatorSound(val title: String) {
    OFF("Silencio"), MECHANICAL("Mecánico"), GLASS("Cristal"), METAL("Metal")
}

internal enum class CalculatorHaptics(val title: String) {
    STANDARD("Estándar"), SOFT("Suave"), MECHANICAL("Mecánica"), OFF("Sin vibración")
}

@Immutable
internal data class CalculatorExperience(
    val finish: CalculatorFinish = CalculatorFinish.ORIGINAL,
    val sound: CalculatorSound = CalculatorSound.OFF,
    val haptics: CalculatorHaptics = CalculatorHaptics.STANDARD,
    val tilt: Boolean = false,
    val lite: Boolean = false
)

internal val LocalCalculatorExperience = staticCompositionLocalOf { CalculatorExperience() }
internal val LocalCalculatorExperienceUpdate = staticCompositionLocalOf<(CalculatorExperience) -> Unit> { {} }
internal val LocalCalculatorSound = staticCompositionLocalOf<(CalculatorKeyKind) -> Unit> { {} }

internal object CalculatorExperienceStore {
    private const val FILE = "toduno_calculator_experience"
    fun preferences(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun read(prefs: SharedPreferences): CalculatorExperience {
        fun <T : Enum<T>> find(key: String, values: Array<T>, fallback: T): T =
            values.firstOrNull { it.name == prefs.getString(key, null) } ?: fallback
        return CalculatorExperience(
            finish = find("finish", CalculatorFinish.entries.toTypedArray(), CalculatorFinish.ORIGINAL),
            sound = find("sound", CalculatorSound.entries.toTypedArray(), CalculatorSound.OFF),
            haptics = find("haptics", CalculatorHaptics.entries.toTypedArray(), CalculatorHaptics.STANDARD),
            tilt = prefs.getBoolean("tilt", false), lite = prefs.getBoolean("lite", false)
        )
    }

    fun save(prefs: SharedPreferences, value: CalculatorExperience) {
        prefs.edit().putString("finish", value.finish.name).putString("sound", value.sound.name)
            .putString("haptics", value.haptics.name).putBoolean("tilt", value.tilt)
            .putBoolean("lite", value.lite).apply()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CalculatorExperienceDialog(onDismiss: () -> Unit) {
    val experience = LocalCalculatorExperience.current
    val update = LocalCalculatorExperienceUpdate.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Estilo y efectos") },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Material de la calculadora", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CalculatorFinish.entries.forEach { finish ->
                        FilterChip(selected = experience.finish == finish,
                            onClick = { update(experience.copy(finish = finish)) },
                            label = { Text(finish.title) },
                            modifier = Modifier.testTag("calc_finish_${finish.name.lowercase()}"))
                    }
                }
                Text("Sonidos", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CalculatorSound.entries.forEach { sound ->
                        FilterChip(selected = experience.sound == sound,
                            onClick = { update(experience.copy(sound = sound)) },
                            label = { Text(sound.title) },
                            modifier = Modifier.testTag("calc_sound_${sound.name.lowercase()}"))
                    }
                }
                Text("Respuesta táctil", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CalculatorHaptics.entries.forEach { mode ->
                        FilterChip(selected = experience.haptics == mode,
                            onClick = { update(experience.copy(haptics = mode)) },
                            label = { Text(mode.title) },
                            modifier = Modifier.testTag("calc_haptics_${mode.name.lowercase()}"))
                    }
                }
                FilterChip(selected = experience.lite, onClick = { update(experience.copy(lite = !experience.lite)) },
                    label = { Text("Modo Lite: efectos reducidos") }, modifier = Modifier.testTag("calc_effects_lite"))
                FilterChip(selected = experience.tilt && !experience.lite, enabled = !experience.lite,
                    onClick = { update(experience.copy(tilt = !experience.tilt)) },
                    label = { Text("Inclinación e iluminación") }, modifier = Modifier.testTag("calc_effects_tilt"))
                Text("Las preferencias son exclusivas de la calculadora. El sonido está desactivado inicialmente; el modo Lite y los ajustes generales limitan los efectos. La aritmética racional conserva resultados decimales exactos cuando caben en el límite; las divisiones periódicas usan hasta 34 cifras significativas. Las funciones científicas y la memoria conservan la precisión anterior.",
                    style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Listo") } },
        dismissButton = { TextButton(onClick = { update(CalculatorExperience()) }) { Text("Restablecer") } }
    )
}
