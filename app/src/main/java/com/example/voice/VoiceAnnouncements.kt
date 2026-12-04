package com.example.voice

import android.content.Context
import android.media.AudioManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.ui.SeleniaUiState
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** Foreground-only announcements; no background service or wakeup alarm. */
@Composable
internal fun VoiceAnnouncements(state: SeleniaUiState, suspended: Boolean) {
    val context = LocalContext.current.applicationContext
    val prefs = remember(context) { context.getSharedPreferences("toduno_voice", Context.MODE_PRIVATE) }
    val owner = LocalLifecycleOwner.current
    val latest by rememberUpdatedState(state)
    var interval by remember { mutableStateOf(prefs.getInt("announcement_interval", 0)) }
    var session by remember { mutableStateOf<LocalVoiceSession?>(null) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "announcement_interval") interval = prefs.getInt("announcement_interval", 0)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    LaunchedEffect(context, owner, interval, suspended) {
        if (suspended || interval !in listOf(30,60)) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var local: LocalVoiceSession? = null
            try {
                while (true) {
                    val now = System.currentTimeMillis()
                    val next = Calendar.getInstance().apply {
                        timeInMillis = now
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        add(Calendar.MINUTE, interval - get(Calendar.MINUTE) % interval)
                    }.timeInMillis
                    delay((next - now).coerceAtLeast(1000))
                    if (kotlin.math.abs(System.currentTimeMillis() - next) > 5000) continue
                    val audio = context.getSystemService(AudioManager::class.java)
                    if (audio?.ringerMode != AudioManager.RINGER_MODE_NORMAL || !prefs.getBoolean("spoken", true)) continue
                    val answer = VoiceQueryRouter.answer("hora", latest)
                    val rate = prefs.getFloat("speed", 1f)
                    if (prefs.getBoolean("neural_tts", false)) {
                        try { NeuralVoiceEngine.speak(context, answer, rate,
                            if (prefs.getString("neural_tts_pack", null) == "PIPER") NeuralPack.PIPER else NeuralPack.SUPERTONIC,
                            prefs.getInt("neural_speaker", 0)) }
                        catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: Exception) { }
                        catch (_: LinkageError) { }
                    } else {
                        if (local == null) {
                            local = LocalVoiceSession(context, {}, {}, {}, {})
                            session = local
                            delay(1000)
                        }
                        local.speak(answer, prefs.getString("voice", "").orEmpty(),
                            rate, prefs.getFloat("pitch", 1f))
                    }
                }
            } finally { local?.close(); session = null }
        }
    }
    DisposableEffect(Unit) { onDispose { session?.close() } }
}
