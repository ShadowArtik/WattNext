package com.example.wattnext.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.wattnext.db.WattNextDatabase
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Перевірка черги ненадісланих позначок на справжній базі SQLite в пам'яті
class ReportQueueTest {

    private val database = WattNextDatabase(
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), WattNextDatabase.Schema)
    )
    private val queue = ReportQueue(database)

    private val kyiv = UserAddress(operator = Operator.KYIV, queue = "20.1")

    @Test
    fun addedReportsAreReadBackInOrder() {
        queue.add(kyiv, hasLight = false, atMillis = 1_000)
        queue.add(kyiv, hasLight = true, atMillis = 2_000)

        val reports = queue.all()

        assertEquals(listOf(false, true), reports.map { it.hasLight })
        assertEquals(listOf(1_000L, 2_000L), reports.map { it.createdAtMillis })
        assertEquals(Operator.KYIV, reports.first().operator)
        assertEquals("20.1", reports.first().queue)
    }

    @Test
    fun sentReportIsRemoved() {
        queue.add(kyiv, hasLight = false, atMillis = 1_000)
        queue.add(kyiv, hasLight = true, atMillis = 2_000)

        queue.remove(queue.all().first().id)

        assertEquals(listOf(true), queue.all().map { it.hasLight })
    }

    @Test
    fun oldReportsAreDropped() {
        queue.add(kyiv, hasLight = false, atMillis = 1_000)
        queue.add(kyiv, hasLight = true, atMillis = 5_000)

        queue.removeOlderThan(3_000)

        assertEquals(listOf(5_000L), queue.all().map { it.createdAtMillis })
    }

    @Test
    fun emptyQueue() {
        assertTrue(queue.all().isEmpty())
    }
}
