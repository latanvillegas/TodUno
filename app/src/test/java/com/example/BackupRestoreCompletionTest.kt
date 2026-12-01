package com.example

import com.example.data.BackupAlarmsRestoreException
import com.example.data.BackupImportSummary
import com.example.data.BackupPreferencesRestoreException
import com.example.ui.completeBackupRestore
import com.example.ui.reconcileBackupReminders
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class BackupRestoreCompletionTest {
    @Test fun successfulRestoreReportsCounts() = runBlocking {
        var calls = 0
        val message = completeBackupRestore({ BackupImportSummary(2, 3, 4, 5) }, { calls++; true })
        assertEquals(1, calls)
        assertEquals("Restaurado: 2 notas nuevas, 3 cálculos, 4 ciudades y 5 alarmas nuevas.", message)
    }

    @Test fun partialStoreFailuresStillReconcileCommittedNotes() = runBlocking {
        for (failure in listOf(
            BackupPreferencesRestoreException(IOException("synthetic")),
            BackupAlarmsRestoreException(IOException("synthetic"))
        )) {
            var calls = 0
            val message = completeBackupRestore({ throw failure }, { calls++; true })
            assertEquals(1, calls)
            assertTrue(message.contains("respaldo"))
            assertFalse(message.startsWith("Restaurado:"))
        }
    }

    @Test fun rejectedBackupDoesNotReconcile() = runBlocking {
        var calls = 0
        val message = completeBackupRestore({ throw IllegalArgumentException("synthetic") }, { calls++; true })
        assertEquals(0, calls)
        assertEquals("Archivo JSON inválido o incompatible.", message)
    }

    @Test fun schedulingFailureReportsWarningWithoutLosingImportCounts() = runBlocking {
        val message = completeBackupRestore({ BackupImportSummary(1, 0, 0) }, { throw IOException("synthetic") })
        assertTrue(message.startsWith("Restaurado: 1 notas nuevas"))
        assertTrue(message.contains("sincronización de recordatorios"))
    }

    @Test fun noteFailureDoesNotSkipSettingsReconciliation() = runBlocking {
        var settingsCalls = 0
        assertFalse(reconcileBackupReminders({ throw IOException("synthetic") }, { settingsCalls++ }))
        assertEquals(1, settingsCalls)
    }

    @Test fun settingsFailureDoesNotDiscardCompletedNoteReconciliation() = runBlocking {
        var notesCalls = 0
        assertFalse(reconcileBackupReminders({ notesCalls++; true }, { throw IOException("synthetic") }))
        assertEquals(1, notesCalls)
    }

    @Test fun cancellationIsNeverConvertedIntoAnImportWarning() = runBlocking {
        val failure = runCatching {
            completeBackupRestore({ BackupImportSummary(1, 0, 0) }, { throw CancellationException("synthetic") })
        }.exceptionOrNull()
        assertTrue(failure is CancellationException)
        val before = runCatching {
            completeBackupRestore({ throw CancellationException("synthetic") }, { error("Unexpected reconciliation") })
        }.exceptionOrNull()
        assertTrue(before is CancellationException)
    }
}
