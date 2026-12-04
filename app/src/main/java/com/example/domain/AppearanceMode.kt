package com.example.domain

/** Stable stored names; Automatic appearance follows Android's system theme. */
enum class AppearanceMode {
    DARK, LIGHT, SYSTEM;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        DARK -> true
        LIGHT -> false
        SYSTEM -> systemDark
    }

    companion object {
        fun fromStored(value: String?): AppearanceMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}
