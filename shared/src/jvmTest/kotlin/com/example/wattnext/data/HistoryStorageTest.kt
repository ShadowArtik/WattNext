package com.example.wattnext.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.wattnext.db.WattNextDatabase
import kotlinx.datetime.LocalDate
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Перевірка історії на справжній базі SQLite в пам'яті
class HistoryStorageTest {

    private val database = WattNextDatabase(
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), WattNextDatabase.Schema)
    )
    private val history = HistoryStorage(database)

    private val kyiv = UserAddress(operator = Operator.KYIV, queue = "20.1")
    private val dates = listOf("08.12.2026", "09.12.2026")

    // Сьогодні: 06:00–12:30 (390 хв) і 15:30–22:00 (390 хв) без світла, 22:00–24:00 «можливо» не рахується
    private val schedule = QueueSchedule(
        today = DaySchedule(
            date = "08.12.2026",
            slots = listOf(
                OutageSlot(0, 360, SlotType.ON),
                OutageSlot(360, 750, SlotType.OFF),
                OutageSlot(750, 930, SlotType.ON),
                OutageSlot(930, 1320, SlotType.OFF),
                OutageSlot(1320, 1440, SlotType.MAYBE),
            ),
        ),
        tomorrow = DaySchedule(date = "09.12.2026", slots = emptyList()),
    )

    @Test
    fun minutesOffCountsOnlyDefiniteOutages() {
        assertEquals(780, schedule.today.minutesOff())
    }

    @Test
    fun recordedDayIsReadBack() {
        history.record(kyiv, schedule)

        // Завтрашній графік не опубліковано — його в історії немає
        assertEquals(mapOf("08.12.2026" to 780), history.minutesOff(kyiv, dates))
    }

    @Test
    fun newerScheduleReplacesOldRecord() {
        history.record(kyiv, schedule)
        val updated = schedule.copy(today = schedule.today.copy(slots = listOf(OutageSlot(0, 120, SlotType.OFF))))
        history.record(kyiv, updated)

        assertEquals(mapOf("08.12.2026" to 120), history.minutesOff(kyiv, dates))
    }

    @Test
    fun otherQueueHasOwnHistory() {
        history.record(kyiv, schedule)
        assertTrue(history.minutesOff(kyiv.copy(queue = "21.1"), dates).isEmpty())
    }

    @Test
    fun lastWeekEndsTodayAndMarksMissingDays() {
        history.record(kyiv, schedule)
        val week = history.lastWeek(kyiv, today = LocalDate(2026, 12, 8))

        assertEquals(7, week.size)
        assertEquals(DayStat("Ср 02", null), week.first())   // 6 днів тому — даних немає
        assertEquals(DayStat("Вт 08", 13.0), week.last())    // сьогодні: 780 хв = 13 год
    }
}
