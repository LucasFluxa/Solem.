package com.example

import com.example.utils.dictaBloque
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfesorNamesTest {
    @Test
    fun coincideConNombreAbreviado() {
        assertTrue(dictaBloque("Christian Alvial", "C. ALVIAL, C. CARRASCO"))
        assertTrue(dictaBloque("Martín Ampuero", "M. AMPUERO"))
        assertTrue(dictaBloque("C. Vera", "C. VERA"))
    }

    @Test
    fun noCoincideConOtrosNiConBloquesSinNombre() {
        assertFalse(dictaBloque("Christian Alvial", "C. CARRASCO"))
        assertFalse(dictaBloque("Juan Perez", "M. PEREZ"))
        assertFalse(dictaBloque("Juan Perez", null))
        assertFalse(dictaBloque("Juan Perez", ""))
    }
}
