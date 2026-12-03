package com.example

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.domain.SimpleDate
import com.example.notifications.LunarNotificationReceiver
import com.example.notifications.SeleniaAlertManager
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AlarmStabilityRegressionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val zone = TimeZone.getTimeZone("America/Lima")
    private fun time(day: Int, hour: Int, minute: Int = 0): Long =
        Calendar.getInstance(zone).apply {
            clear()
            set(2026, Calendar.NOVEMBER, day, hour, minute, 0)
        }.timeInMillis

    @Test
    fun fullNoteIdsProduceDistinctPendingIntents() {
        val first = SeleniaAlertManager.noteReminderIntent(context, 1L)
        val second = SeleniaAlertManager.noteReminderIntent(context, 10_001L)
        val large = SeleniaAlertManager.noteReminderIntent(context, Long.MAX_VALUE)
        assertFalse(first.filterEquals(second))
        assertEquals(Long.MAX_VALUE, SeleniaAlertManager.noteIdFromIntent(large))
        assertNotEquals(SeleniaAlertManager.noteNotificationTag(1L),
            SeleniaAlertManager.noteNotificationTag(10_001L))
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val p1 = PendingIntent.getBroadcast(context, 8000, first, flags)
        val p2 = PendingIntent.getBroadcast(context, 8000, second, flags)
        try {
            assertNotEquals(p1, p2)
            SeleniaAlertManager.cancelNoteReminder(context, 1L)
            assertNull(PendingIntent.getBroadcast(context, 8000, first,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE))
            assertEquals(p2, PendingIntent.getBroadcast(context, 8000, second,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE))
        } finally { p1.cancel(); p2.cancel() }
    }

    @Test
    fun legacyNotesAreRecognizedWithoutConfusingLunarOrTimerAlarms() {
        fun old(id: Int) = Intent(context, LunarNotificationReceiver::class.java)
            .putExtra(SeleniaAlertManager.EXTRA_NOTIFICATION_ID, id)
        assertTrue(SeleniaAlertManager.isLegacyNoteAlarm(old(8001)))
        assertFalse(SeleniaAlertManager.isLegacyNoteAlarm(old(5000)))
        assertFalse(SeleniaAlertManager.isLegacyNoteAlarm(old(4001)))
    }

    @Test
    fun reconciliationDoesNotReplayMissedReminder() {
        val now = time(29, 12)
        val date = SimpleDate(2026, 11, 29)
        assertNull(SeleniaAlertManager.reminderTriggerMs(date, 9, 0, now, zone, false))
        assertEquals(now + 8000L,
            SeleniaAlertManager.reminderTriggerMs(date, 9, 0, now, zone, true))
        assertNull(SeleniaAlertManager.reminderTriggerMs(SimpleDate(2026, 11, 28),
            9, 0, now, zone, true))
    }

    @Test
    fun futureReminderUsesSelectedLocalTime() {
        val now = time(29, 12)
        assertEquals(time(29, 19, 45), SeleniaAlertManager.reminderTriggerMs(
            SimpleDate(2026, 11, 29), 19, 45, now, zone, false))
    }
    @Test
    fun reminderWindowMatchesModernPlatformMinimum() {
        assertEquals(300_000L, SeleniaAlertManager.noteReminderWindowMs(24))
        assertEquals(300_000L, SeleniaAlertManager.noteReminderWindowMs(30))
        assertEquals(600_000L, SeleniaAlertManager.noteReminderWindowMs(31))
        assertEquals(600_000L, SeleniaAlertManager.noteReminderWindowMs(36))
    }
}
