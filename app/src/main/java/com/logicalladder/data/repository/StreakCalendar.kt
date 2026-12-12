package com.logicalladder.data.repository

import java.util.Calendar
import java.util.TimeZone

/**
 * Local civil-day index for streaks. Days are counted in the device time zone,
 * so an evening session and the next morning are consecutive days.
 */
internal object StreakCalendar {

    fun localDayIndex(nowMillis: Long, zone: TimeZone = TimeZone.getDefault()): Long {
        val calendar = Calendar.getInstance(zone)
        calendar.timeInMillis = nowMillis
        return civilDayIndex(
            year = calendar.get(Calendar.YEAR),
            month = calendar.get(Calendar.MONTH) + 1,
            day = calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** Days since 1970-01-01 for a Gregorian civil date. 1970-01-01 is 0. */
    internal fun civilDayIndex(year: Int, month: Int, day: Int): Long {
        var y = year
        val monthIndex = if (month <= 2) {
            y -= 1
            month + 9
        } else {
            month - 3
        }
        val era = if (y >= 0) y / 400 else (y - 399) / 400
        val yearOfEra = y - era * 400
        val dayOfYear = (153 * monthIndex + 2) / 5 + day - 1
        val dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear
        return era.toLong() * 146097L + dayOfEra.toLong() - 719468L
    }
}
