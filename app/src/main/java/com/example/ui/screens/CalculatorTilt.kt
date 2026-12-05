package com.example.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs

/** Bounded, lifecycle-aware accelerometer. No sensor is acquired by default. */
@Composable
internal fun rememberCosmicTilt(enabled: Boolean): State<Offset> {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    val tilt = remember { mutableStateOf(Offset.Zero) }
    DisposableEffect(context, owner, enabled) {
        if (!enabled) {
            tilt.value = Offset.Zero
            onDispose { }
        } else {
            val manager = context.getSystemService(SensorManager::class.java)
            val sensor = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val power = context.getSystemService(PowerManager::class.java)
            var registered = false
            var baseline: Offset? = null
            var filtered = Offset.Zero
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (!registered || event.values.size < 2) return
                    val x = event.values[0]
                    val y = event.values[1]
                    if (!x.isFinite() || !y.isFinite()) return
                    val measured = Offset(x / 9.81f, y / 9.81f)
                    val initial = baseline
                    if (initial == null) { baseline = measured; return }
                    val delta = measured - initial
                    val target = Offset(delta.x.coerceIn(-1f, 1f), delta.y.coerceIn(-1f, 1f))
                    filtered = Offset(filtered.x * .78f + target.x * .22f,
                        filtered.y * .78f + target.y * .22f)
                    val previous = tilt.value
                    if (abs(previous.x - filtered.x) > .012f || abs(previous.y - filtered.y) > .012f)
                        tilt.value = filtered
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            fun sync() {
                val active = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
                    power?.isPowerSaveMode != true && manager != null && sensor != null
                if (active && !registered) {
                    registered = runCatching { manager!!.registerListener(listener, sensor!!, 50_000) }
                        .getOrDefault(false)
                } else if (!active && registered) {
                    manager?.unregisterListener(listener)
                    registered = false
                }
                if (!registered) {
                    baseline = null
                    filtered = Offset.Zero
                    tilt.value = Offset.Zero
                }
            }
            val observer = LifecycleEventObserver { _, _ -> sync() }
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) { sync() }
            }
            val receiverRegistered = runCatching {
                ContextCompat.registerReceiver(context, receiver,
                    IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                    ContextCompat.RECEIVER_NOT_EXPORTED)
            }.isSuccess
            owner.lifecycle.addObserver(observer)
            sync()
            onDispose {
                owner.lifecycle.removeObserver(observer)
                if (registered) manager?.unregisterListener(listener)
                registered = false
                if (receiverRegistered) runCatching { context.unregisterReceiver(receiver) }
                tilt.value = Offset.Zero
            }
        }
    }
    return tilt
}
