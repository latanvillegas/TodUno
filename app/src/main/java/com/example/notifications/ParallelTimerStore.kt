package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.os.Build
import android.provider.Settings
import com.example.domain.ParallelTimer
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** Separate from the original timer; one wakeup for the earliest active deadline. */
internal object ParallelTimerStore {
    const val LIMIT = 12
    private const val ACTION = "com.example.action.PARALLEL_TIMER"
    private const val REQUEST = 7911
    private const val MAX_DURATION = 86400000L
    private val lock = Any()
    data class Snapshot(val rows: List<ParallelTimer> = emptyList(), val loaded: Boolean = false, val error: Boolean = false)
    private val mutable = MutableStateFlow(Snapshot())
    val state = mutable.asStateFlow()
    fun bootCount(context: Context): Int = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
    }.getOrDefault(-1)
    private fun prefs(context: Context) = context.getSharedPreferences("toduno_parallel_timers", Context.MODE_PRIVATE)
    private fun load(context: Context): List<ParallelTimer> {
        val array = JSONArray(prefs(context).getString("timers", "[]") ?: "[]")
        require(array.length() <= LIMIT)
        return (0 until array.length()).map { i ->
            val row = array.getJSONObject(i)
            ParallelTimer(row.getString("id"), row.getString("label"), row.getLong("duration"),
                row.getLong("paused"), row.getLong("elapsed"), row.getLong("wall"), row.getInt("boot")).also {
                require(UUID.fromString(it.id).toString() == it.id && it.label.length in 1..80 &&
                    it.durationMs in 1000L..MAX_DURATION && it.pausedMs in 0L..it.durationMs &&
                    it.elapsedDeadline >= 0L && it.wallDeadline >= 0L)
            }
        }.also { require(it.map { row -> row.id }.distinct().size == it.size) }
    }
    private fun save(context: Context, rows: List<ParallelTimer>) {
        val array = JSONArray()
        rows.forEach { row -> array.put(JSONObject().put("id", row.id).put("label", row.label)
            .put("duration", row.durationMs).put("paused", row.pausedMs).put("elapsed", row.elapsedDeadline)
            .put("wall", row.wallDeadline).put("boot", row.bootCount)) }
        check(prefs(context).edit().putString("timers", array.toString()).commit())
    }
    private fun schedule(context: Context, rows: List<ParallelTimer>) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ParallelTimerReceiver::class.java).setAction(ACTION)
        val pending = PendingIntent.getBroadcast(context, REQUEST, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val next = rows.filter { it.running }.minOfOrNull { it.elapsedDeadline }
        if (next == null) { manager.cancel(pending); pending.cancel(); return }
        if (RecurringAlarmStore.canScheduleExactly(context)) {
            try { manager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, next, pending) }
            catch (_: SecurityException) { manager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, next, pending) }
        } else manager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, next, pending)
    }
    private fun transact(context: Context, change: (List<ParallelTimer>, Long, Long, Int) -> List<ParallelTimer>) = synchronized(lock) {
        try {
            val elapsed = SystemClock.elapsedRealtime()
            val wall = System.currentTimeMillis()
            val boot = bootCount(context)
            val recovered = load(context).map { it.recover(elapsed, wall, boot) }
            val due = recovered.filter { it.running && it.remaining(elapsed, wall, boot) == 0L }
            val ids = due.mapTo(HashSet()) { it.id }
            val updated = change(recovered.map { if (it.id in ids) it.pause(elapsed, wall, boot) else it }, elapsed, wall, boot)
            save(context, updated)
            val scheduled = runCatching { schedule(context, updated) }.isSuccess
            mutable.value = Snapshot(updated, true, !scheduled)
            due.forEach {
                runCatching { SeleniaAlertManager.postNotification(context, REQUEST, "Temporizador completado",
                    it.label, true, "parallel:" + it.id) }
            }
        } catch (_: Exception) {
            mutable.value = mutable.value.copy(loaded = true, error = true)
        }
    }
    /** Portable snapshot: restored paused, no stale absolute deadlines or surprise notifications. */
    fun exportBackup(context: Context): JSONArray = synchronized(lock) {
        val elapsed = SystemClock.elapsedRealtime()
        val wall = System.currentTimeMillis()
        val boot = bootCount(context)
        JSONArray().apply {
            load(context).forEach { row ->
                put(JSONObject().put("id", row.id).put("label", row.label)
                    .put("durationMs", row.durationMs).put("remainingMs", row.remaining(elapsed, wall, boot)))
            }
        }
    }
    fun decodeBackup(array: JSONArray): List<ParallelTimer> {
        require(array.length() <= LIMIT)
        val ids = HashSet<String>()
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val id = item.opt("id") as? String ?: error("Identificador inválido")
            val label = item.opt("label") as? String ?: error("Nombre inválido")
            require(UUID.fromString(id).toString() == id && ids.add(id) && label.length in 1..80 &&
                label.isNotBlank() && label.none(Char::isISOControl))
            fun integer(key: String): Long {
                val number = item.opt(key)
                require(number is Int || number is Long)
                return (number as Number).toLong()
            }
            val duration = integer("durationMs")
            val remaining = integer("remainingMs")
            require(duration in 1000L..MAX_DURATION && remaining in 0L..duration)
            ParallelTimer(id, label, duration, remaining)
        }
    }
    fun preflightBackup(context: Context, array: JSONArray) = synchronized(lock) {
        val rows = load(context)
        val incoming = decodeBackup(array)
        require((rows.map { it.id } + incoming.map { it.id }).distinct().size <= LIMIT)
    }
    fun importBackup(context: Context, array: JSONArray) = synchronized(lock) {
        preflightBackup(context, array)
        val incoming = decodeBackup(array)
        transact(context) { rows, _, _, _ -> rows + incoming.filter { candidate -> rows.none { it.id == candidate.id } } }
        check(!mutable.value.error) { "No se pudieron restaurar los temporizadores" }
    }
    fun reconcile(context: Context) = transact(context) { rows, _, _, _ -> rows }
    fun add(context: Context, label: String, seconds: Long) = transact(context) { rows, _, _, _ ->
        require(rows.size < LIMIT && label.trim().length in 1..80 && seconds in 1..86400)
        rows + ParallelTimer(UUID.randomUUID().toString(), label.trim(), seconds * 1000L, seconds * 1000L)
    }
    fun toggle(context: Context, id: String) = transact(context) { rows, elapsed, wall, boot ->
        rows.map { if (it.id != id) it else if (it.running) it.pause(elapsed, wall, boot) else it.start(elapsed, wall, boot) }
    }
    fun reset(context: Context, id: String) = transact(context) { rows, _, _, _ -> rows.map { if (it.id == id) it.reset() else it } }
    fun delete(context: Context, id: String) = transact(context) { rows, _, _, _ -> rows.filterNot { it.id == id } }
}
class ParallelTimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { ParallelTimerStore.reconcile(context.applicationContext) } finally { pending.finish() }
        }
    }
}
