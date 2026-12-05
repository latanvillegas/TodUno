package com.example.domain

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext

/**
 * Bounded rational arithmetic for the decimal-only subset. It never handles
 * transcendental functions: unsupported inputs go through the existing Double parser.
 * Exact numerators and denominators are retained until formatting.
 */
internal object DecimalCalculatorEngine {
    private const val MAX_BITS = 4096
    private const val MAX_SCALE = 512
    private const val MAX_POWER = 128
    private const val MAX_DEPTH = 64

    private val ZERO = BigInteger.ZERO
    private val ONE = BigInteger.ONE
    private val TEN = BigInteger.TEN
    private val HUNDRED = BigInteger.valueOf(100)

    fun evaluateNormalized(expression: String): String? {
        if (expression.isEmpty() || expression.length > ScientificCalculatorEngine.MAX_EXPRESSION_LENGTH * 2)
            return null
        return try {
            Parser(expression).parse().format()
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: ArithmeticException) {
            null
        }
    }

    private data class Rational private constructor(val numerator: BigInteger, val denominator: BigInteger) {
        companion object {
            fun of(n: BigInteger, d: BigInteger = ONE): Rational {
                require(d != ZERO) { "Division by zero" }
                require(n.bitLength() <= MAX_BITS && d.bitLength() <= MAX_BITS) { "Precision limit" }
                if (n == ZERO) return Rational(ZERO, ONE)
                val gcd = n.gcd(d)
                val sign = if (d.signum() < 0) -1 else 1
                val normalized = n.divide(gcd)
                return Rational(if (sign < 0) normalized.negate() else normalized, d.abs().divide(gcd))
            }

            fun decimal(token: String): Rational {
                val value = BigDecimal(token)
                require(value.scale() in -MAX_SCALE..MAX_SCALE) { "Scale limit" }
                return if (value.scale() >= 0)
                    of(value.unscaledValue(), TEN.pow(value.scale()))
                else of(value.unscaledValue().multiply(TEN.pow(-value.scale())))
            }
        }

        operator fun plus(other: Rational): Rational =
            of(numerator * other.denominator + other.numerator * denominator, denominator * other.denominator)
        operator fun minus(other: Rational): Rational = this + -other
        operator fun unaryMinus(): Rational = of(numerator.negate(), denominator)
        operator fun times(other: Rational): Rational = of(numerator * other.numerator, denominator * other.denominator)
        operator fun div(other: Rational): Rational = of(numerator * other.denominator, denominator * other.numerator)
        fun percent(): Rational = of(numerator, denominator * HUNDRED)

        fun pow(exponent: Rational): Rational {
            require(exponent.denominator == ONE && exponent.numerator.abs() <= BigInteger.valueOf(MAX_POWER.toLong()))
            val exp = exponent.numerator.toInt()
            if (exp == 0) return of(ONE)
            val magnitude = kotlin.math.abs(exp)
            require(numerator.bitLength().toLong() * magnitude <= MAX_BITS &&
                denominator.bitLength().toLong() * magnitude <= MAX_BITS)
            return if (exp > 0) of(numerator.pow(exp), denominator.pow(exp))
                else of(denominator.pow(magnitude), numerator.pow(magnitude))
        }

        fun factorial(): Rational {
            require(denominator == ONE && numerator >= ZERO && numerator <= BigInteger.valueOf(170))
            var value = ONE
            for (i in 2..numerator.toInt()) value *= BigInteger.valueOf(i.toLong())
            return of(value)
        }

        fun format(): String {
            if (numerator == ZERO) return "0"
            val n = BigDecimal(numerator)
            val d = BigDecimal(denominator)
            val decimal = try { n.divide(d) }
                catch (_: ArithmeticException) { n.divide(d, MathContext.DECIMAL128) }
            val normalized = decimal.stripTrailingZeros()
            val plain = normalized.toPlainString()
            val max = ScientificCalculatorEngine.MAX_EXPRESSION_LENGTH
            if (plain.length <= max) return plain
            val scientific = normalized.toString()
            if (scientific.length <= max) return scientific
            return normalized.round(MathContext.DECIMAL128).stripTrailingZeros().toString()
        }
    }

    private class Parser(private val input: String) {
        private var index = 0
        private var depth = 0
        private fun eat(char: Char): Boolean {
            if (input.getOrNull(index) != char) return false
            index++
            return true
        }
        private fun <T> nested(block: () -> T): T {
            require(++depth <= MAX_DEPTH) { "Depth limit" }
            try { return block() } finally { depth-- }
        }
        fun parse(): Rational {
            val value = expression()
            require(index == input.length) { "Unsupported token" }
            return value
        }
        private fun expression(): Rational = nested {
            var value = term()
            while (true) {
                when {
                    eat('+') -> value += term()
                    eat('-') -> value -= term()
                    else -> return@nested value
                }
            }
            @Suppress("UNREACHABLE_CODE")
            value
        }
        private fun term(): Rational {
            var value = unary()
            while (true) {
                when {
                    eat('*') -> value *= unary()
                    eat('/') -> value /= unary()
                    else -> return value
                }
            }
        }
        private fun unary(): Rational = nested {
            when {
                eat('+') -> unary()
                eat('-') -> -unary()
                else -> power()
            }
        }
        private fun power(): Rational {
            val value = postfix()
            return if (eat('^')) value.pow(unary()) else value
        }
        private fun postfix(): Rational {
            var value = primary()
            while (true) {
                when {
                    eat('%') -> value = value.percent()
                    eat('!') -> value = value.factorial()
                    else -> return value
                }
            }
        }
        private fun primary(): Rational {
            if (eat('(')) {
                val value = expression()
                require(eat(')') || index == input.length) { "Missing closing parenthesis" }
                return value
            }
            val start = index
            while (input.getOrNull(index)?.let { it in '0'..'9' || it == '.' } == true) index++
            require(index > start)
            if (eat('E')) {
                if (!eat('+')) eat('-')
                val exponentStart = index
                while (input.getOrNull(index)?.let { it in '0'..'9' } == true) index++
                require(index > exponentStart)
            }
            return Rational.decimal(input.substring(start, index))
        }
    }
}
