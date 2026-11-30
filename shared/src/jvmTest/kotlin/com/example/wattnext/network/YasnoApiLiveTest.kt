package com.example.wattnext.network

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertTrue

// Справжній запит до YASNO (потрібен інтернет). Показує, що клієнт Ktor працює
class YasnoApiLiveTest {

    @Test
    fun loadsKyivSchedules() = runBlocking {
        val schedules = YasnoApi().loadSchedules(regionId = 25, dsoId = 902)

        println("Отримано черг: ${schedules.size}")
        println("Черга 20.1 сьогодні: ${schedules["20.1"]?.today?.slots}")

        assertTrue(schedules.isNotEmpty())
    }
}
