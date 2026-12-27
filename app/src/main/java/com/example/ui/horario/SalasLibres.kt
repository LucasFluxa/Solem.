package com.example.ui.horario

/** Lógica de salas libres, sin Compose para poder probarla. Un módulo son dos bloques (1-2, 3-4, ...). */

const val MODULOS = 10

data class UsoSala(val sala: String?, val dia: Int, val bloque: Int)

/** [hasta] es la hora en que empieza la próxima clase de ese día, o null si no hay más. */
data class SalaLibre(val sala: String, val hasta: Int?)

private val NO_ES_SALA = Regex("GIM|CANCHA|REUNION|MUSCULACION|VIRTUAL|ONLINE|POR DEFINIR", RegexOption.IGNORE_CASE)

private fun nombreSala(sala: String?): String? = sala?.trim()?.trimStart('-')
    ?.takeIf { nombre -> nombre.any { it.isDigit() } && !NO_ES_SALA.containsMatchIn(nombre) }

/** Salas sin clases en ese día y módulo (0..9), primero las que quedan libres por más tiempo. */
fun salasLibres(usos: List<UsoSala>, dia: Int, modulo: Int): List<SalaLibre> {
    val ocupados = mutableMapOf<String, MutableSet<Int>>()
    usos.forEach { uso ->
        val sala = nombreSala(uso.sala) ?: return@forEach
        val delDia = ocupados.getOrPut(sala) { mutableSetOf() }
        if (uso.dia == dia) delDia.add((uso.bloque - 1) / 2)
    }
    return ocupados.filterValues { modulo !in it }
        .map { (sala, delDia) ->
            val siguiente = delDia.filter { it > modulo }.minOrNull()
            SalaLibre(sala, siguiente?.let { inicioDeBloque(it * 2 + 1) })
        }
        .sortedWith(compareByDescending<SalaLibre> { it.hasta ?: Int.MAX_VALUE }.thenBy { it.sala })
}

/** Día y módulo en curso, o el próximo. [dia]: 0 = lunes ... 6 = domingo. */
fun moduloPorDefecto(dia: Int, ahora: Int): Pair<Int, Int> {
    val modulo = (0 until MODULOS).firstOrNull { inicioDeBloque(it * 2 + 1) + 70 > ahora }
    return when {
        dia > 5 -> 0 to 0
        modulo != null -> dia to modulo
        dia == 5 -> 0 to 0
        else -> dia + 1 to 0
    }
}
