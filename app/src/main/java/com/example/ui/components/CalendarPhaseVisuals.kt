package com.example.ui.components

import androidx.compose.ui.graphics.Color
import com.example.domain.MoonPhaseType

/** Calendar-specific false-color encoding. Do not change the calculator or observatory palettes. */
internal fun MoonPhaseType.enterpriseCalendarColor(): Color = when (this) {
    MoonPhaseType.NEW_MOON -> Color(0xFF8293A8)
    MoonPhaseType.WAXING_CRESCENT -> Color(0xFF58C4F6)
    MoonPhaseType.FIRST_QUARTER -> Color(0xFF7A8CFF)
    MoonPhaseType.WAXING_GIBBOUS -> Color(0xFF9B83F6)
    MoonPhaseType.FULL_MOON -> Color(0xFFF3D36A)
    MoonPhaseType.WANING_GIBBOUS -> Color(0xFFC38BFF)
    MoonPhaseType.LAST_QUARTER -> Color(0xFFFF9B73)
    MoonPhaseType.WANING_CRESCENT -> Color(0xFF7ED6C1)
}

internal fun MoonPhaseType.calendarCode(): String = when (this) {
    MoonPhaseType.NEW_MOON -> "N"
    MoonPhaseType.WAXING_CRESCENT -> "LC"
    MoonPhaseType.FIRST_QUARTER -> "CC"
    MoonPhaseType.WAXING_GIBBOUS -> "GC"
    MoonPhaseType.FULL_MOON -> "LL"
    MoonPhaseType.WANING_GIBBOUS -> "GM"
    MoonPhaseType.LAST_QUARTER -> "CM"
    MoonPhaseType.WANING_CRESCENT -> "LM"
}

/** Canonical geometry for the legend only; real days use their computed phaseFraction. */
internal fun MoonPhaseType.calendarLegendFraction(): Double = when (this) {
    MoonPhaseType.NEW_MOON -> 0.0
    MoonPhaseType.WAXING_CRESCENT -> 0.125
    MoonPhaseType.FIRST_QUARTER -> 0.25
    MoonPhaseType.WAXING_GIBBOUS -> 0.375
    MoonPhaseType.FULL_MOON -> 0.5
    MoonPhaseType.WANING_GIBBOUS -> 0.625
    MoonPhaseType.LAST_QUARTER -> 0.75
    MoonPhaseType.WANING_CRESCENT -> 0.875
}
