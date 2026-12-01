package com.example.domain

import java.math.BigInteger
import java.util.Locale

/** Exact signed integer conversions with bounded input. */
object RadixConverter {
    val bases = listOf(2, 8, 10, 16)
    fun convert(raw: String, fromBase: Int): Map<Int, String>? {
        if (fromBase !in bases) return null
        val input = raw.trim()
        if (input.length !in 1..256 || !Regex("[+-]?[0-9A-Fa-f]+").matches(input)) return null
        val number = try { BigInteger(input, fromBase) } catch (_: NumberFormatException) { return null }
        return bases.associateWith { number.toString(it).uppercase(Locale.ROOT) }
    }
}
