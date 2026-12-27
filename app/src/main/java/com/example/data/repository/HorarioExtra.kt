package com.example.data.repository

import com.example.data.dto.HorariosRootDto
import com.example.data.dto.ParaleloDetailDto
import com.squareup.moshi.Types
import java.lang.reflect.Type

/** sede -> jornada -> periodo -> sigla -> paralelo */
internal fun horariosRootType(): Type {
    fun mapa(valor: Type) = Types.newParameterizedType(Map::class.java, String::class.java, valor)
    return mapa(mapa(mapa(mapa(mapa(ParaleloDetailDto::class.java)))))
}

internal fun periodosDe(horarios: HorariosRootDto): Set<String> =
    horarios.values.flatMap { jornadas -> jornadas.values.flatMap { it.keys } }.toSet()

/**
 * Agrega a [base] los periodos de [extra] que no trae. Si la fuente ya publica un periodo
 * para una sede y jornada, manda la fuente.
 */
internal fun combinarHorarios(base: HorariosRootDto?, extra: HorariosRootDto): HorariosRootDto {
    val resultado = base.orEmpty().toMutableMap()
    extra.forEach { (sede, jornadas) ->
        val deSede = resultado[sede].orEmpty().toMutableMap()
        jornadas.forEach { (jornada, periodos) ->
            val deJornada = deSede[jornada].orEmpty().toMutableMap()
            periodos.forEach { (periodo, ramos) ->
                if (deJornada[periodo].isNullOrEmpty()) deJornada[periodo] = ramos
            }
            deSede[jornada] = deJornada
        }
        resultado[sede] = deSede
    }
    return resultado
}
