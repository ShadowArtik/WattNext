package com.example.wattnext.data

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

// Перевірка розрахунку нагадувань
@OptIn(ExperimentalTime::class)
class ReminderPlanTest {

    private val today = LocalDate(2026, 12, 9)

    // Сьогодні: відключення 06:00–12:30 (два відрізки OFF підряд) і 20:00–24:00, яке триває до 02:00 завтра.
    // Завтра: ще одне відключення 10:00–14:00
    private val schedule = QueueSchedule(
        today = DaySchedule(
            date = "09.12.2026",
            slots = listOf(
                OutageSlot(0, 360, SlotType.ON),
                OutageSlot(360, 540, SlotType.OFF),
                OutageSlot(540, 750, SlotType.OFF),     // продовження — окремого нагадування немає
                OutageSlot(750, 1200, SlotType.MAYBE),  // «можливо» — не нагадуємо
                OutageSlot(1200, 1440, SlotType.OFF),
            ),
        ),
        tomorrow = DaySchedule(
            date = "10.12.2026",
            slots = listOf(
                OutageSlot(0, 120, SlotType.OFF),       // продовження вчорашнього відключення
                OutageSlot(120, 600, SlotType.ON),
                OutageSlot(600, 840, SlotType.OFF),
                OutageSlot(840, 1440, SlotType.ON),
            ),
        ),
    )

    private val on30 = ReminderSettings(enabled = true, minutesBefore = 30)

    @Test
    fun kyivInstantUsesKyivTimeZone() {
        // Взимку Київ = UTC+2, тож 00:00 у Києві — це 22:00 UTC попереднього дня
        assertEquals(Instant.parse("2026-12-08T22:00:00Z"), today.kyivInstant(0))
    }

    @Test
    fun kyivDateTimeTextFormatsForLog() {
        assertEquals("09.12.2026 05:30", kyivDateTimeText(today.kyivInstant(330).toEpochMilliseconds()))
    }

    @Test
    fun parseDateTextReadsScheduleFormat() {
        assertEquals(today, parseDateText("09.12.2026"))
        assertNull(parseDateText(""))
        assertNull(parseDateText("31.02.2026"))
    }

    @Test
    fun remindsBeforeEachOutageStart() {
        val reminders = planReminders(schedule, on30, now = today.kyivInstant(5 * 60))  // зараз 05:00

        assertEquals(
            listOf(
                Reminder(today.kyivInstant(330).toEpochMilliseconds(), "09.12.2026", 360),   // о 05:30 про 06:00
                Reminder(today.kyivInstant(1170).toEpochMilliseconds(), "09.12.2026", 1200), // о 19:30 про 20:00
                Reminder(LocalDate(2026, 12, 10).kyivInstant(570).toEpochMilliseconds(), "10.12.2026", 600), // завтра о 09:30
            ),
            reminders,
        )
    }

    @Test
    fun skipsRemindersInThePast() {
        val reminders = planReminders(schedule, on30, now = today.kyivInstant(5 * 60 + 45))  // зараз 05:45

        // Нагадування про 06:00 мало бути о 05:30 — уже минуло
        assertEquals(listOf(1200, 600), reminders.map { it.outageStart })
    }

    @Test
    fun noRemindersWhenDisabled() {
        val reminders = planReminders(schedule, on30.copy(enabled = false), now = today.kyivInstant(0))
        assertTrue(reminders.isEmpty())
    }
}
