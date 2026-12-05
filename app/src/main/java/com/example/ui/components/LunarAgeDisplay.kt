package com.example.ui.components

import kotlin.math.roundToLong

/** Age from the selected date's 12:00 UTC ephemeris, not a live countdown. */
internal fun formatLunarAge(days: Double): String {
    if (!days.isFinite() || days < 0.0 || days > 32.0) return "Edad lunar no disponible"
    val minutes = (days * 1440.0).roundToLong()
    return "${minutes / 1440} d ${minutes / 60 % 24} h ${minutes % 60} min de edad lunar"
}
