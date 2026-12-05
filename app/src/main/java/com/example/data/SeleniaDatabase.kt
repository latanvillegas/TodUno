package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "calendar_notes",
    indices = [
        Index(value = ["dateKey"]),
        Index(value = ["createdAt"]),
        Index(value = ["seriesId"])
    ]
)
data class CalendarNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val year: Int,
    val month: Int,
    val day: Int,
    val title: String,
    val category: String,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val eventStart: String? = null,
    val eventEnd: String? = null,
    val eventZone: String? = null,
    val seriesId: String? = null,
    val externalUid: String? = null
)

@Entity(
    tableName = "calculation_history",
    indices = [
        Index(value = ["createdAt"])
    ]
)
data class CalculationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val expression: String,
    val result: String,
    val badgeLabel: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class BackupRowsMergeResult(
    val notesImported: Int,
    val calculationsImported: Int
)

private data class BackupNoteKey(
    val dateKey: String, val title: String, val category: String,
    val start: String?, val end: String?, val zone: String?, val seriesId: String?,
    val reminderEnabled: Boolean, val reminderHour: Int?, val reminderMinute: Int?,
    val externalUid: String?
)
private data class BackupCalculationKey(val expression: String, val result: String)

private fun CalendarNoteEntity.backupKey() =
    BackupNoteKey(dateKey, title.trim().lowercase(), category.trim().lowercase(), eventStart, eventEnd,
        eventZone, seriesId, reminderEnabled, reminderHour.takeIf { reminderEnabled },
        reminderMinute.takeIf { reminderEnabled }, externalUid)

private fun CalculationHistoryEntity.backupKey() =
    BackupCalculationKey(expression.trim(), result.trim())

@Dao
interface SeleniaDao {
    @Query("SELECT * FROM calendar_notes ORDER BY reminderHour ASC, reminderMinute ASC, createdAt ASC")
    fun observeAllNotes(): Flow<List<CalendarNoteEntity>>

    @Query("SELECT * FROM calendar_notes ORDER BY year ASC, month ASC, day ASC, reminderHour ASC, reminderMinute ASC, createdAt ASC")
    suspend fun getAllNotesSnapshot(): List<CalendarNoteEntity>

    @Query("SELECT * FROM calendar_notes WHERE dateKey = :dateKey")
    suspend fun getNotesOnDate(dateKey: String): List<CalendarNoteEntity>

    /** Preserve the manual-entry duplicate policy inside a Room transaction. */
    @Transaction
    suspend fun insertManualNoteIfAbsent(note: CalendarNoteEntity): Long {
        if (getNotesOnDate(note.dateKey).any {
                it.title.equals(note.title, ignoreCase = true) &&
                    it.category.equals(note.category, ignoreCase = true)
            }) return 0L
        return insertNote(note)
    }

    @Query("SELECT * FROM calendar_notes WHERE reminderEnabled = 1 ORDER BY createdAt ASC")
    suspend fun getNotesWithReminders(): List<CalendarNoteEntity>

    @Query("SELECT * FROM calendar_notes WHERE id = :id AND reminderEnabled = 1 LIMIT 1")
    suspend fun getActiveReminderById(id: Long): CalendarNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: CalendarNoteEntity): Long

    @Query(
        """
        UPDATE calendar_notes
        SET title = :title,
            category = :category,
            reminderEnabled = :reminderEnabled,
            reminderHour = :reminderHour,
            reminderMinute = :reminderMinute
        WHERE id = :noteId
        """
    )
    suspend fun updateNoteFields(
        noteId: Long,
        title: String,
        category: String,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int
    )

    @Query("SELECT * FROM calendar_notes WHERE seriesId = :seriesId")
    suspend fun getSeries(seriesId: String): List<CalendarNoteEntity>

    @Query("UPDATE calendar_notes SET title = :title WHERE seriesId = :seriesId")
    suspend fun renameSeries(seriesId: String, title: String): Int

    @Query("DELETE FROM calendar_notes WHERE seriesId = :seriesId")
    suspend fun deleteSeries(seriesId: String): Int

    @Transaction
    suspend fun changeSeries(seriesId: String, title: String?): List<CalendarNoteEntity> {
        val rows = getSeries(seriesId)
        if (title == null) deleteSeries(seriesId) else renameSeries(seriesId, title)
        return rows
    }

    @Query("DELETE FROM calendar_notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: Long)

    @Query("SELECT * FROM calculation_history ORDER BY createdAt DESC LIMIT 30")
    fun observeCalculationHistory(): Flow<List<CalculationHistoryEntity>>

    @Query("SELECT * FROM calculation_history ORDER BY createdAt DESC LIMIT 50")
    suspend fun getAllHistorySnapshot(): List<CalculationHistoryEntity>

    @Query("SELECT COUNT(*) FROM calculation_history")
    suspend fun countHistory(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistoryRecord(record: CalculationHistoryEntity): Long

    @Query(
        """
        DELETE FROM calculation_history
        WHERE id NOT IN (
            SELECT id FROM calculation_history
            ORDER BY createdAt DESC
            LIMIT :keepLimit
        )
        """
    )
    suspend fun pruneOldHistoryRecords(keepLimit: Int = 50)

    @Transaction
    suspend fun insertAndPruneHistoryRecord(record: CalculationHistoryEntity, keepLimit: Int = 50): Long {
        val insertedId = insertHistoryRecord(record)
        pruneOldHistoryRecords(keepLimit)
        return insertedId
    }

    @Query("DELETE FROM calculation_history")
    suspend fun clearCalculationHistory()

    // Read, deduplicate, insert and prune under the same Room transaction.
    @Transaction
    suspend fun mergeBackupRecords(
        notes: List<CalendarNoteEntity>,
        history: List<CalculationHistoryEntity>
    ): BackupRowsMergeResult {
        val noteKeys = getAllNotesSnapshot().mapTo(HashSet()) { it.backupKey() }
        val calculationKeys = getAllHistorySnapshot().mapTo(HashSet()) { it.backupKey() }
        var notesImported = 0
        var calculationsImported = 0
        for (note in notes) {
            if (noteKeys.add(note.backupKey())) {
                insertNote(note.copy(id = 0L))
                notesImported++
            }
        }
        for (record in history) {
            if (calculationKeys.add(record.backupKey())) {
                insertHistoryRecord(record.copy(id = 0L))
                calculationsImported++
            }
        }
        if (calculationsImported > 0) pruneOldHistoryRecords(keepLimit = 50)
        return BackupRowsMergeResult(notesImported, calculationsImported)
    }
}

@Database(
    entities = [
        CalendarNoteEntity::class,
        CalculationHistoryEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class SeleniaDatabase : RoomDatabase() {
    abstract fun seleniaDao(): SeleniaDao

    companion object {
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE calendar_notes ADD COLUMN reminderHour INTEGER NOT NULL DEFAULT 9")
                db.execSQL("ALTER TABLE calendar_notes ADD COLUMN reminderMinute INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE calendar_notes ADD COLUMN eventStart TEXT")
                db.execSQL("ALTER TABLE calendar_notes ADD COLUMN eventEnd TEXT")
                db.execSQL("ALTER TABLE calendar_notes ADD COLUMN eventZone TEXT")
                db.execSQL("ALTER TABLE calendar_notes ADD COLUMN seriesId TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_calendar_notes_seriesId ON calendar_notes(seriesId)")
            }
        }

        // Preserve all v5 rows and IDs. Existing events have unknown external identity.
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE calendar_notes ADD COLUMN externalUid TEXT")
            }
        }

        @Volatile
        private var INSTANCE: SeleniaDatabase? = null

        fun getInstance(context: Context): SeleniaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SeleniaDatabase::class.java,
                    "selenia_lunar_calc.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
