package com.example

import com.example.ui.horario.SalaLibre
import com.example.ui.horario.UsoSala
import com.example.ui.horario.moduloPorDefecto
import com.example.ui.horario.salasLibres
import org.junit.Assert.assertEquals
import org.junit.Test

class SalasLibresTest {
    private val usos = listOf(
        UsoSala("A1", dia = 0, bloque = 1),
        UsoSala("B2", dia = 0, bloque = 5),
        UsoSala("C3", dia = 1, bloque = 1),
        UsoSala("GIMNASIO 1", dia = 1, bloque = 1),
        UsoSala("POR DEFINIR", dia = 1, bloque = 1)
    )

    @Test
    fun excluyeOcupadasYDiceHastaCuando() {
        // Lunes, primer módulo: A1 está ocupada; B2 se ocupa en el tercer módulo (11:05)
        assertEquals(listOf(SalaLibre("C3", null), SalaLibre("B2", 665)), salasLibres(usos, 0, 0))
    }

    @Test
    fun eligeElModuloActualOElSiguiente() {
        assertEquals(2 to 0, moduloPorDefecto(2, 480))
        assertEquals(2 to 1, moduloPorDefecto(2, 600))
        assertEquals(3 to 0, moduloPorDefecto(2, 1400))
        assertEquals(0 to 0, moduloPorDefecto(6, 600))
    }
}
