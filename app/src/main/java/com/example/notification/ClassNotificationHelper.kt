package com.example.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.local.entity.BloqueHorarioEntity
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

object ClassNotificationHelper {

    private const val TAG = "ClassNotificationHelper"
    private const val PREFS = "class_reminders"
    private const val KEY_ALARMS = "alarms"
    const val EXTRA_REQ_CODE = "EXTRA_REQ_CODE"

    fun scheduleClassReminders(
        context: Context,
        bloques: List<BloqueHorarioEntity>,
        nombresAsignaturas: Map<String, String> = emptyMap(),
        enabled: Boolean = true,
        minutesBefore: Int = 15
    ) {
        // Cancelar alarmas anteriores
        cancelAllClassReminders(context)

        if (!enabled || bloques.isEmpty()) {
            Log.d(TAG, "Recordatorios desactivados o sin bloques inscritos.")
            return
        }

        val alarms = JSONArray()

        // Agrupar bloques consecutivos por ramo y día (ej. Bloques 1-2 juntos)
        val groupedBloques = bloques.groupBy { "${it.sigla}_${it.dia}_${it.tipo}" }

        groupedBloques.forEach { (_, blockGroup) ->
            val firstBlock = blockGroup.minByOrNull { it.bloque } ?: return@forEach
            val diaSemana = when (firstBlock.dia) {
                0 -> Calendar.MONDAY
                1 -> Calendar.TUESDAY
                2 -> Calendar.WEDNESDAY
                3 -> Calendar.THURSDAY
                4 -> Calendar.FRIDAY
                5 -> Calendar.SATURDAY
                else -> return@forEach
            }

            val (startHour, startMinute) = getBlockStartTime(firstBlock.bloque)
            val reqCode = (firstBlock.sigla.hashCode() * 31 + firstBlock.dia * 7 + firstBlock.bloque) and 0x7FFFFFFF

            val bMin = blockGroup.minOfOrNull { it.bloque } ?: 1
            val bMax = blockGroup.maxOfOrNull { it.bloque } ?: 1
            val bloqueLabel = if (bMin == bMax) "Bloque $bMin" else "Bloque $bMin-$bMax"
            val horasStr = getBlockHoursString(bMin, bMax)

            alarms.put(
                JSONObject()
                    .put("reqCode", reqCode)
                    .put("diaSemana", diaSemana)
                    .put("hora", startHour)
                    .put("minuto", startMinute)
                    .put("antes", minutesBefore)
                    .put("sigla", firstBlock.sigla)
                    .put("nombre", nombresAsignaturas[firstBlock.sigla] ?: "")
                    .put("tipo", firstBlock.tipo ?: "Cátedra")
                    .put("sala", firstBlock.sala ?: "Sala por definir")
                    .put("bloque", "$bloqueLabel ($horasStr)")
            )
        }

        // Se guardan para poder cancelarlas y reprogramarlas después
        prefs(context).edit().putString(KEY_ALARMS, alarms.toString()).apply()
        forEachAlarm(context) { setNextAlarm(context, it) }
    }

    /** Programa la próxima ocurrencia de cada recordatorio guardado (tras un reinicio). */
    fun rescheduleSaved(context: Context) {
        forEachAlarm(context) { setNextAlarm(context, it) }
    }

    /** Programa la semana siguiente de la alarma que acaba de sonar. False si ya fue cancelada. */
    fun rescheduleAfterFiring(context: Context, reqCode: Int): Boolean {
        var found = false
        forEachAlarm(context) {
            if (it.getInt("reqCode") == reqCode) {
                found = true
                setNextAlarm(context, it)
            }
        }
        return found
    }

    fun cancelAllClassReminders(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        forEachAlarm(context) {
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                it.getInt("reqCode"),
                Intent(context, ClassAlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
        prefs(context).edit().remove(KEY_ALARMS).apply()
    }

    fun sendTestNotification(
        context: Context,
        sigla: String = "MAT021",
        nombre: String = "Matemáticas 1",
        tipo: String = "Cátedra",
        sala: String = "Sala F-102",
        bloqueStr: String = "Bloque 3-4 (09:40 - 10:50)",
        minutesBefore: Int = 15
    ) {
        ClassAlarmReceiver.showClassNotification(
            context = context,
            sigla = sigla,
            nombre = nombre,
            tipo = tipo,
            sala = sala,
            bloqueStr = bloqueStr,
            minutesBefore = minutesBefore
        )
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun forEachAlarm(context: Context, action: (JSONObject) -> Unit) {
        val alarms = JSONArray(prefs(context).getString(KEY_ALARMS, null) ?: return)
        for (i in 0 until alarms.length()) action(alarms.getJSONObject(i))
    }

    private fun setNextAlarm(context: Context, alarm: JSONObject) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = Calendar.getInstance()
        val trigger = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, alarm.getInt("diaSemana"))
            set(Calendar.HOUR_OF_DAY, alarm.getInt("hora"))
            set(Calendar.MINUTE, alarm.getInt("minuto"))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -alarm.getInt("antes"))
        }
        // Si la hora de esta semana ya pasó (o es ahora), queda para la próxima
        if (!trigger.after(now)) {
            trigger.add(Calendar.WEEK_OF_YEAR, 1)
        }

        val reqCode = alarm.getInt("reqCode")
        val intent = Intent(context, ClassAlarmReceiver::class.java).apply {
            putExtra(EXTRA_REQ_CODE, reqCode)
            putExtra("EXTRA_SIGLA", alarm.getString("sigla"))
            putExtra("EXTRA_NOMBRE", alarm.getString("nombre"))
            putExtra("EXTRA_TIPO", alarm.getString("tipo"))
            putExtra("EXTRA_SALA", alarm.getString("sala"))
            putExtra("EXTRA_BLOQUE", alarm.getString("bloque"))
            putExtra("EXTRA_MINUTES_BEFORE", alarm.getInt("antes"))
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.timeInMillis, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, trigger.timeInMillis, pendingIntent)
            }
        } catch (e: SecurityException) {
            // Sin permiso de alarma exacta: mejor un aviso aproximado que ninguno
            Log.w(TAG, "Permiso de alarma exacta denegado: ${e.message}")
            alarmManager.set(AlarmManager.RTC_WAKEUP, trigger.timeInMillis, pendingIntent)
        }
    }

    private fun getBlockStartTime(bloque: Int): Pair<Int, Int> = when (bloque) {
        1, 2 -> Pair(8, 15)
        3, 4 -> Pair(9, 40)
        5, 6 -> Pair(11, 5)
        7, 8 -> Pair(12, 30)
        9, 10 -> Pair(14, 40)
        11, 12 -> Pair(16, 5)
        13, 14 -> Pair(17, 30)
        15, 16 -> Pair(18, 55)
        17, 18 -> Pair(20, 20)
        19, 20 -> Pair(21, 45)
        else -> Pair(8, 15)
    }

    private fun getBlockHoursString(minB: Int, maxB: Int): String {
        val startStr = when (minB) {
            1, 2 -> "08:15"
            3, 4 -> "09:40"
            5, 6 -> "11:05"
            7, 8 -> "12:30"
            9, 10 -> "14:40"
            11, 12 -> "16:05"
            13, 14 -> "17:30"
            15, 16 -> "18:55"
            17, 18 -> "20:20"
            19, 20 -> "21:45"
            else -> "08:15"
        }
        val endStr = when (maxB) {
            1, 2 -> "09:25"
            3, 4 -> "10:50"
            5, 6 -> "12:15"
            7, 8 -> "13:40"
            9, 10 -> "15:50"
            11, 12 -> "17:15"
            13, 14 -> "18:40"
            15, 16 -> "20:05"
            17, 18 -> "21:30"
            19, 20 -> "22:55"
            else -> "09:25"
        }
        return "$startStr - $endStr"
    }
}
