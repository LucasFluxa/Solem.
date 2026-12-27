package com.example.data.siga

/** Lectura de la tabla "Avance curricular" de SIGA. */

data class RamoSiga(
    val sigla: String,
    val paralelo: String,
    val creditos: Int,
    val nota: Int?,
    val evaluacion: String,
    val estado: String,
    val periodo: String // "2026-2"
) {
    val aprobado get() = evaluacion.equals("Aprobada", ignoreCase = true)
    private val evaluado get() = aprobado || evaluacion.equals("Reprobada", ignoreCase = true)

    /** Inscrito y todavía sin nota final (un retiro no cuenta). */
    val enCurso get() = estado.startsWith("Inscrit", ignoreCase = true) && !evaluado
    val cuentaParaPromedio get() = evaluado && nota != null
}

private val PERIODO = Regex("per[ií]odo:?\\s*(\\d{4})\\s*-\\s*(\\d)", RegexOption.IGNORE_CASE)
private val SIGLA = Regex("[A-Z]{2,4}\\d{2,6}[A-Z]?")

/**
 * [filas] son las celdas de cada fila. Columnas de un ramo:
 * sigla, asignatura, profesor, paralelo, créditos, nota, evaluación, estado.
 */
fun leerAvance(filas: List<List<String>>): List<RamoSiga> {
    var periodo: String? = null
    return filas.mapNotNull { fila ->
        val celdas = fila.map { it.replace('\u00a0', ' ').trim() }
        PERIODO.find(celdas.firstOrNull().orEmpty())?.let {
            periodo = "${it.groupValues[1]}-${it.groupValues[2]}"
            return@mapNotNull null
        }
        val actual = periodo ?: return@mapNotNull null
        if (celdas.size < 8 || !SIGLA.matches(celdas[0])) return@mapNotNull null
        RamoSiga(
            sigla = celdas[0],
            paralelo = celdas[3],
            creditos = celdas[4].toIntOrNull() ?: 0,
            nota = celdas[5].toIntOrNull(),
            evaluacion = celdas[6].replace(Regex("\\s+"), " "),
            estado = celdas[7],
            periodo = actual
        )
    }
}

/** Promedio ponderado por créditos de los ramos con nota final, o null si no hay. */
fun promedioPonderado(ramos: List<RamoSiga>): Double? {
    val conNota = ramos.filter { it.cuentaParaPromedio && it.creditos > 0 }
    val creditos = conNota.sumOf { it.creditos }
    if (creditos == 0) return null
    return conNota.sumOf { (it.nota!! * it.creditos).toDouble() } / creditos
}
