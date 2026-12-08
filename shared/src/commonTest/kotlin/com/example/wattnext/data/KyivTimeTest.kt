package com.example.wattnext.data

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

// Перевірка перетворення дати й часу у формат графіка
class KyivTimeTest {

    private val morning = LocalDateTime(2026, 12, 8, 7, 30)

    @Test
    fun minuteOfDayCountsFromMidnight() {
        assertEquals(450, morning.minuteOfDay())
    }

    @Test
    fun dateTextMatchesScheduleFormat() {
        assertEquals("08.12.2026", morning.dateText())
    }
}
