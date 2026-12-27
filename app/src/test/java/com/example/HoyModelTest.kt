package com.example

import com.example.ui.horario.EnrolledClassBlock
import com.example.ui.horario.clasesDelDia
import com.example.ui.horario.proximaClase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HoyModelTest {
    private fun bloque(sigla: String, dia: Int, bloque: Int) =
        EnrolledClassBlock(sigla, sigla, "1", dia, bloque, "F-102", null, null, "Cátedra")

    private val horario = listOf(
        bloque("MAT021", 1, 3), bloque("MAT021", 1, 4), bloque("MAT021", 1, 5),
        bloque("MAT021", 1, 11), bloque("FIS110", 3, 1)
    )

    @Test
    fun uneBloquesSeguidosYSeparaLosDemas() {
        val clases = clasesDelDia(horario, 1)
        assertEquals(listOf(580, 965), clases.map { it.inicio })
        assertEquals(735, clases.first().fin)
    }

    @Test
    fun encuentraLaClaseEnCursoOLaSiguiente() {
        assertTrue(proximaClase(horario, 1, 600)!!.enCurso)
        assertEquals(965, proximaClase(horario, 1, 735)!!.clase.inicio)
        assertEquals(2, proximaClase(horario, 1, 1200)!!.enDias)
        // Domingo: la siguiente es el martes
        assertEquals(2, proximaClase(horario, 6, 600)!!.enDias)
    }
}
