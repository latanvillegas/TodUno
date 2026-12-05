package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.BackupImportValidator
import com.example.data.BackupPreferencesRestoreException
import com.example.data.CalendarNoteEntity
import com.example.data.CalculationHistoryEntity
import com.example.data.SeleniaDatabase
import com.example.data.SeleniaRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupPersistenceRegressionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private class TestPreferences : DataStore<Preferences> {
        private val state = MutableStateFlow<Preferences>(emptyPreferences())
        override val data: Flow<Preferences> = state
        var failWrites = false
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
            if (failWrites) throw IOException("Synthetic preferences write failure")
            return transform(state.value).also { state.value = it }
        }
    }

    private fun note(title: String, category: String) = CalendarNoteEntity(
        dateKey = "2026-08-12", year = 2026, month = 8, day = 12,
        title = title, category = category
    )

    private fun backup(vararg notes: CalendarNoteEntity): String = JSONObject().apply {
        put("app", "TodUno")
        put("backupFormatVersion", 1)
        put("settings", JSONObject().put("isNorthernHemisphere", false))
        put("notes", JSONArray().apply {
            notes.forEach { n ->
                put(JSONObject().put("year", n.year).put("month", n.month).put("day", n.day)
                    .put("title", n.title).put("category", n.category))
            }
        })
        put("calculationHistory", JSONArray().put(JSONObject().put("expression", "2+2")
            .put("result", "4").put("badgeLabel", JSONObject.NULL)))
    }.toString()

    @Test
    fun memoryAndTimerSnapshotSurviveBackupWithoutAutoStarting() = runBlocking {
        val prefs = context.getSharedPreferences("toduno_parallel_timers", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val repo = SeleniaRepository(context, db.seleniaDao(), TestPreferences())
            repo.changeScientificMemory(12.5)
            repo.changeScientificMemory(-2.0)
            val id = UUID.randomUUID().toString()
            val timer = JSONObject().put("id", id).put("label", "Cocina").put("durationMs", 60000).put("remainingMs", 21000)
            val input = JSONObject(backup()).put("parallelTimers", JSONArray().put(timer)).toString()
            repo.importBackupJson(input)
            val exported = JSONObject(repo.exportBackupJson())
            assertEquals(10.5, exported.getJSONObject("settings").getDouble("scientificMemory"), 0.0)
            assertEquals(21000L, exported.getJSONArray("parallelTimers").getJSONObject(0).getLong("remainingMs"))
            assertTrue(com.example.notifications.ParallelTimerStore.state.value.rows.none { it.running })
            repo.importBackupJson(input)
            assertEquals(1, JSONObject(repo.exportBackupJson()).getJSONArray("parallelTimers").length())
            repo.changeScientificMemory(null)
            repo.importBackupJson(exported.toString())
            assertEquals(10.5, repo.getPersistedSettingsSnapshot().scientificMemory, 0.0)
        } finally { prefs.edit().clear().commit(); db.close() }
    }

    @Test
    fun seriesUpdatesAreTransactionalAndKeepUnrelatedNotes() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val dao = db.seleniaDao()
            val repo = SeleniaRepository(context, dao, TestPreferences())
            val dates = listOf(com.example.domain.SimpleDate(2026, 12, 1), com.example.domain.SimpleDate(2026, 12, 8))
            assertEquals(2, repo.createAgendaRepetitions(dates, "Serie", "Personal"))
            dao.insertNote(note("Independiente", "Personal"))
            val id = dao.getAllNotesSnapshot().first { it.seriesId != null }.seriesId!!
            assertEquals(2, repo.changeAgendaSeries(id, "Renombrada").size)
            assertTrue(dao.getSeries(id).all { it.title == "Renombrada" })
            assertEquals(2, repo.changeAgendaSeries(id, null).size)
            assertEquals(1, dao.getAllNotesSnapshot().size)
        } finally { db.close() }
    }

    @Test
    fun distinctNotesAndCalculationsWithDelimiterCharactersArePreserved() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val dao = db.seleniaDao()
            val merged = dao.mergeBackupRecords(
                listOf(note("a|b", "c"), note("a", "b|c")),
                listOf(CalculationHistoryEntity(expression = "a|b", result = "c"),
                    CalculationHistoryEntity(expression = "a", result = "b|c"))
            )
            assertEquals(2, merged.notesImported)
            assertEquals(2, merged.calculationsImported)
            assertEquals(2, dao.getAllNotesSnapshot().size)
            assertEquals(2, dao.getAllHistorySnapshot().size)
        } finally { db.close() }
    }

    @Test
    fun concurrentImportsDeduplicateInsideTheDatabaseTransaction() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val dao = db.seleniaDao()
            val results = List(8) {
                async(kotlinx.coroutines.Dispatchers.IO) {
                    dao.mergeBackupRecords(listOf(note("Unique", "Personal")),
                        listOf(CalculationHistoryEntity(expression = "2+2", result = "4")))
                }
            }.awaitAll()
            assertEquals(1, results.sumOf { it.notesImported })
            assertEquals(1, results.sumOf { it.calculationsImported })
            assertEquals(1, dao.getAllNotesSnapshot().size)
            assertEquals(1, dao.getAllHistorySnapshot().size)
        } finally { db.close() }
    }

    @Test
    fun preferenceFailureReportsPartialRestoreAndRetryDoesNotDuplicateRows() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val prefs = TestPreferences()
            val repo = SeleniaRepository(context, db.seleniaDao(), prefs)
            val json = backup(note("Recoverable", "Personal"))
            prefs.failWrites = true
            val failure = runCatching { repo.importBackupJson(json) }.exceptionOrNull()
            assertTrue(failure is BackupPreferencesRestoreException)
            assertEquals(1, db.seleniaDao().getAllNotesSnapshot().size)
            assertNull(db.seleniaDao().getAllHistorySnapshot().single().badgeLabel)
            prefs.failWrites = false
            val retry = repo.importBackupJson(json)
            assertEquals(0, retry.notesImported)
            assertEquals(0, retry.calculationsImported)
            assertEquals(false, repo.getPersistedSettingsSnapshot().isNorthernHemisphere)
        } finally { db.close() }
    }

    @Test
    fun appearancePreferencesRoundTripAndLegacyBackupDoesNotResetThem() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val repo = SeleniaRepository(context, db.seleniaDao(), TestPreferences())
            val mode = com.example.domain.AppearanceMode.LIGHT
            repo.setAppearanceMode(mode)
            repo.setAnimationsEnabled(false)
            repo.setHapticsEnabled(false)
            val exported = repo.exportBackupJson()
            repo.setAppearanceMode(com.example.domain.AppearanceMode.SYSTEM)
            repo.setAnimationsEnabled(true)
            repo.setHapticsEnabled(true)
            repo.importBackupJson(exported)
            val restored = repo.getPersistedSettingsSnapshot()
            assertEquals(mode, restored.appearanceMode)
            assertEquals(false, restored.animationsEnabled)
            assertEquals(false, restored.hapticsEnabled)
            repo.importBackupJson(backup())
            val afterLegacy = repo.getPersistedSettingsSnapshot()
            assertEquals(mode, afterLegacy.appearanceMode)
            assertEquals(false, afterLegacy.animationsEnabled)
            assertEquals(false, afterLegacy.hapticsEnabled)
        } finally { db.close() }
    }

    @Test
    fun resetGeneralPreferencesPreservesCityAndTimerState() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val repo = SeleniaRepository(context, db.seleniaDao(), TestPreferences())
            repo.setAppearanceMode(com.example.domain.AppearanceMode.LIGHT)
            repo.setAnimationsEnabled(false)
            repo.setHapticsEnabled(false)
            repo.setNorthernHemisphere(false)
            repo.set24HourFormat(false)
            repo.setRadiansMode(true)
            repo.setLunarAlertsEnabled(true)
            repo.setSelectedWorldCityIds(listOf("America/Lima"))
            repo.saveTimerSnapshot(600, false, 123000L, 0L)
            repo.resetGeneralPreferences()
            val current = repo.getPersistedSettingsSnapshot()
            val defaults = com.example.data.SeleniaPersistedSettings()
            assertEquals(defaults.appearanceMode, current.appearanceMode)
            assertEquals(defaults.animationsEnabled, current.animationsEnabled)
            assertEquals(defaults.hapticsEnabled, current.hapticsEnabled)
            assertEquals(defaults.isNorthernHemisphere, current.isNorthernHemisphere)
            assertEquals(defaults.is24HourFormat, current.is24HourFormat)
            assertEquals(defaults.isRadiansMode, current.isRadiansMode)
            assertEquals(defaults.lunarAlertsEnabled, current.lunarAlertsEnabled)
            assertEquals(listOf("America/Lima"), current.selectedWorldCityIds)
            assertEquals(600, current.timerTotalSeconds)
            assertEquals(123000L, current.timerRemainingPausedMs)
        } finally { db.close() }
    }

    @Test
    fun calculatorExperienceAndLongExactResultsSurviveBackupAndReset() = runBlocking {
        val store = com.example.ui.screens.CalculatorExperienceStore
        val prefs = store.preferences(context)
        val previous = store.read(prefs)
        val selected = com.example.ui.screens.CalculatorExperience(
            finish = com.example.ui.screens.CalculatorFinish.SAPPHIRE,
            sound = com.example.ui.screens.CalculatorSound.GLASS,
            haptics = com.example.ui.screens.CalculatorHaptics.SOFT, tilt = true, lite = false
        )
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val repo = SeleniaRepository(context, db.seleniaDao(), TestPreferences())
            store.saveChecked(context, selected)
            val longResult = "9".repeat(120)
            repo.insertCalculation(longResult, longResult, null)
            val exported = JSONObject(repo.exportBackupJson())
            assertEquals(longResult, exported.getJSONArray("calculationHistory").getJSONObject(0).getString("result"))
            repo.resetGeneralPreferences()
            assertEquals(com.example.ui.screens.CalculatorExperience(), store.read(prefs))
            repo.clearCalculations()
            repo.importBackupJson(exported.toString())
            assertEquals(selected, store.read(prefs))
            assertEquals(longResult, db.seleniaDao().getAllHistorySnapshot().single().result)
            repo.importBackupJson(backup())
            assertEquals(selected, store.read(prefs))
            val malformed = JSONObject(exported.toString())
            malformed.getJSONObject("settings").getJSONObject("calculatorExperience").put("tilt", "true")
            assertTrue(runCatching { BackupImportValidator.validate(malformed.toString()) }.isFailure)
        } finally { store.saveChecked(context, previous); db.close() }
    }

    @Test
    fun malformedAppearancePreferencesAreRejectedBeforeAnyWrite() {
        for ((key, value) in listOf(
            "appearanceMode" to "INVALID",
            "animationsEnabled" to "false",
            "hapticsEnabled" to 1
        )) {
            val root = JSONObject(backup())
            root.getJSONObject("settings").put(key, value)
            assertTrue(runCatching { BackupImportValidator.validate(root.toString()) }.isFailure)
        }
    }

    @Test
    fun oversizedPaddedTitleIsRejectedBeforePersistence() {
        val json = backup(note(" ".repeat(240) + "x", "Personal"))
        assertTrue(runCatching { BackupImportValidator.validate(json) }.isFailure)
    }

    @Test
    fun syntheticVersionThreeMigrationPreservesExistingRowsAndReminderDefaults() = runBlocking {
        val name = "migration-regression-${UUID.randomUUID()}.db"
        val path = context.getDatabasePath(name)
        check(path.parentFile?.mkdirs() == true || path.parentFile?.isDirectory == true)
        try {
            SQLiteDatabase.openOrCreateDatabase(path, null).use { legacy ->
                legacy.execSQL("CREATE TABLE calendar_notes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, dateKey TEXT NOT NULL, year INTEGER NOT NULL, month INTEGER NOT NULL, day INTEGER NOT NULL, title TEXT NOT NULL, category TEXT NOT NULL, reminderEnabled INTEGER NOT NULL, createdAt INTEGER NOT NULL)")
                legacy.execSQL("CREATE INDEX index_calendar_notes_dateKey ON calendar_notes(dateKey)")
                legacy.execSQL("CREATE INDEX index_calendar_notes_createdAt ON calendar_notes(createdAt)")
                legacy.execSQL("CREATE TABLE calculation_history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, expression TEXT NOT NULL, result TEXT NOT NULL, badgeLabel TEXT, createdAt INTEGER NOT NULL)")
                legacy.execSQL("CREATE INDEX index_calculation_history_createdAt ON calculation_history(createdAt)")
                legacy.execSQL("INSERT INTO calendar_notes VALUES (7, '2026-08-12', 2026, 8, 12, 'Existing note', 'Personal', 1, 123)")
                legacy.execSQL("INSERT INTO calculation_history VALUES (11, '5!', '120', NULL, 456)")
                legacy.version = 3
            }
            val db = Room.databaseBuilder(context, SeleniaDatabase::class.java, name)
                .addMigrations(SeleniaDatabase.MIGRATION_3_4, SeleniaDatabase.MIGRATION_4_5,
                    SeleniaDatabase.MIGRATION_5_6).build()
            try {
                val saved = db.seleniaDao().getAllNotesSnapshot().single()
                assertEquals(7L, saved.id)
                assertEquals("Existing note", saved.title)
                assertEquals(123L, saved.createdAt)
                assertTrue(saved.reminderEnabled)
                assertEquals(null, saved.seriesId)
                assertEquals(null, saved.eventStart)
                assertNull(saved.externalUid)
                assertEquals(9, saved.reminderHour)
                assertEquals(0, saved.reminderMinute)
                val calculation = db.seleniaDao().getAllHistorySnapshot().single()
                assertEquals(11L, calculation.id)
                assertEquals("120", calculation.result)
            } finally { db.close() }
        } finally { context.deleteDatabase(name) }
    }

    @Test
    fun syntheticVersionFiveMigrationPreservesTimedEventsSeriesAndHistory() = runBlocking {
        // Fresh v5 and upgraded v3/v4 databases can differ in SQL column defaults.
        // Both fixtures use the reviewed v5 table/indices; no historical identity hash is fabricated.
        for (upgraded in listOf(false, true)) {
            val name = "migration-v5-${UUID.randomUUID()}.db"
            val path = context.getDatabasePath(name)
            check(path.parentFile?.mkdirs() == true || path.parentFile?.isDirectory == true)
            val hourDefault = if (upgraded) " DEFAULT 9" else ""
            val minuteDefault = if (upgraded) " DEFAULT 0" else ""
            val series = "d5d80d18-8f03-4bdc-9a0a-68ce48ec5374"
            val expected = CalendarNoteEntity(id = 41L, dateKey = "2026-08-12",
                year = 2026, month = 8, day = 12, title = "Existing timed event",
                category = "Calendario", reminderEnabled = true, reminderHour = 19,
                reminderMinute = 45, createdAt = 123L, eventStart = "190000",
                eventEnd = "200000", eventZone = "America/Lima", seriesId = series)
            val calculation = CalculationHistoryEntity(id = 11L, expression = "5!",
                result = "120", badgeLabel = "Exact", createdAt = 456L)
            try {
                SQLiteDatabase.openOrCreateDatabase(path, null).use { legacy ->
                    legacy.execSQL("CREATE TABLE calendar_notes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, dateKey TEXT NOT NULL, year INTEGER NOT NULL, month INTEGER NOT NULL, day INTEGER NOT NULL, title TEXT NOT NULL, category TEXT NOT NULL, reminderEnabled INTEGER NOT NULL, reminderHour INTEGER NOT NULL$hourDefault, reminderMinute INTEGER NOT NULL$minuteDefault, createdAt INTEGER NOT NULL, eventStart TEXT, eventEnd TEXT, eventZone TEXT, seriesId TEXT)")
                    legacy.execSQL("CREATE INDEX index_calendar_notes_dateKey ON calendar_notes(dateKey)")
                    legacy.execSQL("CREATE INDEX index_calendar_notes_createdAt ON calendar_notes(createdAt)")
                    legacy.execSQL("CREATE INDEX index_calendar_notes_seriesId ON calendar_notes(seriesId)")
                    legacy.execSQL("CREATE TABLE calculation_history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, expression TEXT NOT NULL, result TEXT NOT NULL, badgeLabel TEXT, createdAt INTEGER NOT NULL)")
                    legacy.execSQL("CREATE INDEX index_calculation_history_createdAt ON calculation_history(createdAt)")
                    legacy.execSQL("INSERT INTO calendar_notes (id,dateKey,year,month,day,title,category,reminderEnabled,reminderHour,reminderMinute,createdAt,eventStart,eventEnd,eventZone,seriesId) VALUES (41,'2026-08-12',2026,8,12,'Existing timed event','Calendario',1,19,45,123,'190000','200000','America/Lima',?)",
                        arrayOf<Any>(series))
                    legacy.execSQL("INSERT INTO calculation_history VALUES (11,'5!','120','Exact',456)")
                    legacy.version = 5
                }
                val db = Room.databaseBuilder(context, SeleniaDatabase::class.java, name)
                    .addMigrations(SeleniaDatabase.MIGRATION_5_6).build()
                try {
                    val dao = db.seleniaDao()
                    assertEquals(expected, dao.getAllNotesSnapshot().single())
                    assertEquals(expected, dao.getSeries(series).single())
                    assertEquals(expected, dao.getNotesWithReminders().single())
                    assertEquals(calculation, dao.getAllHistorySnapshot().single())
                    assertNull(dao.getAllNotesSnapshot().single().externalUid)
                    val newId = dao.insertNote(expected.copy(id = 0L, externalUid = "source@example"))
                    assertTrue(newId > expected.id)
                    assertEquals(listOf("source@example"),
                        dao.getAllNotesSnapshot().mapNotNull { it.externalUid })
                } finally { db.close() }
                val reopened = Room.databaseBuilder(context, SeleniaDatabase::class.java, name)
                    .addMigrations(SeleniaDatabase.MIGRATION_5_6).build()
                try {
                    val notes = reopened.seleniaDao().getAllNotesSnapshot()
                    assertEquals(2, notes.size)
                    assertEquals(expected, notes.single { it.id == expected.id })
                    assertEquals("source@example", notes.single { it.id != expected.id }.externalUid)
                    assertEquals(calculation, reopened.seleniaDao().getAllHistorySnapshot().single())
                } finally { reopened.close() }
            } finally { context.deleteDatabase(name) }
        }
    }

    @Test
    fun recurringAlarmBackupRoundTripAndLegacyImportPreserveLocalEdits() = runBlocking {
        val prefs = context.getSharedPreferences("toduno_recurring_alarms", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val repo = SeleniaRepository(context, db.seleniaDao(), TestPreferences())
            val id = "d5d80d18-8f03-4bdc-9a0a-68ce48ec5374"
            val row = JSONObject().put("id", id).put("hour", 6).put("minute", 30)
                .put("days", 62).put("enabled", false).put("next", 1L)
            val input = JSONObject(backup()).put("recurringAlarms", JSONArray().put(row)).toString()
            assertEquals(1, repo.importBackupJson(input).alarmsImported)
            val exported = JSONObject(repo.exportBackupJson()).getJSONArray("recurringAlarms")
            assertEquals(1, exported.length())
            assertEquals(id, exported.getJSONObject(0).getString("id"))
            assertEquals(false, exported.getJSONObject(0).getBoolean("enabled"))
            assertTrue(!exported.getJSONObject(0).has("next"))
            com.example.notifications.RecurringAlarmStore.save(context, id, 8, 45, 127)
            assertEquals(0, repo.importBackupJson(input).alarmsImported)
            assertEquals(0, repo.importBackupJson(backup()).alarmsImported)
            assertEquals(0, repo.importBackupJson(JSONObject(backup())
                .put("recurringAlarms", JSONArray()).toString()).alarmsImported)
            val current = JSONObject(repo.exportBackupJson()).getJSONArray("recurringAlarms").getJSONObject(0)
            assertEquals(8, current.getInt("hour"))
            assertEquals(45, current.getInt("minute"))
        } finally {
            prefs.edit().clear().commit()
            com.example.notifications.RecurringAlarmStore.reconcile(context, recompute = true)
            db.close()
        }
    }

    @Test
    fun invalidOrDuplicateRecurringAlarmsRejectedBeforeAnyWrite() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val repo = SeleniaRepository(context, db.seleniaDao(), TestPreferences())
            val valid = JSONObject().put("id", "d5d80d18-8f03-4bdc-9a0a-68ce48ec5374")
                .put("hour", 6).put("minute", 30).put("days", 62).put("enabled", false)
            val malformed = listOf(
                JSONArray().put(JSONObject(valid.toString()).put("days", 0)),
                JSONArray().put(JSONObject(valid.toString()).put("hour", "6")),
                JSONArray().put(JSONObject(valid.toString()).put("enabled", "false")),
                JSONArray().put(valid).put(valid)
            )
            for (rows in malformed) {
                val raw = JSONObject(backup(note("Should not persist", "Personal")))
                    .put("recurringAlarms", rows).toString()
                assertTrue(runCatching { repo.importBackupJson(raw) }.isFailure)
                assertTrue(db.seleniaDao().getAllNotesSnapshot().isEmpty())
            }
        } finally { db.close() }
    }

    @Test
    fun legacyRecurrenceDatesAndMultilineIcsTitlesSurviveJsonRoundTrip() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        val restored = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val repo = SeleniaRepository(context, db.seleniaDao(), TestPreferences())
            val target = SeleniaRepository(context, restored.seleniaDao(), TestPreferences())
            val dates = com.example.domain.AgendaRecurrence.dates(
                com.example.domain.SimpleDate(2150, 12, 31),
                com.example.domain.AgendaRecurrence.Frequency.DAILY, 2)
            assertEquals(2, repo.createAgendaRepetitions(dates, "Serie", "Personal"))
            val ics = "BEGIN:VCALENDAR\nVERSION:2.0\nBEGIN:VEVENT\nUID:multiline@example\nDTSTART;VALUE=DATE:20261201\nSUMMARY:Primera\\nSegunda\nEND:VEVENT\nEND:VCALENDAR"
            val parsed = com.example.domain.CalendarIcs.parse(ics)
            assertEquals(1, repo.importCalendarEvents(parsed.events))
            val json = repo.exportBackupJson()
            assertEquals(3, target.importBackupJson(json).notesImported)
            assertEquals(0, target.importBackupJson(json).notesImported)
            val rows = restored.seleniaDao().getAllNotesSnapshot()
            assertTrue(rows.any { it.year == 2151 })
            assertTrue(rows.any { it.title == "Primera\nSegunda" })
        } finally { db.close(); restored.close() }
    }

    @Test
    fun distinctEventEndsAndActiveReminderTimesSurviveBackupMerge() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val dao = db.seleniaDao()
            val base = note("Reunion", "Calendario").copy(eventStart = "090000", eventEnd = "100000", eventZone = "UTC")
            val rows = listOf(base, base.copy(eventEnd = "110000"),
                base.copy(reminderEnabled = true, reminderHour = 8),
                base.copy(reminderEnabled = true, reminderHour = 7))
            assertEquals(4, dao.mergeBackupRecords(rows, emptyList()).notesImported)
            assertEquals(0, dao.mergeBackupRecords(rows, emptyList()).notesImported)
            assertEquals(4, dao.getAllNotesSnapshot().size)
        } finally { db.close() }
    }

    @Test
    fun concurrentManualNoteInsertionIsIdempotent() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val repo = SeleniaRepository(context, db.seleniaDao(), TestPreferences())
            val ids = List(12) { i ->
                async(kotlinx.coroutines.Dispatchers.IO) {
                    repo.insertNote(com.example.domain.SimpleDate(2026, 12, 1),
                        if (i % 2 == 0) "Unique" else "UNIQUE", "Personal", false)
                }
            }.awaitAll()
            assertEquals(1, ids.count { it > 0L })
            assertEquals(1, db.seleniaDao().getAllNotesSnapshot().size)
        } finally { db.close() }
    }

    @Test
    fun largeBackupPartitionsPreserveEveryNoteAndOnlyFirstPartContainsSettings() {
        val root = JSONObject(backup())
        val rows = JSONArray()
        repeat(5001) { i ->
            rows.put(JSONObject().put("year", 2026).put("month", 12).put("day", 1)
                .put("title", "Note $i").put("category", "Personal"))
        }
        root.put("notes", rows).put("recurringAlarms", JSONArray())
        assertTrue(runCatching { com.example.data.BackupJsonParts.single(root) }
            .exceptionOrNull() is com.example.data.BackupRequiresPartsException)
        val parts = com.example.data.BackupJsonParts.split(root).map {
            BackupImportValidator.validate(it)
        }.toList()
        assertEquals(2, parts.size)
        assertEquals(listOf(5000, 1), parts.map { it.getJSONArray("notes").length() })
        assertEquals(5001, parts.sumOf { it.getJSONArray("notes").length() })
        val titles = parts.flatMap { part ->
            val notes = part.getJSONArray("notes")
            (0 until notes.length()).map { notes.getJSONObject(it).getString("title") }
        }
        assertEquals((0..5000).map { "Note $it" }, titles)
        assertTrue(parts[0].has("recurringAlarms"))
        assertTrue(!parts[1].has("recurringAlarms"))
        assertEquals(1, parts[0].getJSONObject("settings").length())
        assertEquals(0, parts[1].getJSONObject("settings").length())
        assertEquals(1, parts[0].getJSONArray("calculationHistory").length())
        assertEquals(0, parts[1].getJSONArray("calculationHistory").length())
    }

    @Test
    fun multipartBackupUsesUtf8BytesRatherThanCharacterCount() {
        val root = JSONObject(backup(
            note("漢".repeat(220), "Personal"), note("字".repeat(220), "Personal")))
        val parts = com.example.data.BackupJsonParts.split(root, maxBytes = 1024).toList()
        assertEquals(2, parts.size)
        assertTrue(parts.all { it.toByteArray(Charsets.UTF_8).size <= 1024 })
        assertEquals(2, parts.sumOf { BackupImportValidator.validate(it).getJSONArray("notes").length() })
    }

    @Test
    fun multipleV1PartsRestoreSequentiallyWithoutResettingSettings() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val repo = SeleniaRepository(context, db.seleniaDao(), TestPreferences())
            val root = JSONObject(backup(note("A", "Personal"), note("B", "Personal")))
            val parts = com.example.data.BackupJsonParts.split(root, maxNotes = 1).toList()
            assertEquals(2, parts.size)
            for (part in parts) repo.importBackupJson(part)
            assertEquals(2, db.seleniaDao().getAllNotesSnapshot().size)
            assertEquals(false, repo.getPersistedSettingsSnapshot().isNorthernHemisphere)
            assertEquals(1, db.seleniaDao().getAllHistorySnapshot().size)
            for (part in parts) assertEquals(0, repo.importBackupJson(part).notesImported)
        } finally { db.close() }
    }
    @Test
    fun externalUidsDistinguishEventsAndSurviveBackup() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        val restored = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val repo = SeleniaRepository(context, db.seleniaDao(), TestPreferences())
            val target = SeleniaRepository(context, restored.seleniaDao(), TestPreferences())
            val base = com.example.domain.CalendarIcs.Event(com.example.domain.SimpleDate(2026,12,1),
                "Meeting", "090000", "100000", "UTC", externalUid = "alpha@example")
            val events = listOf(base, base.copy(externalUid = "beta@example"), base.copy(endTime = "110000"))
            assertEquals(3, repo.importCalendarEvents(events))
            assertEquals(0, repo.importCalendarEvents(events))
            val json = repo.exportBackupJson()
            assertEquals(3, target.importBackupJson(json).notesImported)
            assertEquals(0, target.importBackupJson(json).notesImported)
            assertEquals(listOf("alpha@example", "alpha@example", "beta@example"),
                restored.seleniaDao().getAllNotesSnapshot().mapNotNull { it.externalUid }.sorted())
        } finally { db.close(); restored.close() }
    }

    @Test
    fun invalidExternalUidIsRejectedBeforeRestore() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SeleniaDatabase::class.java).build()
        try {
            val repo = SeleniaRepository(context, db.seleniaDao(), TestPreferences())
            val root = JSONObject(backup(note("Meeting", "Personal")))
            root.getJSONArray("notes").getJSONObject(0).put("externalUid", "a".repeat(513))
            assertTrue(runCatching { repo.importBackupJson(root.toString()) }.isFailure)
            assertTrue(db.seleniaDao().getAllNotesSnapshot().isEmpty())
        } finally { db.close() }
    }
    @Test
    fun jsonExportsPreserveUnescapedSlashesAndLiteralBackslashes() {
        val titles = listOf("Europe/Madrid", "Literal \\/ and \\\\/; \"quote\"; 漢")
        val root = JSONObject(backup(*titles.map { note(it, "Personal") }.toTypedArray()))
        root.getJSONObject("settings").put("worldCityIds", JSONArray().put("Europe/Madrid"))
        val single = com.example.data.BackupJsonParts.single(root)
        val parts = com.example.data.BackupJsonParts.split(root, maxNotes = 1).toList()
        assertTrue(single.contains("Europe/Madrid"))
        assertTrue(parts.first().contains("Europe/Madrid"))
        assertEquals(titles, (0 until 2).map {
            BackupImportValidator.validate(single).getJSONArray("notes").getJSONObject(it).getString("title")
        })
        assertEquals(titles, parts.map {
            BackupImportValidator.validate(it).getJSONArray("notes").getJSONObject(0).getString("title")
        })
        assertEquals(2, parts.size)
    }
}
