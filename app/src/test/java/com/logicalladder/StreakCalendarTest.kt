package com.logicalladder

import com.logicalladder.data.repository.StreakCalendar
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class StreakCalendarTest {

    @Test
    fun civilDayIndex_unixEpochIsZero() {
        assertEquals(0L, StreakCalendar.civilDayIndex(1970, 1, 1))
    }

    @Test
    fun civilDayIndex_nextCalendarDayIsPlusOne() {
        val today = StreakCalendar.civilDayIndex(2026, 12, 11)
        assertEquals(today + 1L, StreakCalendar.civilDayIndex(2026, 12, 12))
    }

    @Test
    fun chicagoEveningAndNextMorningAreConsecutiveLocalDays() {
        val chicago = TimeZone.getTimeZone("America/Chicago")
        val evening = calendarMillis(2026, Calendar.DECEMBER, 11, 19, 0, chicago)
        val nextMorning = calendarMillis(2026, Calendar.DECEMBER, 12, 8, 0, chicago)
        val eveningDay = StreakCalendar.localDayIndex(evening, chicago)
        val morningDay = StreakCalendar.localDayIndex(nextMorning, chicago)
        assertEquals(eveningDay + 1L, morningDay)
    }

    private fun calendarMillis(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        zone: TimeZone
    ): Long {
        return Calendar.getInstance(zone).apply {
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
