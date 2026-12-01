package com.example.domain

/** Stable persisted names; absent or invalid storage follows the system; explicit legacy modes remain stable. */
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
