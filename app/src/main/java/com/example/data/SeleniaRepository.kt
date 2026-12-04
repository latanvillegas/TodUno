package com.example.data

import com.example.ui.screens.CalculatorExperience
import com.example.ui.screens.CalculatorExperienceStore
import com.example.domain.ScientificCalculatorEngine

import com.example.domain.AppearanceMode
import com.example.domain.AgendaPolicy
import com.example.notifications.RecurringAlarmStore
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.CalculationRecord
import com.example.domain.SimpleDate
import com.example.ui.CalendarNote
import com.example.ui.StopwatchLap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.seleniaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "selenia_user_preferences"
)

@Immutable
data class BackupImportSummary(
    val notesImported: Int,
    val calculationsImported: Int,
    val worldCitiesCount: Int,
    val alarmsImported: Int = 0
)

class BackupPreferencesRestoreException(cause: Exception) :
    IOException("Database merge committed; preference restore failed", cause)

class BackupAlarmsRestoreException(cause: Exception) :
    IOException("Database and preferences committed; recurring alarm restore or scheduling failed", cause)

@Immutable
data class SeleniaPersistedSettings(
    val isNorthernHemisphere: Boolean = true,
    val is24HourFormat: Boolean = true,
    val isRadiansMode: Boolean = false,
    val lunarAlertsEnabled: Boolean = false,
    val selectedWorldCityIds: List<String> = DEFAULT_WORLD_CITY_IDS,
    val watchDialPresetName: String = DEFAULT_WATCH_DIAL_PRESET,
    val stopwatchRunning: Boolean = false,
    val stopwatchAccumulatedMs: Long = 0L,
    val stopwatchStartWallEpochMs: Long = 0L,
    val stopwatchLaps: List<StopwatchLap> = emptyList(),
    val timerTotalSeconds: Int = 300,
    val timerRunning: Boolean = false,
    val timerRemainingPausedMs: Long = 300_000L,
    val timerEndWallEpochMs: Long = 0L,
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val animationsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val scientificMemory: Double = 0.0
) {
    companion object {
        val DEFAULT_WORLD_CITY_IDS: List<String> = emptyList()
        const val DEFAULT_WATCH_DIAL_PRESET: String = "SAPPHIRE_ASTRAL"
    }
}

class SeleniaRepository(
    context: Context,
    private val dao: SeleniaDao,
    private val preferencesStore: DataStore<Preferences> = context.applicationContext.seleniaDataStore
) {
    private val appContext: Context = context.applicationContext

    private object Keys {
        val SCIENTIFIC_MEMORY = androidx.datastore.preferences.core.doublePreferencesKey("scientific_memory_v1")
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode_v1")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled_v1")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled_v1")
        val IS_NORTHERN_HEMISPHERE = booleanPreferencesKey("is_northern_hemisphere")
        val IS_24_HOUR_FORMAT = booleanPreferencesKey("is_24_hour_format")
        val IS_RADIANS_MODE = booleanPreferencesKey("is_radians_mode")
        val LUNAR_ALERTS_ENABLED = booleanPreferencesKey("lunar_alerts_enabled")
        val SELECTED_WORLD_CITIES = stringPreferencesKey("user_added_world_cities_v2")
        val WATCH_DIAL_PRESET = stringPreferencesKey("watch_dial_preset_v1")

        val STOPWATCH_RUNNING = booleanPreferencesKey("stopwatch_running_v1")
        val STOPWATCH_ACCUMULATED_MS = longPreferencesKey("stopwatch_accumulated_ms_v1")
        val STOPWATCH_START_WALL_MS = longPreferencesKey("stopwatch_start_wall_ms_v1")
        val STOPWATCH_LAPS = stringPreferencesKey("stopwatch_laps_v1")

        val TIMER_TOTAL_SECONDS = intPreferencesKey("timer_total_seconds_v1")
        val TIMER_RUNNING = booleanPreferencesKey("timer_running_v1")
        val TIMER_REMAINING_PAUSED_MS = longPreferencesKey("timer_remaining_paused_ms_v1")
        val TIMER_END_WALL_MS = longPreferencesKey("timer_end_wall_ms_v1")
    }

    val notesByDateFlow: Flow<Map<String, List<CalendarNote>>> = dao.observeAllNotes()
        .map { list ->
            list.map { entity ->
                CalendarNote(
                    id = entity.id,
                    date = SimpleDate(entity.year, entity.month, entity.day),
                    title = entity.title,
                    category = entity.category,
                    reminderEnabled = entity.reminderEnabled,
                    reminderHour = entity.reminderHour.coerceIn(0, 23),
                    reminderMinute = entity.reminderMinute.coerceIn(0, 59),
                    eventStart = entity.eventStart, eventEnd = entity.eventEnd, eventZone = entity.eventZone, seriesId = entity.seriesId,
                    externalUid = entity.externalUid
                )
            }.groupBy { it.date.storageKey }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val calculationHistoryFlow: Flow<List<CalculationRecord>> = dao.observeCalculationHistory()
        .map { list ->
            list.map { entity ->
                CalculationRecord(
                    id = entity.id,
                    expression = entity.expression,
                    result = entity.result,
                    badgeLabel = entity.badgeLabel
                )
            }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val settingsFlow: Flow<SeleniaPersistedSettings> = preferencesStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val isNorthern = prefs[Keys.IS_NORTHERN_HEMISPHERE] ?: true
            syncWidgetHemispherePref(appContext, isNorthern)

            val citiesCsv = prefs[Keys.SELECTED_WORLD_CITIES]
            val parsedCities = if (citiesCsv.isNullOrBlank()) {
                emptyList()
            } else {
                citiesCsv.split("|").filter { it.isNotBlank() }.distinct()
            }
            val totalTimerSec = (prefs[Keys.TIMER_TOTAL_SECONDS] ?: 300)
                .coerceIn(MIN_TIMER_SECONDS, MAX_TIMER_SECONDS)
            SeleniaPersistedSettings(
                isNorthernHemisphere = isNorthern,
                is24HourFormat = prefs[Keys.IS_24_HOUR_FORMAT] ?: true,
                isRadiansMode = prefs[Keys.IS_RADIANS_MODE] ?: false,
                lunarAlertsEnabled = prefs[Keys.LUNAR_ALERTS_ENABLED] ?: false,
                selectedWorldCityIds = parsedCities,
                watchDialPresetName = prefs[Keys.WATCH_DIAL_PRESET]
                    ?: SeleniaPersistedSettings.DEFAULT_WATCH_DIAL_PRESET,
                stopwatchRunning = prefs[Keys.STOPWATCH_RUNNING] ?: false,
                stopwatchAccumulatedMs = prefs[Keys.STOPWATCH_ACCUMULATED_MS] ?: 0L,
                stopwatchStartWallEpochMs = prefs[Keys.STOPWATCH_START_WALL_MS] ?: 0L,
                stopwatchLaps = decodeStopwatchLaps(prefs[Keys.STOPWATCH_LAPS]),
                timerTotalSeconds = totalTimerSec,
                timerRunning = prefs[Keys.TIMER_RUNNING] ?: false,
                timerRemainingPausedMs = prefs[Keys.TIMER_REMAINING_PAUSED_MS] ?: (totalTimerSec * 1000L),
                timerEndWallEpochMs = prefs[Keys.TIMER_END_WALL_MS] ?: 0L,
                appearanceMode = AppearanceMode.fromStored(prefs[Keys.APPEARANCE_MODE]),
                animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                scientificMemory = prefs[Keys.SCIENTIFIC_MEMORY]?.takeIf { it.isFinite() } ?: 0.0
            )
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    suspend fun getPersistedSettingsSnapshot(): SeleniaPersistedSettings {
        return settingsFlow.first()
    }

    suspend fun getReminderNotes(): List<CalendarNote> {
        return dao.getNotesWithReminders().map { entity ->
            CalendarNote(
                id = entity.id,
                date = SimpleDate(entity.year, entity.month, entity.day),
                title = entity.title,
                category = entity.category,
                reminderEnabled = entity.reminderEnabled,
                reminderHour = entity.reminderHour.coerceIn(0, 23),
                reminderMinute = entity.reminderMinute.coerceIn(0, 59)
            )
        }
    }

    suspend fun createAgendaRepetitions(dates: List<SimpleDate>, title: String, category: String): Int {
        require(dates.size in 1..366 && AgendaPolicy.validTitle(title) && category.length in 1..48)
        val series = java.util.UUID.nameUUIDFromBytes((dates.joinToString(",") { it.storageKey } + "|" + title + "|" + category).toByteArray(Charsets.UTF_8)).toString()
        val rows = dates.map { date ->
            CalendarNoteEntity(dateKey = date.storageKey, year = date.year, month = date.month,
                day = date.day, title = title, category = category, reminderEnabled = false, seriesId = series)
        }
        return dao.mergeBackupRecords(rows, emptyList()).notesImported
    }

    suspend fun importCalendarEvents(events: List<com.example.domain.CalendarIcs.Event>): Int {
        require(events.size <= 2000 && events.all {
            it.externalUid == null || com.example.domain.CalendarIcs.validExternalUid(it.externalUid)
        })
        val rows = events.map { event ->
            CalendarNoteEntity(dateKey = event.date.storageKey, year = event.date.year,
                month = event.date.month, day = event.date.day, title = event.title,
                category = "Calendario", reminderEnabled = false, eventStart = event.startTime,
                eventEnd = event.endTime, eventZone = event.zone, seriesId = event.seriesId,
                externalUid = event.externalUid)
        }
        return dao.mergeBackupRecords(rows, emptyList()).notesImported
    }

    suspend fun changeAgendaSeries(seriesId: String, title: String?): List<CalendarNoteEntity> {
        require(java.util.UUID.fromString(seriesId).toString() == seriesId)
        require(title == null || AgendaPolicy.validTitle(title))
        return dao.changeSeries(seriesId, title)
    }

    suspend fun insertNote(
        date: SimpleDate,
        title: String,
        category: String,
        reminderEnabled: Boolean,
        reminderHour: Int = 9,
        reminderMinute: Int = 0
    ): Long {
        require(AgendaPolicy.validTitle(title.take(240)))
        return dao.insertManualNoteIfAbsent(
            CalendarNoteEntity(
                dateKey = date.storageKey,
                year = date.year,
                month = date.month,
                day = date.day,
                title = title.take(240),
                category = category.take(48),
                reminderEnabled = reminderEnabled,
                reminderHour = reminderHour.coerceIn(0, 23),
                reminderMinute = reminderMinute.coerceIn(0, 59)
            )
        )
    }

    suspend fun updateNote(
        noteId: Long,
        title: String,
        category: String,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int
    ) {
        require(AgendaPolicy.validTitle(title.take(240)))
        dao.updateNoteFields(
            noteId = noteId,
            title = title.take(240),
            category = category.take(48),
            reminderEnabled = reminderEnabled,
            reminderHour = reminderHour.coerceIn(0, 23),
            reminderMinute = reminderMinute.coerceIn(0, 59)
        )
    }

    suspend fun deleteNote(noteId: Long) {
        dao.deleteNoteById(noteId)
    }

    suspend fun insertCalculation(expression: String, result: String, badgeLabel: String?) {
        dao.insertAndPruneHistoryRecord(
            CalculationHistoryEntity(
                expression = expression.take(256),
                result = result.take(ScientificCalculatorEngine.MAX_EXPRESSION_LENGTH),
                badgeLabel = badgeLabel?.take(64)
            )
        )
    }

    suspend fun clearCalculations() {
        dao.clearCalculationHistory()
    }

    /** Reset only the visible general preferences in one DataStore transaction.
     * Cities, dial, timer/stopwatch snapshots, Room notes and history remain untouched.
     */
    suspend fun resetGeneralPreferences() {
        val defaults = SeleniaPersistedSettings()
        preferencesStore.edit { prefs ->
            prefs[Keys.APPEARANCE_MODE] = defaults.appearanceMode.name
            prefs[Keys.ANIMATIONS_ENABLED] = defaults.animationsEnabled
            prefs[Keys.HAPTICS_ENABLED] = defaults.hapticsEnabled
            prefs[Keys.IS_NORTHERN_HEMISPHERE] = defaults.isNorthernHemisphere
            prefs[Keys.IS_24_HOUR_FORMAT] = defaults.is24HourFormat
            prefs[Keys.IS_RADIANS_MODE] = defaults.isRadiansMode
            prefs[Keys.LUNAR_ALERTS_ENABLED] = defaults.lunarAlertsEnabled
        }
        withContext(Dispatchers.IO) { CalculatorExperienceStore.saveChecked(appContext, CalculatorExperience()) }
        syncWidgetHemispherePref(appContext, defaults.isNorthernHemisphere)
    }

    suspend fun changeScientificMemory(delta: Double?) {
        require(delta == null || delta.isFinite())
        preferencesStore.edit { prefs ->
            val old = prefs[Keys.SCIENTIFIC_MEMORY]?.takeIf { it.isFinite() } ?: 0.0
            val next = if (delta == null) 0.0 else old + delta
            if (next.isFinite()) prefs[Keys.SCIENTIFIC_MEMORY] = next
        }
    }

    suspend fun setAppearanceMode(mode: AppearanceMode) {
        preferencesStore.edit { it[Keys.APPEARANCE_MODE] = mode.name }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        preferencesStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        preferencesStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setNorthernHemisphere(isNorthern: Boolean) {
        syncWidgetHemispherePref(appContext, isNorthern)
        preferencesStore.edit { it[Keys.IS_NORTHERN_HEMISPHERE] = isNorthern }
    }

    suspend fun set24HourFormat(is24Hour: Boolean) {
        preferencesStore.edit { it[Keys.IS_24_HOUR_FORMAT] = is24Hour }
    }

    suspend fun setRadiansMode(isRadians: Boolean) {
        preferencesStore.edit { it[Keys.IS_RADIANS_MODE] = isRadians }
    }

    suspend fun setLunarAlertsEnabled(enabled: Boolean) {
        preferencesStore.edit { it[Keys.LUNAR_ALERTS_ENABLED] = enabled }
    }

    suspend fun setSelectedWorldCityIds(cityIds: List<String>) {
        preferencesStore.edit {
            it[Keys.SELECTED_WORLD_CITIES] = cityIds.distinct().joinToString("|")
        }
    }

    suspend fun setWatchDialPresetName(presetName: String) {
        preferencesStore.edit {
            it[Keys.WATCH_DIAL_PRESET] = presetName
        }
    }

    suspend fun saveStopwatchSnapshot(
        running: Boolean,
        accumulatedMs: Long,
        startWallEpochMs: Long,
        laps: List<StopwatchLap>
    ) {
        val encodedLaps = encodeStopwatchLaps(laps)
        preferencesStore.edit { prefs ->
            prefs[Keys.STOPWATCH_RUNNING] = running
            prefs[Keys.STOPWATCH_ACCUMULATED_MS] = accumulatedMs.coerceAtLeast(0L)
            prefs[Keys.STOPWATCH_START_WALL_MS] = startWallEpochMs.coerceAtLeast(0L)
            prefs[Keys.STOPWATCH_LAPS] = encodedLaps
        }
    }

    suspend fun saveTimerSnapshot(
        totalSeconds: Int,
        running: Boolean,
        remainingPausedMs: Long,
        endWallEpochMs: Long
    ) {
        preferencesStore.edit { prefs ->
            prefs[Keys.TIMER_TOTAL_SECONDS] = totalSeconds.coerceIn(MIN_TIMER_SECONDS, MAX_TIMER_SECONDS)
            prefs[Keys.TIMER_RUNNING] = running
            prefs[Keys.TIMER_REMAINING_PAUSED_MS] = remainingPausedMs.coerceAtLeast(0L)
            prefs[Keys.TIMER_END_WALL_MS] = endWallEpochMs.coerceAtLeast(0L)
        }
    }

    /**
     * Exports all user-created notes, calculator history, world cities, and settings
     * into a portable offline JSON string (Storage Access Framework compatible, 0 permissions).
     */
    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        BackupJsonParts.single(buildBackupRoot())
    }

    /** Streams individually bounded v1 documents from one captured notes snapshot. */
    suspend fun exportBackupJsonParts(onPart: suspend (Int, String) -> Unit): Int = withContext(Dispatchers.IO) {
        val root = buildBackupRoot()
        var number = 0
        for (payload in BackupJsonParts.split(root)) {
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            onPart(++number, payload)
        }
        number
    }

    private suspend fun buildBackupRoot(): JSONObject {
        val settings = getPersistedSettingsSnapshot()
        val notes = dao.getAllNotesSnapshot()
        val history = dao.getAllHistorySnapshot()

        val settingsObj = JSONObject().apply {
            put("appearanceMode", settings.appearanceMode.name)
            put("animationsEnabled", settings.animationsEnabled)
            put("hapticsEnabled", settings.hapticsEnabled)
            put("scientificMemory", settings.scientificMemory)
            put("calculatorExperience", CalculatorExperienceStore.encode(
                CalculatorExperienceStore.read(CalculatorExperienceStore.preferences(appContext))))
            put("isNorthernHemisphere", settings.isNorthernHemisphere)
            put("is24HourFormat", settings.is24HourFormat)
            put("isRadiansMode", settings.isRadiansMode)
            put("lunarAlertsEnabled", settings.lunarAlertsEnabled)
            put("watchDialPresetName", settings.watchDialPresetName)
            put("timerTotalSeconds", settings.timerTotalSeconds)
            put("worldCityIds", JSONArray(settings.selectedWorldCityIds))
        }

        val notesArray = JSONArray()
        for (n in notes) {
            notesArray.put(
                JSONObject().apply {
                    put("year", n.year)
                    put("month", n.month)
                    put("day", n.day)
                    put("title", n.title)
                    put("category", n.category)
                    put("reminderEnabled", n.reminderEnabled)
                    put("reminderHour", n.reminderHour)
                    put("reminderMinute", n.reminderMinute)
                    put("createdAt", n.createdAt)
                    n.eventStart?.let { put("eventStart", it) }
                    n.eventEnd?.let { put("eventEnd", it) }
                    n.eventZone?.let { put("eventZone", it) }
                    n.seriesId?.let { put("seriesId", it) }
                    n.externalUid?.let { put("externalUid", it) }
                }
            )
        }

        val historyArray = JSONArray()
        for (h in history) {
            historyArray.put(
                JSONObject().apply {
                    put("expression", h.expression)
                    put("result", h.result)
                    if (!h.badgeLabel.isNullOrBlank()) {
                        put("badgeLabel", h.badgeLabel)
                    }
                    put("createdAt", h.createdAt)
                }
            )
        }

        return JSONObject().apply {
            put("app", "TodUno")
            put("backupFormatVersion", 1)
            put("exportedAtEpochMs", System.currentTimeMillis())
            put("settings", settingsObj)
            put("notes", notesArray)
            put("calculationHistory", historyArray)
            put("recurringAlarms", RecurringAlarmStore.exportBackup(appContext))
            put("parallelTimers", com.example.notifications.ParallelTimerStore.exportBackup(appContext))
        }
    }

    /**
     * Restores settings, world cities, notes (deduplicated per date/title/category), and
     * calculation history from an offline JSON backup produced by [exportBackupJson].
     */
    suspend fun importBackupJson(jsonText: String): BackupImportSummary = withContext(Dispatchers.IO) {
        // Fully validate structure, calendar dates, field lengths and array sizes before any write.
        val root = BackupImportValidator.validate(jsonText)
        val importedTimers = root.optJSONArray("parallelTimers")
        if (importedTimers != null) com.example.notifications.ParallelTimerStore.preflightBackup(appContext, importedTimers)
        val importedAlarms = root.optJSONArray("recurringAlarms")
        if (importedAlarms != null) RecurringAlarmStore.preflightBackup(appContext, importedAlarms)
        val currentSettings = getPersistedSettingsSnapshot()
        val settingsObj = root.getJSONObject("settings")
        val importedExperience = settingsObj.optJSONObject("calculatorExperience")?.let(CalculatorExperienceStore::decode)
        var mergedWorldCities = currentSettings.selectedWorldCityIds

        val isNorthern = settingsObj.optBoolean("isNorthernHemisphere", currentSettings.isNorthernHemisphere)
        val is24h = settingsObj.optBoolean("is24HourFormat", currentSettings.is24HourFormat)
        val isRad = settingsObj.optBoolean("isRadiansMode", currentSettings.isRadiansMode)
        val lunarAlerts = settingsObj.optBoolean("lunarAlertsEnabled", currentSettings.lunarAlertsEnabled)
        val preset = settingsObj.optString("watchDialPresetName", currentSettings.watchDialPresetName)
        val timerSec = settingsObj.optInt("timerTotalSeconds", currentSettings.timerTotalSeconds)
            .coerceIn(MIN_TIMER_SECONDS, MAX_TIMER_SECONDS)

        settingsObj.optJSONArray("worldCityIds")?.let { array ->
            val importedCities = (0 until array.length()).map { array.getString(it).trim() }
            mergedWorldCities = (currentSettings.selectedWorldCityIds + importedCities).distinct()
        }
        require(mergedWorldCities.size <= BackupImportValidator.MAX_CITIES) {
            "Demasiadas ciudades tras combinar los datos"
        }

        val notesToInsert = ArrayList<CalendarNoteEntity>()
        val notesArr = root.getJSONArray("notes")
        for (i in 0 until notesArr.length()) {
            val obj = notesArr.getJSONObject(i)
            val year = obj.getInt("year")
            val month = obj.getInt("month")
            val day = obj.getInt("day")
            val title = obj.getString("title").trim()
            val category = obj.getString("category").trim()
            val date = SimpleDate(year, month, day)
            notesToInsert.add(
                CalendarNoteEntity(
                    dateKey = date.storageKey,
                    year = year,
                    month = month,
                    day = day,
                    title = title,
                    category = category,
                    reminderEnabled = obj.optBoolean("reminderEnabled", false),
                    reminderHour = obj.optInt("reminderHour", 9),
                    reminderMinute = obj.optInt("reminderMinute", 0),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    eventStart = if (obj.has("eventStart")) obj.getString("eventStart") else null,
                    eventEnd = if (obj.has("eventEnd")) obj.getString("eventEnd") else null,
                    eventZone = if (obj.has("eventZone")) obj.getString("eventZone") else null,
                    seriesId = if (obj.has("seriesId")) obj.getString("seriesId") else null,
                    externalUid = if (obj.has("externalUid")) obj.getString("externalUid") else null
                )
            )
        }

        val historyToInsert = ArrayList<CalculationHistoryEntity>()
        val historyArr = root.getJSONArray("calculationHistory")
        // Preserve the established oldest-first import semantics.
        for (i in (historyArr.length() - 1) downTo 0) {
            val obj = historyArr.getJSONObject(i)
            val expr = obj.getString("expression").trim()
            val result = obj.getString("result").trim()
            historyToInsert.add(
                CalculationHistoryEntity(
                    expression = expr,
                    result = result,
                    badgeLabel = if (obj.isNull("badgeLabel")) null
                        else obj.getString("badgeLabel").trim().takeIf { it.isNotEmpty() },
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val merged = dao.mergeBackupRecords(notesToInsert, historyToInsert)
        // Room and DataStore cannot commit atomically together. Never undo committed rows
        // or silently report success when the preference write fails. A retry merges again.
        var committedCitiesCount = mergedWorldCities.size
        try {
            preferencesStore.edit { prefs ->
                // Read current preferences inside the atomic edit, not from a stale snapshot.
                val liveCities = prefs[Keys.SELECTED_WORLD_CITIES].orEmpty()
                    .split("|").filter { it.isNotBlank() }.distinct()
                val importedCities = settingsObj.optJSONArray("worldCityIds")?.let { array ->
                    (0 until array.length()).map { array.getString(it).trim() }
                }.orEmpty()
                val cities = (liveCities + importedCities).distinct()
                require(cities.size <= BackupImportValidator.MAX_CITIES) {
                    "Demasiadas ciudades tras combinar los datos"
                }
                committedCitiesCount = cities.size
                if (settingsObj.has("appearanceMode")) prefs[Keys.APPEARANCE_MODE] = settingsObj.getString("appearanceMode")
                if (settingsObj.has("animationsEnabled")) prefs[Keys.ANIMATIONS_ENABLED] = settingsObj.getBoolean("animationsEnabled")
                if (settingsObj.has("hapticsEnabled")) prefs[Keys.HAPTICS_ENABLED] = settingsObj.getBoolean("hapticsEnabled")
                if (settingsObj.has("scientificMemory")) prefs[Keys.SCIENTIFIC_MEMORY] = settingsObj.getDouble("scientificMemory")
                if (settingsObj.has("isNorthernHemisphere")) prefs[Keys.IS_NORTHERN_HEMISPHERE] = isNorthern
                if (settingsObj.has("is24HourFormat")) prefs[Keys.IS_24_HOUR_FORMAT] = is24h
                if (settingsObj.has("isRadiansMode")) prefs[Keys.IS_RADIANS_MODE] = isRad
                if (settingsObj.has("lunarAlertsEnabled")) prefs[Keys.LUNAR_ALERTS_ENABLED] = lunarAlerts
                if (settingsObj.has("watchDialPresetName")) prefs[Keys.WATCH_DIAL_PRESET] = preset
                if (settingsObj.has("worldCityIds")) prefs[Keys.SELECTED_WORLD_CITIES] = cities.joinToString("|")
                if (settingsObj.has("timerTotalSeconds") && !(prefs[Keys.TIMER_RUNNING] ?: false)) {
                    prefs[Keys.TIMER_TOTAL_SECONDS] = timerSec
                    prefs[Keys.TIMER_REMAINING_PAUSED_MS] = timerSec * 1000L
                }
            }
            if (importedExperience != null) CalculatorExperienceStore.saveChecked(appContext, importedExperience)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            throw BackupPreferencesRestoreException(failure)
        }
        if (settingsObj.has("isNorthernHemisphere")) syncWidgetHemispherePref(appContext, isNorthern)

        val alarmsImported = try {
            if (importedTimers != null) com.example.notifications.ParallelTimerStore.importBackup(appContext, importedTimers)
            if (importedAlarms != null) RecurringAlarmStore.importBackup(appContext, importedAlarms) else 0
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            throw BackupAlarmsRestoreException(failure)
        }

        BackupImportSummary(
            notesImported = merged.notesImported,
            calculationsImported = merged.calculationsImported,
            worldCitiesCount = committedCitiesCount,
            alarmsImported = alarmsImported
        )
    }

    companion object {
        const val MIN_TIMER_SECONDS = 1
        const val MAX_TIMER_SECONDS = 86_399 // 23h 59m 59s

        private const val WIDGET_SYNC_PREFS = "selenia_widget_sync_prefs"
        private const val KEY_WIDGET_NORTHERN_HEMISPHERE = "is_northern_hemisphere"

        fun readWidgetNorthernHemisphere(context: Context): Boolean {
            return runCatching {
                context.applicationContext
                    .getSharedPreferences(WIDGET_SYNC_PREFS, Context.MODE_PRIVATE)
                    .getBoolean(KEY_WIDGET_NORTHERN_HEMISPHERE, true)
            }.getOrDefault(true)
        }

        fun syncWidgetHemispherePref(context: Context, isNorthern: Boolean) {
            runCatching {
                val sp = context.applicationContext
                    .getSharedPreferences(WIDGET_SYNC_PREFS, Context.MODE_PRIVATE)
                if (!sp.contains(KEY_WIDGET_NORTHERN_HEMISPHERE) ||
                    sp.getBoolean(KEY_WIDGET_NORTHERN_HEMISPHERE, true) != isNorthern
                ) {
                    sp.edit().putBoolean(KEY_WIDGET_NORTHERN_HEMISPHERE, isNorthern).apply()
                }
            }
        }

        internal fun encodeStopwatchLaps(laps: List<StopwatchLap>): String {
            if (laps.isEmpty()) return ""
            return laps.take(200).joinToString(";") { lap ->
                "${lap.lapNumber},${lap.lapDurationMs},${lap.totalElapsedMs}"
            }
        }

        internal fun decodeStopwatchLaps(encoded: String?): List<StopwatchLap> {
            if (encoded.isNullOrBlank()) return emptyList()
            return encoded.split(";").mapNotNull { entry ->
                val parts = entry.split(",")
                if (parts.size != 3) return@mapNotNull null
                val num = parts[0].toIntOrNull() ?: return@mapNotNull null
                val dur = parts[1].toLongOrNull() ?: return@mapNotNull null
                val tot = parts[2].toLongOrNull() ?: return@mapNotNull null
                StopwatchLap(lapNumber = num, lapDurationMs = dur, totalElapsedMs = tot)
            }
        }

        @Volatile
        private var INSTANCE: SeleniaRepository? = null

        fun getInstance(context: Context): SeleniaRepository {
            return INSTANCE ?: synchronized(this) {
                val appCtx = context.applicationContext
                INSTANCE ?: SeleniaRepository(
                    context = appCtx,
                    dao = SeleniaDatabase.getInstance(appCtx).seleniaDao()
                ).also { INSTANCE = it }
            }
        }
    }
}
