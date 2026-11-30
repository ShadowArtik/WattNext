package com.example.wattnext.data

import com.example.wattnext.network.DayDto
import com.example.wattnext.network.GroupScheduleDto
import com.example.wattnext.network.SlotDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Перевірка перетворення DTO YASNO у модель застосунку
class ScheduleMappingTest {

    @Test
    fun slotTypesAreMapped() {
        assertEquals(SlotType.OFF, SlotDto(0, 60, "Definite").toOutageSlot().type)
        assertEquals(SlotType.ON, SlotDto(0, 60, "NotPlanned").toOutageSlot().type)
        assertEquals(SlotType.MAYBE, SlotDto(0, 60, "SomethingElse").toOutageSlot().type)
    }

    @Test
    fun dateIsFormatted() {
        assertEquals("30.11.2026", formatDate("2026-11-30T00:00:00+02:00"))
    }

    @Test
    fun missingDayBecomesEmptySchedule() {
        val dto = GroupScheduleDto(
            today = DayDto(slots = listOf(SlotDto(360, 630, "Definite")), date = "2026-11-30T00:00:00+02:00"),
            tomorrow = null,
        )
        val schedule = dto.toQueueSchedule()

        assertEquals(OutageSlot(360, 630, SlotType.OFF), schedule.today.slots.single())
        assertTrue(schedule.tomorrow.slots.isEmpty())
    }
}
