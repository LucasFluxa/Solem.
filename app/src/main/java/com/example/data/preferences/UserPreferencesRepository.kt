package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import androidx.compose.runtime.Immutable
import java.io.IOException
import kotlinx.coroutines.flow.first

val Context.userDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

@Immutable
data class UserPreferences(
    val selectedCampus: String = "Casa Central Valparaíso",
    val selectedCarreraCodigo: String = "",
    val selectedCarreraNombre: String = "",
    val selectedPlanTipo: String = "NUEVA", // "NUEVA" o "ANTIGUA"
    val selectedPeriodo: String = "2026-2",
    val periodoReciente: String = "2026-2", // el semestre más nuevo presente en los datos
    val misRamosInscritos: Set<String> = emptySet(), // Siglas inscritas en mi horario
    val misParalelosInscritos: Set<String> = emptySet(), // Formato "SIGLA:PARALELO:CAMPUS:PERIODO"
    val clasesIntercaladas: Set<String> = emptySet(), // Formato "SIGLA1:PAR1:SIGLA2:PAR2:FIRST_SIGLA"
    val topesIgnorados: Set<String> = emptySet(), // Formato "SIGLA1:SIGLA2"
    val ramosAprobados: Set<String> = emptySet(), // Siglas de ramos aprobados en la malla
    val ramosCursando: Set<String> = emptySet(), // Siglas de ramos que está cursando
    val notificacionesClaseActivas: Boolean = true,
    val minutosAnticipacionNotificacion: Int = 15,
    val isOnboardingCompleted: Boolean = false,
    val lastDataVersion: Int = 0,
    val lastSyncUnix: Long = 0L
)

class UserPreferencesRepository(private val context: Context) {

    companion object {
        val KEY_SELECTED_CAMPUS = stringPreferencesKey("selected_campus")
        val KEY_SELECTED_CARRERA_CODIGO = stringPreferencesKey("selected_carrera_codigo")
        val KEY_SELECTED_CARRERA_NOMBRE = stringPreferencesKey("selected_carrera_nombre")
        val KEY_SELECTED_PLAN_TIPO = stringPreferencesKey("selected_plan_tipo")
        val KEY_SELECTED_PERIODO = stringPreferencesKey("selected_periodo")
        val KEY_PERIODO_RECIENTE = stringPreferencesKey("periodo_reciente")
        // Semestre más nuevo que existía cuando el usuario eligió periodo a mano
        val KEY_PERIODO_ELEGIDO_CON = stringPreferencesKey("periodo_elegido_con")
        val KEY_MIS_RAMOS_INSCRITOS = stringSetPreferencesKey("mis_ramos_inscritos")
        val KEY_MIS_PARALELOS_INSCRITOS = stringSetPreferencesKey("mis_paralelos_inscritos")
        val KEY_CLASES_INTERCALADAS = stringSetPreferencesKey("clases_intercaladas")
        val KEY_TOPES_IGNORADOS = stringSetPreferencesKey("topes_ignorados")
        val KEY_RAMOS_APROBADOS = stringSetPreferencesKey("ramos_aprobados")
        val KEY_RAMOS_CURSANDO = stringSetPreferencesKey("ramos_cursando")
        val KEY_NOTIFICACIONES_ACTIVAS = booleanPreferencesKey("notificaciones_clase_activas")
        val KEY_MINUTOS_ANTICIPACION = intPreferencesKey("minutos_anticipacion_notificacion")
        val KEY_IS_ONBOARDING_COMPLETED = booleanPreferencesKey("is_onboarding_completed")
        val KEY_LAST_DATA_VERSION = intPreferencesKey("last_data_version")
        val KEY_LAST_SYNC_UNIX = longPreferencesKey("last_sync_unix")

        @Volatile
        var cachedPreferences: UserPreferences? = null
    }

    private val repoScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO + kotlinx.coroutines.SupervisorJob())

    val userPreferencesFlow: StateFlow<UserPreferences> = context.userDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val reciente = preferences[KEY_PERIODO_RECIENTE] ?: "2026-2"
            val mapped = UserPreferences(
                selectedCampus = preferences[KEY_SELECTED_CAMPUS] ?: "Casa Central Valparaíso",
                selectedCarreraCodigo = preferences[KEY_SELECTED_CARRERA_CODIGO] ?: "",
                selectedCarreraNombre = preferences[KEY_SELECTED_CARRERA_NOMBRE] ?: "",
                selectedPlanTipo = preferences[KEY_SELECTED_PLAN_TIPO] ?: "NUEVA",
                // La elección manual vale hasta que aparece un semestre nuevo
                selectedPeriodo = preferences[KEY_SELECTED_PERIODO]
                    ?.takeIf { preferences[KEY_PERIODO_ELEGIDO_CON] == reciente } ?: reciente,
                periodoReciente = reciente,
                misRamosInscritos = preferences[KEY_MIS_RAMOS_INSCRITOS] ?: emptySet(),
                misParalelosInscritos = preferences[KEY_MIS_PARALELOS_INSCRITOS] ?: emptySet(),
                clasesIntercaladas = preferences[KEY_CLASES_INTERCALADAS] ?: emptySet(),
                topesIgnorados = preferences[KEY_TOPES_IGNORADOS] ?: emptySet(),
                ramosAprobados = preferences[KEY_RAMOS_APROBADOS] ?: emptySet(),
                ramosCursando = preferences[KEY_RAMOS_CURSANDO] ?: emptySet(),
                notificacionesClaseActivas = preferences[KEY_NOTIFICACIONES_ACTIVAS] ?: true,
                minutosAnticipacionNotificacion = preferences[KEY_MINUTOS_ANTICIPACION] ?: 15,
                isOnboardingCompleted = preferences[KEY_IS_ONBOARDING_COMPLETED] ?: false,
                lastDataVersion = preferences[KEY_LAST_DATA_VERSION] ?: 0,
                lastSyncUnix = preferences[KEY_LAST_SYNC_UNIX] ?: 0L
            )
            cachedPreferences = mapped
            mapped
        }
        .stateIn(repoScope, SharingStarted.Eagerly, cachedPreferences ?: UserPreferences())

    suspend fun savePreferences(
        campus: String,
        carreraCodigo: String,
        carreraNombre: String,
        planTipo: String = "NUEVA",
        periodo: String? = null,
        completed: Boolean = true
    ) {
        context.userDataStore.edit { preferences ->
            preferences[KEY_SELECTED_CAMPUS] = campus
            preferences[KEY_SELECTED_CARRERA_CODIGO] = carreraCodigo
            preferences[KEY_SELECTED_CARRERA_NOMBRE] = carreraNombre
            preferences[KEY_SELECTED_PLAN_TIPO] = planTipo
            if (periodo != null) {
                preferences[KEY_SELECTED_PERIODO] = periodo
                preferences[KEY_PERIODO_ELEGIDO_CON] = preferences[KEY_PERIODO_RECIENTE] ?: "2026-2"
            }
            preferences[KEY_IS_ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun updateSyncMetadata(unix: Long, version: Int) {
        context.userDataStore.edit { preferences ->
            preferences[KEY_LAST_SYNC_UNIX] = unix
            preferences[KEY_LAST_DATA_VERSION] = version
        }
    }

    suspend fun updateCampus(campus: String) {
        context.userDataStore.edit { preferences ->
            preferences[KEY_SELECTED_CAMPUS] = campus
        }
    }

    suspend fun updateCarrera(codigo: String, nombre: String) {
        context.userDataStore.edit { preferences ->
            preferences[KEY_SELECTED_CARRERA_CODIGO] = codigo
            preferences[KEY_SELECTED_CARRERA_NOMBRE] = nombre
        }
    }

    suspend fun updatePlanTipo(planTipo: String) {
        context.userDataStore.edit { preferences ->
            preferences[KEY_SELECTED_PLAN_TIPO] = planTipo
        }
    }

    suspend fun updatePeriodo(periodo: String) {
        context.userDataStore.edit { preferences ->
            preferences[KEY_SELECTED_PERIODO] = periodo
            preferences[KEY_PERIODO_ELEGIDO_CON] = preferences[KEY_PERIODO_RECIENTE] ?: "2026-2"
        }
    }

    /** Se llama tras sincronizar. El periodo 3 (corto) solo se usa si no hay otro. */
    suspend fun updatePeriodoReciente(periodos: List<String>) {
        val reciente = periodos.filter { it.endsWith("-1") || it.endsWith("-2") }.maxOrNull()
            ?: periodos.maxOrNull() ?: return
        context.userDataStore.edit { preferences ->
            preferences[KEY_PERIODO_RECIENTE] = reciente
        }
    }

    /** Lee directo del disco: el StateFlow puede no haber cargado todavía. */
    suspend fun lastSyncUnix(): Long = context.userDataStore.data.first()[KEY_LAST_SYNC_UNIX] ?: 0L

    suspend fun updateNotificationSettings(enabled: Boolean, minutesBefore: Int) {
        context.userDataStore.edit { preferences ->
            preferences[KEY_NOTIFICACIONES_ACTIVAS] = enabled
            preferences[KEY_MINUTOS_ANTICIPACION] = minutesBefore
        }
    }

    suspend fun enrollParalelo(sigla: String, paralelo: String, campus: String, periodo: String = userPreferencesFlow.value.selectedPeriodo) {
        val cleanSigla = sigla.trim().uppercase()
        context.userDataStore.edit { preferences ->
            val currentRamos = preferences[KEY_MIS_RAMOS_INSCRITOS]?.toMutableSet() ?: mutableSetOf()
            val currentParalelos = preferences[KEY_MIS_PARALELOS_INSCRITOS]?.toMutableSet() ?: mutableSetOf()

            // Eliminar inscripciones anteriores de la MISMA sigla exacta (ej. MAT070 no borra MAT070T)
            currentParalelos.removeAll { entry ->
                entry.split(":").firstOrNull()?.equals(cleanSigla, ignoreCase = true) == true
            }

            currentRamos.add(cleanSigla)
            currentParalelos.add("$cleanSigla:$paralelo:$campus:$periodo")

            preferences[KEY_MIS_RAMOS_INSCRITOS] = currentRamos
            preferences[KEY_MIS_PARALELOS_INSCRITOS] = currentParalelos
        }
    }

    suspend fun unenrollRamo(sigla: String) {
        val cleanSigla = sigla.trim().uppercase()
        context.userDataStore.edit { preferences ->
            val currentRamos = preferences[KEY_MIS_RAMOS_INSCRITOS]?.toMutableSet() ?: mutableSetOf()
            val currentParalelos = preferences[KEY_MIS_PARALELOS_INSCRITOS]?.toMutableSet() ?: mutableSetOf()

            currentRamos.remove(cleanSigla)
            // Elimina estrictamente la sigla exacta (ej. borrar MAT070T no borra MAT070)
            currentParalelos.removeAll { entry ->
                entry.split(":").firstOrNull()?.equals(cleanSigla, ignoreCase = true) == true
            }

            preferences[KEY_MIS_RAMOS_INSCRITOS] = currentRamos
            preferences[KEY_MIS_PARALELOS_INSCRITOS] = currentParalelos
        }
    }

    suspend fun unenrollParalelo(sigla: String, paralelo: String) {
        val cleanSigla = sigla.trim().uppercase()
        context.userDataStore.edit { preferences ->
            val currentRamos = preferences[KEY_MIS_RAMOS_INSCRITOS]?.toMutableSet() ?: mutableSetOf()
            val currentParalelos = preferences[KEY_MIS_PARALELOS_INSCRITOS]?.toMutableSet() ?: mutableSetOf()

            currentParalelos.removeAll { entry ->
                val parts = entry.split(":")
                val s = parts.getOrNull(0) ?: ""
                val p = parts.getOrNull(1) ?: ""
                s.equals(cleanSigla, ignoreCase = true) && p == paralelo
            }

            // Si ya no quedan paralelos de esa sigla, quitar de misRamosInscritos
            val stillHasParalelos = currentParalelos.any { entry ->
                entry.split(":").firstOrNull()?.equals(cleanSigla, ignoreCase = true) == true
            }
            if (!stillHasParalelos) {
                currentRamos.remove(cleanSigla)
            }

            preferences[KEY_MIS_RAMOS_INSCRITOS] = currentRamos
            preferences[KEY_MIS_PARALELOS_INSCRITOS] = currentParalelos
        }
    }

    suspend fun clearHorario() {
        context.userDataStore.edit { preferences ->
            preferences[KEY_MIS_RAMOS_INSCRITOS] = emptySet()
            preferences[KEY_MIS_PARALELOS_INSCRITOS] = emptySet()
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.userDataStore.edit { preferences ->
            preferences[KEY_IS_ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun toggleRamoAprobado(sigla: String) {
        context.userDataStore.edit { preferences ->
            val aprobados = preferences[KEY_RAMOS_APROBADOS]?.toMutableSet() ?: mutableSetOf()

            if (aprobados.contains(sigla)) {
                aprobados.remove(sigla)
            } else {
                aprobados.add(sigla)
            }

            preferences[KEY_RAMOS_APROBADOS] = aprobados
        }
    }

    suspend fun setRamoAprobado(sigla: String, aprobado: Boolean) {
        context.userDataStore.edit { preferences ->
            val aprobados = preferences[KEY_RAMOS_APROBADOS]?.toMutableSet() ?: mutableSetOf()
            if (aprobado) {
                aprobados.add(sigla)
            } else {
                aprobados.remove(sigla)
            }
            preferences[KEY_RAMOS_APROBADOS] = aprobados
        }
    }

    suspend fun setClasesIntercaladas(
        sigla1: String,
        par1: String,
        sigla2: String,
        par2: String,
        firstSigla: String
    ) {
        val s1 = sigla1.trim().uppercase()
        val s2 = sigla2.trim().uppercase()
        val p1 = par1.trim().replace("P", "")
        val p2 = par2.trim().replace("P", "")
        val first = firstSigla.trim().uppercase()
        val entry = "${s1}:${p1}:${s2}:${p2}:${first}"

        context.userDataStore.edit { preferences ->
            val current = preferences[KEY_CLASES_INTERCALADAS]?.toMutableSet() ?: mutableSetOf()
            // Eliminar entradas previas de este par
            current.removeAll {
                (it.startsWith("${s1}:${p1}:${s2}:${p2}") || it.startsWith("${s2}:${p2}:${s1}:${p1}"))
            }
            current.add(entry)
            preferences[KEY_CLASES_INTERCALADAS] = current
        }
    }

    suspend fun removeClasesIntercaladas(sigla: String) {
        val cleanSigla = sigla.trim().uppercase()
        context.userDataStore.edit { preferences ->
            val current = preferences[KEY_CLASES_INTERCALADAS]?.toMutableSet() ?: mutableSetOf()
            current.removeAll { it.contains(cleanSigla) }
            preferences[KEY_CLASES_INTERCALADAS] = current
        }
    }

    suspend fun ignoreTope(sigla1: String, sigla2: String) {
        val s1 = sigla1.trim().uppercase()
        val s2 = sigla2.trim().uppercase()
        val entry = if (s1 <= s2) "${s1}:${s2}" else "${s2}:${s1}"

        context.userDataStore.edit { preferences ->
            val current = preferences[KEY_TOPES_IGNORADOS]?.toMutableSet() ?: mutableSetOf()
            current.add(entry)
            preferences[KEY_TOPES_IGNORADOS] = current
        }
    }

    suspend fun resetAvance() {
        context.userDataStore.edit { preferences ->
            preferences[KEY_RAMOS_APROBADOS] = emptySet()
            preferences[KEY_RAMOS_CURSANDO] = emptySet()
        }
    }
}
