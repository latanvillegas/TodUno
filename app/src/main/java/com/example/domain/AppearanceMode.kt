package com.example.domain

/** Stable stored names; TodUno's Automatic appearance uses the warm light palette. */
enum class AppearanceMode {
    DARK, LIGHT, SYSTEM;

    @Suppress("UNUSED_PARAMETER")
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        DARK -> true
        LIGHT -> false
        SYSTEM -> false
    }

    companion object {
        fun fromStored(value: String?): AppearanceMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}
