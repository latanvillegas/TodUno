package com.example.domain

import kotlin.math.abs
import kotlin.math.sqrt

/** Finite real solutions; scaled coefficients avoid avoidable intermediate overflow. */
object EquationSolver {
    sealed interface Result {
        data class Roots(val values: List<Double>) : Result
        data object None : Result
        data object Infinite : Result
        data object OutsideRange : Result
    }

    fun quadratic(a: Double, b: Double, c: Double): Result {
        if (!a.isFinite() || !b.isFinite() || !c.isFinite()) return Result.OutsideRange
        if (a == 0.0) {
            if (b == 0.0) return if (c == 0.0) Result.Infinite else Result.None
            val x = -c / b
            return if (x.isFinite()) Result.Roots(listOf(x)) else Result.OutsideRange
        }
        val scale = maxOf(abs(a), abs(b), abs(c))
        val aa = a / scale
        val bb = b / scale
        val cc = c / scale
        if (aa == 0.0 || (b != 0.0 && bb == 0.0) || (c != 0.0 && cc == 0.0)) return Result.OutsideRange
        val discriminant = bb * bb - 4.0 * aa * cc
        if (discriminant < 0.0) return Result.None
        val roots = if (discriminant == 0.0) listOf((-0.5 * bb) / aa) else {
            val q = -0.5 * (bb + Math.copySign(sqrt(discriminant), bb))
            if (q == 0.0) return Result.OutsideRange
            listOf(q / aa, cc / q).sorted()
        }
        return if (roots.all { it.isFinite() }) Result.Roots(roots) else Result.OutsideRange
    }
}
