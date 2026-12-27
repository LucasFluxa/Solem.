package com.example

import com.example.data.siga.leerAvance
import com.example.data.siga.promedioPonderado
import org.junit.Assert.assertEquals
import org.junit.Test

class AvanceSigaTest {
    // Datos inventados con la forma de la tabla de SIGA
    private val filas = listOf(
        listOf("Asignaturas del período: 2030 - 1", "Créditos SCT: 12", "Asignaturas: 2"),
        listOf("Sigla", "Asignatura", "Profesor", "Paralelo", "Créd. SCT", "Nota", "Evaluación", "Estado"),
        listOf("AAA100", "UNO", "X. Y.", "3", "6", "80", "Aprobada", "Inscrita"),
        listOf("BBB200", "DOS", "X. Y.", "1", "3", "20", "Reprobada", "Inscrita"),
        listOf("Asignaturas del período: 2030 - 2", "Créditos SCT: 12", "Asignaturas: 2"),
        listOf("CCC10125", "TRES", "NN", "25", "6", "", "No ingresada", "Inscrita"),
        listOf("DDD300", "CUATRO", "NN", "2", "6", "", "No ingresada", "Retiro Temp.")
    )

    @Test
    fun leeLosRamosPorPeriodo() {
        val ramos = leerAvance(filas)
        assertEquals(4, ramos.size)
        assertEquals(listOf("AAA100"), ramos.filter { it.aprobado }.map { it.sigla })
        assertEquals(listOf("CCC10125"), ramos.filter { it.enCurso }.map { it.sigla })
        assertEquals("2030-2", ramos.last().periodo)
    }

    @Test
    fun promedioPonderaPorCreditos() {
        assertEquals(60.0, promedioPonderado(leerAvance(filas))!!, 0.001)
    }
}
