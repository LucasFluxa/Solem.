package com.example.notification

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.example.data.local.entity.BloqueHorarioEntity
import com.example.ui.horario.HorarioViewModel

/** Mantiene las alarmas al día con el horario y los ajustes, en cualquier pestaña. */
@Composable
fun ClassReminderScheduler(viewModel: HorarioViewModel) {
    val bloques by viewModel.miHorarioBloques.collectAsState()
    val prefs by viewModel.userPreferences.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(bloques, prefs.notificacionesClaseActivas, prefs.minutosAnticipacionNotificacion, prefs.selectedPeriodo) {
        // Lista vacía con ramos inscritos = todavía cargando: no borrar lo programado
        val cargando = bloques.isEmpty() && prefs.notificacionesClaseActivas &&
                prefs.misParalelosInscritos.any { it.endsWith(":${prefs.selectedPeriodo}") }
        if (cargando) return@LaunchedEffect

        ClassNotificationHelper.scheduleClassReminders(
            context = context,
            bloques = bloques.map {
                BloqueHorarioEntity(
                    paraleloId = "${it.campus}_${it.periodo}_${it.sigla}_${it.paralelo}",
                    sigla = it.sigla,
                    paralelo = it.paralelo,
                    campus = it.campus ?: "",
                    dia = it.dia,
                    bloque = it.bloque,
                    profesor = it.profesor,
                    sala = it.sala,
                    tipo = it.tipo ?: "Cátedra",
                    periodo = it.periodo
                )
            },
            nombresAsignaturas = bloques.associate { it.sigla to it.asignaturaNombre },
            enabled = prefs.notificacionesClaseActivas,
            minutesBefore = prefs.minutosAnticipacionNotificacion
        )
    }
}
