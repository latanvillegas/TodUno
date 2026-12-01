package com.example.domain

import java.util.Calendar
import java.util.TimeZone

/** Weekly recurrence in the device civil time. Sunday is bit 0, Saturday bit 6. */
object WeeklyAlarmTime {
    const val EVERY_DAY = 127
    const val WEEKDAYS = 62
    const val WEEKEND = 65

    fun next(nowMillis: Long, zone: TimeZone, hour: Int, minute: Int, days: Int): Long? {
        if (hour !in 0..23 || minute !in 0..59 || days !in 1..127) return null
        val day = Calendar.getInstance(zone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        for (offset in 0..7) {
            if (days and (1 shl (day.get(Calendar.DAY_OF_WEEK) - 1)) != 0) {
                val target = Calendar.getInstance(zone).apply {
                    clear()
                    set(day.get(Calendar.YEAR), day.get(Calendar.MONTH), day.get(Calendar.DAY_OF_MONTH),
                        hour, minute, 0)
                }
                // Calendar normalizes a nonexistent local time forward through the DST gap.
                // In an overlap it selects the later standard-time occurrence.
                val millis = target.timeInMillis
                if (target.get(Calendar.DAY_OF_MONTH) == day.get(Calendar.DAY_OF_MONTH) &&
                    millis > nowMillis) return millis
            }
            day.add(Calendar.DAY_OF_MONTH, 1)
        }
        return null
    }
}
