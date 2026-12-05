package com.example

import com.example.ui.SeleniaUiState
import com.example.voice.VoiceQueryRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.GregorianCalendar
import java.util.TimeZone

class VoiceQueryRouterTest {
    private val zone = TimeZone.getTimeZone("America/Lima")
    private val instant = GregorianCalendar(zone).apply { clear(); set(2026, 11, 4, 18, 12) }.timeInMillis
    @Test fun queriesUseClockAndCalendarWithoutNetwork() {
        val state = SeleniaUiState()
        assertEquals("La hora local es 18:12.", VoiceQueryRouter.answer("¿Qué hora es?", state, instant, zone))
        assertTrue(VoiceQueryRouter.answer("¿Qué fecha es hoy?", state, instant, zone).contains("4 de diciembre de 2026"))
        assertTrue(VoiceQueryRouter.answer("¿Qué día será mañana?", state, instant, zone).contains("5 de diciembre de 2026"))
        assertTrue(VoiceQueryRouter.answer("¿En qué fase está la Luna?", state, instant, zone).contains("iluminación"))
        assertTrue(VoiceQueryRouter.answer("¿Cuándo será luna llena?", state, instant, zone).contains("próxima"))
    }
    @Test fun exactCalculatorAndReadOnlyPolicy() {
        val state = SeleniaUiState(liveResultPreview = "42")
        assertEquals("El resultado es 60.", VoiceQueryRouter.answer("Calcula 12 por 5", state))
        assertEquals("El resultado es 7.", VoiceQueryRouter.answer("¿Cuánto es tres más cuatro?", state))
        assertEquals("El resultado es 0.3.", VoiceQueryRouter.answer("Calcula 0.1 + 0.2", state))
        assertEquals("El resultado de la calculadora es 42.", VoiceQueryRouter.answer("Lee el resultado", state))
        assertTrue(VoiceQueryRouter.answer("Pon una alarma a las siete", state).contains("solo puedo realizar consultas"))
        assertTrue(VoiceQueryRouter.answer("calcula comando", state).contains("No pude interpretar"))
        assertTrue(VoiceQueryRouter.answer("calcula dos tres", state).contains("No pude interpretar"))
    }
}
