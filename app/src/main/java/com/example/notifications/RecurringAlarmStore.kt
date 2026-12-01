package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.WeeklyAlarmTime
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** Independent, bounded store and single inexact wakeup. All public operations run on IO. */
internal object RecurringAlarmStore {
    const val MAX_ALARMS = 32
    private const val PREFS = "toduno_recurring_alarms"
    private const val KEY = "alarms_v1"
    const val CHANNEL = "toduno_recurring_clock"
    private const val ACTION = "com.example.action.RECURRING_ALARM"
    private const val REQUEST = 7910
    private const val MAX_LATENESS = 2 * 60 * 60 * 1000L

    data class Entry(val id: String, val hour: Int, val minute: Int, val days: Int,
        val enabled: Boolean, val nextMillis: Long = 0L)
    data class Snapshot(val entries: List<Entry> = emptyList(), val loaded: Boolean = false,
        val error: Boolean = false)

    private val lock = Any()
    private val mutable = MutableStateFlow(Snapshot())
    val state = mutable.asStateFlow()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun read(context: Context): List<Entry> {
        val raw = prefs(context).getString(KEY, "[]") ?: "[]"
        val array = JSONArray(raw)
        require(array.length() <= MAX_ALARMS)
        return (0 until array.length()).map { index ->
            val row = array.getJSONObject(index)
            val id = row.getString("id")
            require(UUID.fromString(id).toString() == id)
            val hour = row.getInt("hour")
            val minute = row.getInt("minute")
            val days = row.getInt("days")
            require(hour in 0..23 && minute in 0..59 && days in 1..127)
            Entry(id, hour, minute, days, row.getBoolean("enabled"), row.getLong("next"))
        }.also { rows -> require(rows.map { it.id }.distinct().size == rows.size) }
    }

    private fun write(context: Context, rows: List<Entry>) {
        val array = JSONArray()
        rows.forEach { row ->
            array.put(JSONObject().put("id", row.id).put("hour", row.hour)
                .put("minute", row.minute).put("days", row.days).put("enabled", row.enabled)
                .put("next", row.nextMillis))
        }
        check(prefs(context).edit().putString(KEY, array.toString()).commit())
    }

    /** Portable definition only; absolute trigger times are never exported or trusted. */
    fun exportBackup(context: Context): JSONArray = synchronized(lock) {
        JSONArray().apply {
            read(context).forEach { row ->
                put(JSONObject().put("id", row.id).put("hour", row.hour)
                    .put("minute", row.minute).put("days", row.days).put("enabled", row.enabled))
            }
        }
    }

    private fun mergeDefinitions(existing: List<Entry>, incoming: JSONArray, now: Long, zone: TimeZone): List<Entry> {
        val ids = existing.mapTo(HashSet()) { it.id }
        val merged = existing.toMutableList()
        for (i in 0 until incoming.length()) {
            val row = incoming.getJSONObject(i)
            val id = row.getString("id")
            if (!ids.add(id)) continue
            require(merged.size < MAX_ALARMS) { "Demasiadas alarmas tras combinar los datos" }
            merged.add(next(Entry(id, row.getInt("hour"), row.getInt("minute"),
                row.getInt("days"), row.getBoolean("enabled")), now, zone))
        }
        return merged
    }

    /** Called only after strict portable-format validation. Recheck capacity on actual merge. */
    fun preflightBackup(context: Context, incoming: JSONArray) = synchronized(lock) {
        mergeDefinitions(read(context), incoming, System.currentTimeMillis(), TimeZone.getDefault())
        Unit
    }

    /** Existing definitions and scheduled occurrences win on UUID collisions. */
    fun importBackup(context: Context, incoming: JSONArray): Int = synchronized(lock) {
        val rows = read(context)
        val merged = mergeDefinitions(rows, incoming, System.currentTimeMillis(), TimeZone.getDefault())
        publish(context, merged)
        check(!mutable.value.error) { "Recurring alarm scheduling failed after persistence" }
        merged.size - rows.size
    }

    private fun intent(context: Context) = Intent(context, RecurringAlarmReceiver::class.java)
        .setAction(ACTION)

    fun canScheduleExactly(context: Context): Boolean {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return Build.VERSION.SDK_INT < 31 || manager.canScheduleExactAlarms()
    }

    private fun schedule(context: Context, rows: List<Entry>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val next = rows.filter { it.enabled && it.nextMillis > 0 }.minOfOrNull { it.nextMillis }
        if (next == null) {
            val old = PendingIntent.getBroadcast(context, REQUEST, intent(context),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
            if (old != null) { alarmManager.cancel(old); old.cancel() }
        } else {
            val pending = PendingIntent.getBroadcast(context, REQUEST, intent(context),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            if (canScheduleExactly(context)) {
                try {
                    val show = PendingIntent.getActivity(context, REQUEST + 1,
                        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(next, show), pending)
                } catch (_: SecurityException) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
                }
            } else alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
        }
    }

    private fun next(row: Entry, now: Long, zone: TimeZone): Entry =
        row.copy(nextMillis = if (row.enabled) WeeklyAlarmTime.next(now, zone, row.hour, row.minute, row.days) ?: 0L else 0L)

    private fun publish(context: Context, rows: List<Entry>) {
        write(context, rows)
        val success = runCatching { schedule(context, rows) }.isSuccess
        mutable.value = Snapshot(rows, loaded = true, error = !success)
    }

    private fun transact(context: Context, block: (List<Entry>) -> List<Entry>) = synchronized(lock) {
        try {
            val rows = read(context)
            publish(context, block(rows))
        } catch (_: Exception) {
            mutable.value = mutable.value.copy(loaded = true, error = true)
        }
    }

    /** Recover future schedules. A clock/zone change recomputes every civil occurrence. */
    fun reconcile(context: Context, recompute: Boolean = false) = transact(context) { rows ->
        val now = System.currentTimeMillis()
        val zone = TimeZone.getDefault()
        rows.map { row ->
            if (recompute || row.nextMillis <= 0L || row.nextMillis <= now - MAX_LATENESS || !row.enabled)
                next(row, now, zone) else row
        }
    }

    fun save(context: Context, id: String?, hour: Int, minute: Int, days: Int) = transact(context) { rows ->
        require(hour in 0..23 && minute in 0..59 && days in 1..127)
        val old = rows.firstOrNull { it.id == id }
        require(id == null || old != null)
        require(old != null || rows.size < MAX_ALARMS)
        val entry = next(Entry(old?.id ?: UUID.randomUUID().toString(), hour, minute,
            days, old?.enabled ?: true), System.currentTimeMillis(), TimeZone.getDefault())
        rows.filterNot { it.id == entry.id } + entry
    }

    fun setEnabled(context: Context, id: String, enabled: Boolean) = transact(context) { rows ->
        rows.map { if (it.id == id) next(it.copy(enabled = enabled), System.currentTimeMillis(),
            TimeZone.getDefault()) else it }
    }

    fun delete(context: Context, id: String) = transact(context) { rows -> rows.filterNot { it.id == id } }

    fun receive(context: Context, action: String?) {
        if (action != ACTION) return
        synchronized(lock) {
            try {
                val now = System.currentTimeMillis()
                val zone = TimeZone.getDefault()
                val rows = read(context)
                val due = rows.filter { it.enabled && it.nextMillis in 1..now }
                val dueIds = due.mapTo(HashSet()) { it.id }
                // Persist advancement first: duplicate or stale broadcasts cannot replay an occurrence.
                publish(context, rows.map { if (it.id in dueIds) next(it, now, zone) else it })
                due.filter { now - it.nextMillis <= MAX_LATENESS }.forEach { row ->
                    // Failure of one notification must not prevent subsequent due rows from being attempted.
                    runCatching { notify(context, row) }
                }
            } catch (_: Exception) {
                mutable.value = mutable.value.copy(loaded = true, error = true)
            }
        }
    }

    private fun notify(context: Context, row: Entry) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Alarmas recurrentes",
                NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Avisos programados del reloj TodUno"
                enableVibration(true)
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
            })
        }
        val open = PendingIntent.getActivity(context, REQUEST,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val time = "%02d:%02d".format(Locale.US, row.hour, row.minute)
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher).setContentTitle("Alarma TodUno · $time")
            .setContentText("Aviso recurrente programado").setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH).setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(open)
        if (Build.VERSION.SDK_INT < 26) builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        try { nm.notify("recurring:" + row.id, REQUEST, builder.build()) } catch (_: SecurityException) { }
    }
}

class RecurringAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val action = intent.action
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
                    Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED,
                    AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED ->
                        RecurringAlarmStore.reconcile(app, recompute = true)
                    else -> RecurringAlarmStore.receive(app, action)
                }
            } finally { pending.finish() }
        }
    }
}
