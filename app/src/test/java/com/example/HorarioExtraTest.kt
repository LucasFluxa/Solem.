package com.example

import com.example.data.dto.ParaleloDetailDto
import com.example.data.repository.combinarHorarios
import com.example.data.repository.periodosDe
import org.junit.Assert.assertEquals
import org.junit.Test

class HorarioExtraTest {
    private fun horarios(periodo: String, sigla: String) =
        mapOf("Sede" to mapOf("Diurna" to mapOf(periodo to mapOf(sigla to mapOf("1" to ParaleloDetailDto())))))

    @Test
    fun agregaElPeriodoQueFalta() {
        val total = combinarHorarios(horarios("2030-2", "AAA100"), horarios("2031-1", "BBB200"))
        assertEquals(setOf("2030-2", "2031-1"), periodosDe(total))
    }

    @Test
    fun laFuentePrevaleceSiYaPublicoElPeriodo() {
        val total = combinarHorarios(horarios("2031-1", "AAA100"), horarios("2031-1", "BBB200"))
        assertEquals(setOf("AAA100"), total.getValue("Sede").getValue("Diurna").getValue("2031-1").keys)
    }
}
