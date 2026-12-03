package com.example

import com.example.domain.EquationSolver
import org.junit.Assert.*
import org.junit.Test

class EquationSolverTest {
    @Test fun realRootsAndDegenerateCases() {
        assertEquals(listOf(2.0, 3.0), (EquationSolver.quadratic(1.0, -5.0, 6.0) as EquationSolver.Result.Roots).values.map { kotlin.math.round(it * 1e9) / 1e9 })
        assertEquals(listOf(2.0), (EquationSolver.quadratic(0.0, 2.0, -4.0) as EquationSolver.Result.Roots).values)
        assertEquals(EquationSolver.Result.None, EquationSolver.quadratic(1.0, 0.0, 1.0))
        assertEquals(EquationSolver.Result.Infinite, EquationSolver.quadratic(0.0, 0.0, 0.0))
        assertEquals(EquationSolver.Result.OutsideRange, EquationSolver.quadratic(Double.NaN, 1.0, 2.0))
    }
    @Test fun systemRankAndSolution() {
        assertEquals(listOf(2.0, 3.0), (EquationSolver.linearSystem(1.0, 1.0, 5.0, 1.0, -1.0, -1.0) as EquationSolver.Result.Roots).values)
        assertEquals(EquationSolver.Result.Infinite, EquationSolver.linearSystem(1.0, 1.0, 2.0, 2.0, 2.0, 4.0))
        assertEquals(EquationSolver.Result.None, EquationSolver.linearSystem(1.0, 1.0, 2.0, 2.0, 2.0, 5.0))
        assertEquals(EquationSolver.Result.None, EquationSolver.linearSystem(0.0, 0.0, 1.0, 0.0, 0.0, 0.0))
    }
    @Test fun stableSmallRoot() {
        val roots = (EquationSolver.quadratic(1.0, 1e8, 1.0) as EquationSolver.Result.Roots).values
        assertEquals(-1e-8, roots[1], 1e-15)
    }
    @Test fun discriminantUnderflowAndCancellation() {
        assertEquals(EquationSolver.Result.Roots(listOf(-1e-200, 0.0)),
            EquationSolver.quadratic(1.0, 1e-200, 0.0))
        assertEquals(EquationSolver.Result.Roots(listOf(-1e-200, 1e-200)),
            EquationSolver.quadratic(1e200, 0.0, -1e-200))
        assertEquals(EquationSolver.Result.None,
            EquationSolver.quadratic(1.0, 2.0, 1.0000000000000002))
        val roots = (EquationSolver.quadratic(1.0, 2.0, 0.9999999999999999)
            as EquationSolver.Result.Roots).values
        assertEquals(-1.00000001, roots[0], 1e-15)
        assertEquals(-0.99999999, roots[1], 1e-15)
    }
    @Test fun extremeCoefficientsAndUnrepresentableRoots() {
        assertEquals(EquationSolver.Result.Roots(listOf(1.0, 2.0)),
            EquationSolver.quadratic(1e-300, -3e-300, 2e-300))
        val roots = (EquationSolver.quadratic(1e308, 1e308, -1e308)
            as EquationSolver.Result.Roots).values
        assertEquals((-1.0 - kotlin.math.sqrt(5.0)) / 2.0, roots[0], 1e-15)
        assertEquals((-1.0 + kotlin.math.sqrt(5.0)) / 2.0, roots[1], 1e-15)
        assertEquals(EquationSolver.Result.OutsideRange,
            EquationSolver.quadratic(0.0, 1e308, 1e-308))
        assertEquals(EquationSolver.Result.OutsideRange,
            EquationSolver.quadratic(1e-308, 1e308, 0.0))
    }
}
