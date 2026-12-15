package com.example.wattnext.network

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

// Справжній обмін із нашим сервером. Перед запуском: Docker з PostgreSQL і сервер (main у модулі server).
// Перевіряє, що клієнт і сервер однаково розуміють формат JSON
class ReportsApiLiveTest {

    private val api = ReportsApi()

    @Test
    fun sentReportIsCounted() = runBlocking {
        val before = api.counts(operator = "KYIV", queue = "60.1")

        val afterSend = api.send(ReportRequestDto(operator = "KYIV", queue = "60.1", hasLight = false))
        println("Було: $before, після надсилання: $afterSend")

        // Сервер зарахував рівно одну нову позначку «Немає світла»
        assertEquals(before.withoutLight + 1, afterSend.withoutLight)
        assertEquals(before.withLight, afterSend.withLight)

        // Окремий GET бачить те саме
        assertEquals(afterSend, api.counts(operator = "KYIV", queue = "60.1"))
    }
}
