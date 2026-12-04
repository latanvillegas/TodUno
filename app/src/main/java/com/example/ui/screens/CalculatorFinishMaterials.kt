package com.example.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

internal data class FinishAccent(val bright: Color, val ink: Color)

internal fun calculatorFinishAccent(finish: CalculatorFinish): FinishAccent = when (finish) {
    CalculatorFinish.ORIGINAL -> FinishAccent(Color(0xFFFFD675), Color(0xFF1646C6))
    CalculatorFinish.GOLD -> FinishAccent(Color(0xFFFFDF82), Color(0xFF795000))
    CalculatorFinish.SAPPHIRE -> FinishAccent(Color(0xFF92C9FF), Color(0xFF14398F))
    CalculatorFinish.OBSIDIAN -> FinishAccent(Color(0xFFE2E5EA), Color(0xFF303238))
    CalculatorFinish.TITANIUM -> FinishAccent(Color(0xFFD3E2F0), Color(0xFF46596B))
    CalculatorFinish.EMERALD -> FinishAccent(Color(0xFF85F5C2), Color(0xFF07593D))
    CalculatorFinish.RUBY -> FinishAccent(Color(0xFFFFB0BE), Color(0xFF8C1736))
    CalculatorFinish.IVORY -> FinishAccent(Color(0xFFFFF3D9), Color(0xFF6D4D2A))
    CalculatorFinish.AURORA -> FinishAccent(Color(0xFFD2B7FF), Color(0xFF4D2A99))
    CalculatorFinish.MECHANICAL -> FinishAccent(Color(0xFFFFB77C), Color(0xFF7A411A))
}

internal fun finishedNumericKey(finish: CalculatorFinish, dark: Boolean): CalculatorKeyMaterial {
    val accent = calculatorFinishAccent(finish)
    if (dark) return CalculatorKeyMaterial(
        top = lerp(Color(0xFF282828), accent.bright, .13f),
        middle = lerp(Color(0xFF1D1D1D), accent.bright, .08f),
        bottom = lerp(Color(0xFF101010), accent.bright, .04f),
        rim = Color(0xFF080808),
        bevel = accent.bright.copy(alpha = .64f),
        text = Color(0xFFF5F3EC)
    )
    return CalculatorKeyMaterial(
        top = lerp(Color(0xFFFFFCF6), accent.ink, .035f),
        middle = lerp(Color(0xFFF4EBDD), accent.ink, .08f),
        bottom = lerp(Color(0xFFE2D3BC), accent.ink, .12f),
        rim = lerp(Color(0xFFB6A48C), accent.ink, .25f),
        bevel = Color.White,
        text = Color(0xFF171C26)
    )
}

internal fun finishedNumeral(finish: CalculatorFinish, dark: Boolean): CosmicNumeralMaterial {
    val accent = calculatorFinishAccent(finish)
    return if (dark) CosmicNumeralMaterial(
        face = listOf(lerp(accent.bright, Color.White, .32f), lerp(accent.bright, Color.Black, .12f),
            lerp(accent.bright, Color.White, .18f), lerp(accent.bright, Color.Black, .20f)),
        bodyNear = lerp(accent.bright, Color.Black, .52f),
        bodyFar = lerp(accent.bright, Color.Black, .78f),
        rim = lerp(accent.bright, Color.White, .5f),
        shadow = lerp(accent.bright, Color.Black, .63f)
    ) else CosmicNumeralMaterial(
        face = listOf(accent.ink, lerp(accent.ink, Color.Black, .22f), accent.ink,
            lerp(accent.ink, Color.Black, .30f)),
        bodyNear = lerp(accent.ink, Color.Black, .18f),
        bodyFar = lerp(accent.ink, Color.Black, .55f),
        rim = lerp(accent.ink, Color.White, .45f),
        shadow = lerp(accent.ink, Color.Black, .35f)
    )
}
