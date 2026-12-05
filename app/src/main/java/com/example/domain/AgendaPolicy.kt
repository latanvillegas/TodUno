package com.example.domain

/** Shared bounds for portable agenda data, including legacy materialized recurrences. */
internal object AgendaPolicy {
    const val MIN_YEAR = 1800
    const val MAX_YEAR = 2200
    const val MAX_TITLE_LENGTH = 240

    fun validTitle(value: String): Boolean =
        value.isNotBlank() && value.length <= MAX_TITLE_LENGTH &&
            value.none { it.isISOControl() && it != '\n' && it != '\r' && it != '\t' }
}
