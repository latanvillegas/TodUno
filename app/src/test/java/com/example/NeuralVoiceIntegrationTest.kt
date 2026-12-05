package com.example

import com.example.domain.SimpleDate
import com.example.voice.VoiceAction
import com.example.voice.ExternalVoiceProvider
import com.example.voice.VoiceProvider
import com.example.voice.VoiceQueryRouter
import com.example.ui.SeleniaUiState
import org.junit.Assert.*
import org.junit.Test
import java.util.TimeZone

class NeuralVoiceIntegrationTest {
    @Test fun commandsAreBoundedAndRequireExplicitConfirmation() {
        assertEquals(VoiceAction.Timer(300), VoiceAction.parse("Inicia un temporizador de cinco minutos"))
        assertEquals(VoiceAction.Alarm(7, 30), VoiceAction.parse("Pon una alarma diaria a las 07:30"))
        assertNull(VoiceAction.parse("Pon una alarma a las 25:00"))
        assertNull(VoiceAction.parse("Inicia un temporizador de 100000 horas"))
        assertNull(VoiceAction.parse("Borra todas mis notas"))
        assertEquals(VoiceAction.Reminder(SimpleDate(2026,12,5), "Reunión técnica", 9, 0),
            VoiceAction.parse("Recuérdame Reunión técnica mañana a las 09:00", SimpleDate(2026,12,4)))
    }
    @Test fun externalProviderPolicyNeverSilentlySelectsRemoteRecognition() {
        assertEquals(VoiceProvider.ANDROID, ExternalVoiceProvider.resolve(VoiceProvider.AUTOMATIC, true))
        assertEquals(VoiceProvider.FUTO, ExternalVoiceProvider.resolve(VoiceProvider.AUTOMATIC, true, false))
        assertEquals(VoiceProvider.ANDROID, ExternalVoiceProvider.resolve(VoiceProvider.AUTOMATIC, false))
        assertEquals(VoiceProvider.FUTO, ExternalVoiceProvider.resolve(VoiceProvider.FUTO, false))
        assertEquals(VoiceProvider.ANDROID, ExternalVoiceProvider.resolve(VoiceProvider.ANDROID, true))
        assertEquals(VoiceProvider.ANDROID, ExternalVoiceProvider.resolve(VoiceProvider.AUTOMATIC, false, true))
        assertEquals("es-MX", ExternalVoiceProvider.chooseSpanish("es-PE", listOf("en-US", "es-MX")))
        assertEquals("es-PE", ExternalVoiceProvider.chooseSpanish("es-PE", listOf("es-MX", "es-PE")))
        assertNull(ExternalVoiceProvider.chooseSpanish("es-PE", listOf("en-US")))
        assertEquals(VoiceProvider.TODUNO_ENGINE, ExternalVoiceProvider.resolve(VoiceProvider.TODUNO_ENGINE, false, false))
        assertEquals("es-ES", ExternalVoiceProvider.language("unsupported"))
        assertTrue(ExternalVoiceProvider.errorMessage(13).contains("modelo"))
    }
    @Test fun advancedQueriesUseExistingEngines() {
        val state = SeleniaUiState()
        assertEquals("El resultado es 5000 m.", VoiceQueryRouter.answer("Convierte cinco kilómetros a metros", state))
        assertTrue(VoiceQueryRouter.answer("¿A qué hora sale el Sol?", state).contains("coordenadas"))
        assertTrue(VoiceQueryRouter.answer("¿Qué eventos tengo hoy?", state).contains("No hay notas"))
        assertTrue(VoiceQueryRouter.answer("¿Qué hora es en Tokio?", state, 0, TimeZone.getTimeZone("UTC")).contains("09:00"))
    }
}
