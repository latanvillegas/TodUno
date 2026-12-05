package com.example.ui.screens

import kotlin.math.PI
import kotlin.math.sin

internal enum class ResultMotionKind(val durationMs: Int) {
    UPDATE(240), CONFIRM(420), ERROR(320)
}

internal data class ResultMotionEvent(val value: String, val confirmation: Long)

internal fun resultMotionFor(
    previous: ResultMotionEvent,
    next: ResultMotionEvent,
    enabled: Boolean
): ResultMotionKind? = when {
    !enabled || previous == next -> null
    next.value == "Error" -> ResultMotionKind.ERROR
    previous.confirmation != next.confirmation -> ResultMotionKind.CONFIRM
    else -> ResultMotionKind.UPDATE
}

internal data class ResultMotionFrame(
    val scale: Float = 1f,
    val yDp: Float = 0f,
    val xDp: Float = 0f,
    val rotationX: Float = 0f,
    val depthFactor: Float = 1f
)

/** Finite damped movement, expressed in normalized time; no layout or text mutation. */
internal fun resultMotionFrame(kind: ResultMotionKind, progress: Float): ResultMotionFrame {
    val t = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 1f
    if (t >= 1f) return ResultMotionFrame()
    val remaining = 1f - t
    val decay = remaining * remaining
    val wave = sin(2.0 * PI * t).toFloat() * decay
    val lift = sin(PI * t).toFloat() * remaining
    return when (kind) {
        ResultMotionKind.UPDATE -> ResultMotionFrame(
            scale = (1f - .075f * decay + .045f * wave).coerceIn(.90f, 1.02f),
            yDp = 3f * decay,
            rotationX = -6f * decay,
            depthFactor = 1f + .32f * lift
        )
        ResultMotionKind.CONFIRM -> ResultMotionFrame(
            scale = (1f - .14f * decay + .18f * wave).coerceIn(.85f, 1.04f),
            yDp = 4f * decay - 3f * wave,
            rotationX = -11f * decay + 5f * wave,
            depthFactor = 1f + .65f * lift
        )
        ResultMotionKind.ERROR -> ResultMotionFrame(
            xDp = 4f * sin(6.0 * PI * t).toFloat() * remaining
        )
    }
}
