package com.example.wattnext.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// Перевірка текстів часу на головному екрані
class TimeTextTest {

    @Test
    fun formatsMinutesAsClock() {
        assertEquals("09:00", formatMinutes(540))
        assertEquals("24:00", formatMinutes(1440))
    }

    @Test
    fun timeLeftShowsHoursAndMinutes() {
        assertEquals("ще 2 год 05 хв", timeLeftText(125))
        assertEquals("ще 2 год", timeLeftText(120))
        assertEquals("ще 35 хв", timeLeftText(35))
        assertEquals("ще 1 хв", timeLeftText(1))
    }
}
