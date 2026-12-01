package com.example

import com.example.domain.RadixConverter
import org.junit.Assert.*
import org.junit.Test

class RadixConverterTest {
    @Test fun exactAndSigned() {
        val result = RadixConverter.convert("FF", 16)!!
        assertEquals("11111111", result[2])
        assertEquals("377", result[8])
        assertEquals("255", result[10])
        assertEquals("-FF", RadixConverter.convert("-255", 10)!![16])
        assertEquals("10000000000000000", RadixConverter.convert("18446744073709551616", 10)!![16])
    }
    @Test fun rejectsInvalidAndOversizedInput() {
        assertNull(RadixConverter.convert("102", 2))
        assertNull(RadixConverter.convert("0xFF", 16))
        assertNull(RadixConverter.convert("1".repeat(257), 10))
        assertNull(RadixConverter.convert("10", 3))
        assertNull(RadixConverter.convert("1.5", 10))
    }
}
