package com.example.domain

/** Stable persisted names; invalid legacy storage falls back to the original dark experience. */
enum class AppearanceMode {
    DARK, LIGHT, SYSTEM;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        DARK -> true
        LIGHT -> false
        SYSTEM -> systemDark
    }

    companion object {
        fun fromStored(value: String?): AppearanceMode =
            entries.firstOrNull { it.name == value } ?: DARK
    }
}
