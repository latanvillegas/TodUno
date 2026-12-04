package com.example.ui.screens

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R

internal fun performCalculatorHaptic(context: Context, fallback: HapticFeedback,
    mode: CalculatorHaptics, kind: CalculatorKeyKind) {
    if (mode == CalculatorHaptics.OFF) return
    val enabled = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0
    }.getOrDefault(false)
    if (!enabled) return
    val confirmation = kind == CalculatorKeyKind.EQUAL || kind == CalculatorKeyKind.DANGER
    if (mode != CalculatorHaptics.STANDARD && Build.VERSION.SDK_INT >= 30) {
        if (runCatching { primitiveHaptic(context, mode, confirmation) }.getOrDefault(false)) return
    }
    fallback.performHapticFeedback(
        if (confirmation && mode != CalculatorHaptics.SOFT) HapticFeedbackType.LongPress
        else HapticFeedbackType.TextHandleMove)
}

@RequiresApi(30)
private fun primitiveHaptic(context: Context, mode: CalculatorHaptics, confirmation: Boolean): Boolean {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    else context.getSystemService(Vibrator::class.java)
    if (vibrator == null || !vibrator.hasVibrator()) return false
    val primitive = if (mode == CalculatorHaptics.SOFT) VibrationEffect.Composition.PRIMITIVE_TICK
        else VibrationEffect.Composition.PRIMITIVE_CLICK
    if (!vibrator.areAllPrimitivesSupported(primitive)) return false
    val scale = if (mode == CalculatorHaptics.SOFT) .35f else .72f
    val composition = VibrationEffect.startComposition().addPrimitive(primitive, scale, 0)
    if (confirmation && mode == CalculatorHaptics.MECHANICAL) {
        composition.addPrimitive(primitive, .42f, 25)
    }
    vibrator.vibrate(composition.compose())
    return true
}

/** One bounded SoundPool per selected profile. All samples are original synthesized assets. */
private class CalculatorSoundSession(private val context: Context, resId: Int) {
    private val pool = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    ).build()
    private val streams = ArrayDeque<Int>()
    @Volatile private var ready = false
    @Volatile private var closed = false
    private val sample: Int

    init {
        try {
            pool.setOnLoadCompleteListener { _, _, status -> if (!closed) ready = status == 0 }
            sample = pool.load(context, resId, 1)
            if (sample == 0) ready = false
        } catch (failure: RuntimeException) {
            closed = true
            pool.release()
            throw failure
        }
    }

    fun play(kind: CalculatorKeyKind) {
        if (!ready || closed || sample == 0) return
        val audio = context.getSystemService(AudioManager::class.java) ?: return
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val rate = when (kind) {
            CalculatorKeyKind.NUMERIC -> 1f
            CalculatorKeyKind.OPERATOR -> 1.12f
            CalculatorKeyKind.SCIENTIFIC -> 1.2f
            CalculatorKeyKind.EQUAL -> .88f
            CalculatorKeyKind.DANGER, CalculatorKeyKind.BACKSPACE -> .78f
        }
        if (streams.size >= 3) pool.stop(streams.removeFirst())
        val id = pool.play(sample, .28f, .28f, 1, 0, rate)
        if (id != 0) streams.addLast(id)
    }

    fun stop() {
        if (closed) return
        while (streams.isNotEmpty()) pool.stop(streams.removeFirst())
    }

    fun close() {
        if (closed) return
        stop()
        closed = true
        pool.setOnLoadCompleteListener(null)
        pool.release()
    }
}

@Composable
internal fun rememberCalculatorSound(profile: CalculatorSound): (CalculatorKeyKind) -> Unit {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    var session by remember { mutableStateOf<CalculatorSoundSession?>(null) }
    DisposableEffect(context, owner, profile) {
        val res = when (profile) {
            CalculatorSound.OFF -> null
            CalculatorSound.MECHANICAL -> R.raw.calc_mechanical
            CalculatorSound.GLASS -> R.raw.calc_glass
            CalculatorSound.METAL -> R.raw.calc_metal
        }
        val active = res?.let { runCatching { CalculatorSoundSession(context, it) }.getOrNull() }
        session = active
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP)
                active?.stop()
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            session = null
            active?.close()
        }
    }
    return remember(session, owner) {
        { kind ->
            if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
                runCatching { session?.play(kind) }
            Unit
        }
    }
}
