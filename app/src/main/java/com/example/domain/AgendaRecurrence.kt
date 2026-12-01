package com.example.domain

/** Materialized, bounded agenda repetitions. Monthly rules skip nonexistent day-of-month. */
object AgendaRecurrence {
    enum class Frequency { DAILY, WEEKLY, MONTHLY }
    fun dates(start: SimpleDate, frequency: Frequency, count: Int, interval: Int = 1): List<SimpleDate> {
        require(interval in 1..366 && count in 1..366 && start.year in 1800..2200 && start.month in 1..12 &&
            start.day in 1..LunarAstronomer.daysInMonth(start.year, start.month))
        if (frequency != Frequency.MONTHLY) {
            val step = if (frequency == Frequency.DAILY) 1 else 7
            return List(count) { LunarAstronomer.addDays(start, it * step * interval) }.also { result ->
                require(result.last().year <= 2200)
            }
        }
        val result = ArrayList<SimpleDate>(count)
        var monthIndex = start.year * 12 + start.month - 1
        while (result.size < count) {
            val year = monthIndex / 12
            val month = monthIndex % 12 + 1
            require(year <= 2200)
            if (start.day <= LunarAstronomer.daysInMonth(year, month)) result += SimpleDate(year, month, start.day)
            monthIndex += interval
        }
        return result
    }
}
