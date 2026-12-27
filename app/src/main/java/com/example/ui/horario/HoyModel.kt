package com.example.ui.horario

/** Lógica de la próxima clase, sin Compose para poder probarla. Los tiempos son minutos desde las 00:00. */

private val INICIOS = intArrayOf(495, 580, 665, 750, 880, 965, 1050, 1135, 1220, 1305)
private const val DURACION = 70

data class ClaseDelDia(val inicio: Int, val fin: Int, val clase: EnrolledClassBlock)

/** La clase en curso o la siguiente. [enDias] = 0 es hoy. */
data class Proxima(val clase: ClaseDelDia, val enDias: Int, val enCurso: Boolean)

/** Hora de inicio del módulo que contiene a [bloque] (1-2, 3-4, ...). */
fun inicioDeBloque(bloque: Int): Int = INICIOS[((bloque - 1) / 2).coerceIn(0, INICIOS.lastIndex)]

/** Une los bloques seguidos de un mismo ramo en una sola clase. */
fun clasesDelDia(bloques: List<EnrolledClassBlock>, dia: Int): List<ClaseDelDia> =
    bloques.filter { it.dia == dia && it.bloque in 1..INICIOS.size * 2 }
        .groupBy { listOf(it.sigla, it.paralelo, it.tipo) }
        .flatMap { (_, grupo) ->
            val tramos = mutableListOf<MutableList<EnrolledClassBlock>>()
            grupo.distinctBy { it.bloque }.sortedBy { it.bloque }.forEach { b ->
                val tramo = tramos.lastOrNull()
                // Seguidos = mismo módulo de dos bloques o el inmediatamente siguiente
                if (tramo != null && (b.bloque - 1) / 2 - (tramo.last().bloque - 1) / 2 <= 1) tramo.add(b)
                else tramos.add(mutableListOf(b))
            }
            tramos.map {
                ClaseDelDia(inicioDeBloque(it.first().bloque), inicioDeBloque(it.last().bloque) + DURACION, it.first())
            }
        }
        .sortedBy { it.inicio }

/** [hoy]: 0 = lunes ... 6 = domingo. */
fun proximaClase(bloques: List<EnrolledClassBlock>, hoy: Int, ahora: Int): Proxima? {
    for (enDias in 0..7) {
        val clase = clasesDelDia(bloques, (hoy + enDias) % 7)
            .firstOrNull { enDias > 0 || it.fin > ahora }
        if (clase != null) return Proxima(clase, enDias, enDias == 0 && clase.inicio <= ahora)
    }
    return null
}

fun hora(minutos: Int): String = "%02d:%02d".format(minutos / 60, minutos % 60)
