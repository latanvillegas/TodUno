package com.example.voice

import android.content.Context
import com.example.domain.LunarAstronomer
import com.example.domain.SimpleDate
import com.example.notifications.RecurringAlarmStore
import com.example.notifications.SeleniaAlertManager
import com.example.ui.AppDestination
import com.example.ui.ClockSubTab
import com.example.ui.SeleniaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.util.Locale

internal sealed interface VoiceAction {
    fun confirmation(): String
    suspend fun execute(context: Context, vm: SeleniaViewModel): String

    data class Timer(val seconds: Int) : VoiceAction {
        override fun confirmation() = "¿Iniciar un temporizador de $seconds segundos? Esto reemplazará el temporizador principal."
        override suspend fun execute(context: Context, vm: SeleniaViewModel): String {
            if (!SeleniaAlertManager.hasNotificationPermission(context))
                return "Autoriza las notificaciones desde Ajustes o el temporizador antes de iniciar por voz."
            vm.selectTimerPresetSeconds(seconds)
            vm.toggleTimerStartPause()
            vm.selectClockSubTab(ClockSubTab.TIMER)
            vm.navigateTo(AppDestination.CLOCK)
            return if (vm.uiState.value.timerRunning) "Temporizador iniciado." else "No se inició el temporizador."
        }
    }

    data class Alarm(val hour: Int, val minute: Int) : VoiceAction {
        override fun confirmation() = "¿Crear una alarma recurrente todos los días a las ${format(hour, minute)}?"
        override suspend fun execute(context: Context, vm: SeleniaViewModel): String = withContext(Dispatchers.IO) {
            if (!SeleniaAlertManager.hasNotificationPermission(context))
                return@withContext "Autoriza las notificaciones antes de crear una alarma por voz."
            RecurringAlarmStore.reconcile(context)
            val before = RecurringAlarmStore.state.value
            if (before.error) return@withContext "No se pudo leer las alarmas."
            if (before.entries.size >= RecurringAlarmStore.MAX_ALARMS) return@withContext "Se alcanzó el límite de alarmas."
            RecurringAlarmStore.save(context, null, hour, minute, 127)
            val after = RecurringAlarmStore.state.value
            if (after.error || after.entries.size != before.entries.size + 1)
                "Revisa el reloj: no se pudo confirmar la programación de la alarma."
            else if (!RecurringAlarmStore.canScheduleExactly(context))
                "Alarma diaria guardada. Android puede retrasar el aviso porque no se permite programación exacta."
            else "Alarma diaria guardada a las ${format(hour, minute)}."
        }
    }

    data class Reminder(val date: SimpleDate, val title: String, val hour: Int, val minute: Int) : VoiceAction {
        override fun confirmation() = "¿Guardar el recordatorio «$title» el ${date.formatSpanishLong()} a las ${format(hour, minute)}?"
        override suspend fun execute(context: Context, vm: SeleniaViewModel): String {
            if (!SeleniaAlertManager.hasNotificationPermission(context)) return "Autoriza las notificaciones antes de guardar recordatorios por voz."
            return vm.addVoiceReminder(date, title, hour, minute)
        }
    }

    companion object {
        private val timer = Regex("^(?:inicia|pon|programa) (?:un )?temporizador (?:de )?(\\d{1,5}|uno|un|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez|quince|veinte|treinta) (segundos?|minutos?|horas?)$")
        private val alarm = Regex("^(?:pon|crea|programa) (?:una )?alarma(?: diaria)? a las (\\d{1,2}):(\\d{2})$")
        private val reminder = Regex("^recuerdame (.{1,180}) (hoy|manana) a las (\\d{1,2}):(\\d{2})$")
        private val numbers = listOf("cero", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve", "diez")
        fun format(hour: Int, minute: Int) = String.format(Locale.US, "%02d:%02d", hour, minute)
        fun parse(raw: String, today: SimpleDate = LunarAstronomer.today()): VoiceAction? {
            if (raw.length > 256) return null
            val clean = raw.trim().trim('¿', '?', '.', '¡', '!').trim()
            val q = Normalizer.normalize(clean.lowercase(Locale.ROOT), Normalizer.Form.NFD)
                .replace(Regex("\\p{M}+"), "").replace(Regex("\\s+"), " ").trim()
            timer.matchEntire(q)?.let {
                val n = it.groupValues[1]
                val amount = n.toIntOrNull() ?: when (n) {
                    "un" -> 1; "quince" -> 15; "veinte" -> 20; "treinta" -> 30
                    else -> numbers.indexOf(n)
                }
                val multiplier = when { it.groupValues[2].startsWith("hora") -> 3600L
                    it.groupValues[2].startsWith("minuto") -> 60L; else -> 1L }
                val seconds = amount * multiplier
                return if (seconds in 1..86399) Timer(seconds.toInt()) else null
            }
            alarm.matchEntire(q)?.let {
                val h = it.groupValues[1].toInt(); val m = it.groupValues[2].toInt()
                return if (h in 0..23 && m in 0..59) Alarm(h,m) else null
            }
            // Preserve the user's original title and accents.
            val original = Regex("^recu[eé]rdame (.{1,180}) (hoy|mañana|manana) a las (\\d{1,2}):(\\d{2})$", RegexOption.IGNORE_CASE).matchEntire(clean)
            if (reminder.matches(q) && original != null) {
                val h = original.groupValues[3].toInt(); val m = original.groupValues[4].toInt()
                if (h !in 0..23 || m !in 0..59) return null
                val date = if (original.groupValues[2].equals("hoy", true)) today else LunarAstronomer.addDays(today, 1)
                return Reminder(date, original.groupValues[1].trim(), h, m)
            }
            return null
        }
    }
}
