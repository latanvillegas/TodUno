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

    /** Exact decimal determinants and DECIMAL128 division; no epsilon-based rank guesses. */
    fun linearSystem(a: Double, b: Double, c: Double, d: Double, e: Double, f: Double): Result {
        val input = listOf(a, b, c, d, e, f)
        if (input.any { !it.isFinite() }) return Result.OutsideRange
        val v = input.map { java.math.BigDecimal.valueOf(it) }
        val aa = v[0]; val bb = v[1]; val cc = v[2]
        val dd = v[3]; val ee = v[4]; val ff = v[5]
        val det = aa.multiply(ee).subtract(bb.multiply(dd))
        val dx = cc.multiply(ee).subtract(bb.multiply(ff))
        val dy = aa.multiply(ff).subtract(cc.multiply(dd))
        if (det.signum() == 0) {
            if ((aa.signum() == 0 && bb.signum() == 0 && cc.signum() != 0) ||
                (dd.signum() == 0 && ee.signum() == 0 && ff.signum() != 0)) return Result.None
            return if (dx.signum() == 0 && dy.signum() == 0) Result.Infinite else Result.None
        }
        val roots = listOf(dx, dy).map { it.divide(det, java.math.MathContext.DECIMAL128).toDouble() }
        return if (roots.all { it.isFinite() }) Result.Roots(roots) else Result.OutsideRange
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
