package com.example

import com.example.ui.components.referencePanelCount
import org.junit.Assert.assertEquals
import org.junit.Test

class ReferencePanelLayoutTest {
    @Test fun compactContentAndLargeTextStayStacked() {
        for (width in listOf(320f, 400f, 600f, 679f)) {
            assertEquals(1, referencePanelCount(width, 1f))
        }
        assertEquals(1, referencePanelCount(1000f, 1.2f))
    }

    @Test fun tabletContentUsesAsymmetricPanelSlots() {
        for (width in listOf(680f, 720f, 840f, 1000f, 1200f)) {
            assertEquals(5, referencePanelCount(width, 1f))
        }
    }
}
