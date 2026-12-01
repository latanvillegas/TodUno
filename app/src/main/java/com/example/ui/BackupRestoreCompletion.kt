package com.example.ui

import com.example.data.BackupAlarmsRestoreException
import com.example.data.BackupImportSummary
import com.example.data.BackupPreferencesRestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONException
import java.io.IOException

/**
 * Room can commit before the other stores. Reconcile committed records even
 * when preferences or recurring alarms fail. A malformed backup must not
 * cause side effects, and coroutine cancellation must propagate.
 */
internal suspend fun completeBackupRestore(
    restore: suspend () -> BackupImportSummary,
    reconcile: suspend () -> Boolean
): String {
    val message = try {
        val summary = restore()
        "Restaurado: ${summary.notesImported} notas nuevas, " +
            "${summary.calculationsImported} cálculos, ${summary.worldCitiesCount} ciudades y " +
            "${summary.alarmsImported} alarmas nuevas."
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: BackupPreferencesRestoreException) {
        "Se guardaron los datos disponibles, pero no todas las preferencias. Vuelve a importar el respaldo."
    } catch (_: BackupAlarmsRestoreException) {
        "Se restauraron notas, historial y preferencias, pero no se completó la restauración o programación de alarmas. Reintenta el respaldo."
    } catch (_: IOException) {
        return "No se pudo completar la restauración. Inténtalo nuevamente."
    } catch (_: IllegalArgumentException) {
        return "Archivo JSON inválido o incompatible."
    } catch (_: JSONException) {
        return "Archivo JSON inválido o incompatible."
    } catch (_: Exception) {
        return "No se pudo completar la restauración."
    }

    val complete = try {
        reconcile()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        false
    }
    return if (complete) message
        else "$message No se pudo completar la sincronización de recordatorios. Reintenta el respaldo."
}

/** Independent best-effort reconciliation of committed notes and preferences. */
internal suspend fun reconcileBackupReminders(
    restoreNotes: suspend () -> Boolean,
    restoreSettings: suspend () -> Unit
): Boolean {
    val notesComplete = try {
        restoreNotes()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        false
    }
    val settingsComplete = try {
        restoreSettings()
        true
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        false
    }
    return notesComplete && settingsComplete
}
