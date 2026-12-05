package com.example

import com.example.voice.BasicVoiceGrammar
import org.junit.Assert.*
import org.junit.Test

class BasicVoiceGrammarTest {
    @Test fun timeAndDateReadExactValues() {
        assertEquals(listOf("w_la","w_hora","w_local","w_es","n18","w_horas","w_y","n12","w_minutos"),
            BasicVoiceGrammar.clips("La hora local es 18:12."))
        val am = BasicVoiceGrammar.clips("La hora local es 7:05 a. m.")!!
        assertTrue(am.takeLast(2) == listOf("w_a","w_eme"))
        assertTrue(BasicVoiceGrammar.clips("Hoy es sábado, 5 de diciembre de 2026.")!!.containsAll(listOf("w_sabado","w_diciembre","w_mil","n26")))
        assertNull(BasicVoiceGrammar.clips("La hora local es 99:99."))
    }
    @Test fun moonAndNumbersRemainAccurate() {
        assertNotNull(BasicVoiceGrammar.clips("La fase lunar calculada para hoy es Luna Nueva, con 0,2 por ciento de iluminación."))
        assertEquals(listOf("w_el","w_resultado","w_es","w_menos","n2","w_coma","n0","n5"),
            BasicVoiceGrammar.clips("El resultado es -2.05."))
        assertTrue(BasicVoiceGrammar.clips("El resultado es 105.")!!.contains("w_ciento"))
        assertNull(BasicVoiceGrammar.clips("El resultado es 2e10."))
        assertNull(BasicVoiceGrammar.clips("Reunión técnica a las 09:00."))
        assertNull(BasicVoiceGrammar.clips("El resultado es 123456789."))
    }
}
