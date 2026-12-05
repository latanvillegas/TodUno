package com.example.domain

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.sqrt

/** Finite real solutions; decimal intermediates avoid discriminant overflow and underflow. */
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

    private val quadraticContext = MathContext.DECIMAL128
    private val two = BigDecimal.valueOf(2L)
    private val four = BigDecimal.valueOf(4L)

    /** Uses only BigDecimal operations supported on API 24, not BigDecimal.sqrt. */
    private fun positiveSqrt(value: BigDecimal): BigDecimal {
        // Normalize into [1, 100) before obtaining the Double seed.
        val exponent = value.precision() - value.scale() - 1
        val halfExponent = if (exponent < 0 && exponent % 2 != 0) exponent / 2 - 1 else exponent / 2
        val normalized = value.scaleByPowerOfTen(-2 * halfExponent)
        var root = BigDecimal.valueOf(sqrt(normalized.toDouble()))
        repeat(3) {
            root = root.add(normalized.divide(root, quadraticContext))
                .divide(two, quadraticContext)
        }
        return root.scaleByPowerOfTen(halfExponent)
    }

    private fun finiteRoots(vararg roots: BigDecimal): Result {
        val values = roots.map { root ->
            val value = root.toDouble()
            if (!value.isFinite() || (value == 0.0 && root.signum() != 0)) {
                return Result.OutsideRange
            }
            value
        }.sorted()
        return Result.Roots(values)
    }

    fun quadratic(a: Double, b: Double, c: Double): Result {
        if (!a.isFinite() || !b.isFinite() || !c.isFinite()) return Result.OutsideRange
        val aa = BigDecimal.valueOf(a)
        val bb = BigDecimal.valueOf(b)
        val cc = BigDecimal.valueOf(c)
        if (aa.signum() == 0) {
            if (bb.signum() == 0) return if (cc.signum() == 0) Result.Infinite else Result.None
            return finiteRoots(cc.negate().divide(bb, quadraticContext))
        }
        if (cc.signum() == 0) {
            if (bb.signum() == 0) return finiteRoots(BigDecimal.ZERO)
            return finiteRoots(BigDecimal.ZERO, bb.negate().divide(aa, quadraticContext))
        }
        // Exact sign in the decimal coefficient model used by linearSystem.
        val discriminant = bb.multiply(bb).subtract(four.multiply(aa).multiply(cc))
        if (discriminant.signum() < 0) return Result.None
        if (discriminant.signum() == 0) {
            return finiteRoots(bb.negate().divide(two.multiply(aa), quadraticContext))
        }
        val root = positiveSqrt(discriminant)
        val signedRoot = if (bb.signum() < 0) root.negate() else root
        // Stable q formula avoids subtracting nearly equal values.
        val q = bb.add(signedRoot).negate().divide(two, quadraticContext)
        return finiteRoots(q.divide(aa, quadraticContext), cc.divide(q, quadraticContext))
    }
}
