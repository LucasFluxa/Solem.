package com.example.utils

import java.text.Normalizer

private val ACENTOS = Regex("\\p{Mn}+")
private val SEPARADORES = Regex("[,/;\n]")
private val INICIAL = Regex("[A-Z]\\.")

private fun palabras(nombre: String): List<String> =
    Normalizer.normalize(nombre.uppercase(), Normalizer.Form.NFD)
        .replace(ACENTOS, "")
        .replace(".", ". ")
        .split(" ")
        .filter { it.isNotBlank() }

/**
 * True si [bloqueProfesor] (ej. "C. ALVIAL, C. CARRASCO") incluye a [nombre]
 * (ej. "Christian Alvial"). SIGA abrevia el nombre de pila en los bloques.
 */
fun dictaBloque(nombre: String, bloqueProfesor: String?): Boolean {
    val completo = palabras(nombre)
    if (completo.isEmpty() || bloqueProfesor.isNullOrBlank()) return false
    return bloqueProfesor.split(SEPARADORES).any { parte ->
        val corto = palabras(parte)
        corto == completo || (
            corto.size >= 2 && completo.size >= 2 &&
                INICIAL.matches(corto[0]) && corto[0][0] == completo[0][0] &&
                " ${completo.drop(1).joinToString(" ")} ".contains(" ${corto.drop(1).joinToString(" ")} ")
            )
    }
}
