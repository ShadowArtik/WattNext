package com.example.wattnext.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.wattnext.db.WattNextDatabase
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Перевірка кешу графіка на справжній базі SQLite, але в пам'яті (без файлу на диску)
class ScheduleCacheTest {

    // Нова порожня база для кожного тесту
    private val database = WattNextDatabase(
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), WattNextDatabase.Schema)
    )
    private val cache = ScheduleCache(database)

    private val kyiv = UserAddress(operator = Operator.KYIV, queue = "20.1")

    private val schedule = QueueSchedule(
        today = DaySchedule(
            date = "08.12.2026",
            slots = listOf(
                OutageSlot(0, 360, SlotType.ON),
                OutageSlot(360, 630, SlotType.OFF),
            ),
        ),
        tomorrow = DaySchedule(date = "09.12.2026", slots = emptyList()),
    )

    @Test
    fun savedScheduleIsLoadedBack() {
        cache.save(kyiv, schedule, savedAtMillis = 1_765_000_000_000)
        // Повертається той самий графік разом із часом збереження
        assertEquals(schedule.copy(updatedAtMillis = 1_765_000_000_000), cache.load(kyiv))
    }

    @Test
    fun updateTimeIsShownInKyivTime() {
        // 1_765_000_000_000 мс = 06.12.2025 05:46:40 UTC = 07:46 за Києвом (зима, UTC+2)
        cache.save(kyiv, schedule, savedAtMillis = 1_765_000_000_000)
        assertEquals("06.12.2025 07:46", kyivDateTimeText(cache.load(kyiv)!!.updatedAtMillis!!))
    }

    @Test
    fun cacheOfOtherQueueIsIgnored() {
        cache.save(kyiv, schedule)
        assertNull(cache.load(kyiv.copy(queue = "21.1")))
    }

    @Test
    fun emptyDatabaseHasNoCache() {
        assertNull(cache.load(kyiv))
    }
}
