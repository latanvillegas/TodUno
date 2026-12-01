package com.example.domain

/** Monotonic deadline in the same boot, bounded wall-clock recovery after reboot. */
data class ParallelTimer(val id: String, val label: String, val durationMs: Long,
    val pausedMs: Long, val elapsedDeadline: Long = 0, val wallDeadline: Long = 0,
    val bootCount: Int = -1) {
    val running: Boolean get() = elapsedDeadline > 0L
    fun remaining(elapsed: Long, wall: Long, boot: Int): Long =
        if (!running) pausedMs.coerceIn(0L, durationMs)
        else (if (boot >= 0 && boot == bootCount) elapsedDeadline - elapsed
              else wallDeadline - wall).coerceIn(0L, durationMs)
    fun start(elapsed: Long, wall: Long, boot: Int): ParallelTimer {
        val left = remaining(elapsed, wall, boot).takeIf { it > 0 } ?: durationMs
        return copy(pausedMs = left, elapsedDeadline = elapsed + left, wallDeadline = wall + left, bootCount = boot)
    }
    fun pause(elapsed: Long, wall: Long, boot: Int): ParallelTimer =
        copy(pausedMs = remaining(elapsed, wall, boot), elapsedDeadline = 0L, wallDeadline = 0L, bootCount = -1)
    fun reset(): ParallelTimer = copy(pausedMs = durationMs, elapsedDeadline = 0L, wallDeadline = 0L, bootCount = -1)
    fun recover(elapsed: Long, wall: Long, boot: Int): ParallelTimer {
        if (!running || (boot >= 0 && bootCount == boot)) return this
        val left = remaining(elapsed, wall, boot)
        return copy(elapsedDeadline = elapsed + left, wallDeadline = wall + left, bootCount = boot)
    }
}
