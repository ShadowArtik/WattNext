package com.example.wattnext.network

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Перевірка розбору JSON без інтернету: беремо зразок відповіді YASNO у вигляді рядка
class YasnoDtoTest {

    private val sample = """
        {
          "20.1": {
            "today": {
              "slots": [
                { "start": 0, "end": 360, "type": "NotPlanned" },
                { "start": 360, "end": 630, "type": "Definite" }
              ],
              "date": "2026-11-30T00:00:00+02:00",
              "status": "ScheduleApplies",
              "unknownField": 123
            },
            "tomorrow": { "slots": [], "date": "2026-12-01T00:00:00+02:00", "status": "WaitingForSchedule" },
            "updatedOn": "2026-11-30T09:30:01+00:00"
          },
          "21.1": { "updatedOn": "" }
        }
    """.trimIndent()

    @Test
    fun parsesScheduleOfGroup() {
        val result = yasnoJson.decodeFromString<Map<String, GroupScheduleDto>>(sample)

        val group = result.getValue("20.1")
        val today = group.today!!
        assertEquals(2, today.slots.size)
        assertEquals(SlotDto(360, 630, "Definite"), today.slots[1])
        assertEquals("ScheduleApplies", today.status)
        assertTrue(group.tomorrow!!.slots.isEmpty())
    }

    @Test
    fun missingFieldsGetDefaults() {
        val result = yasnoJson.decodeFromString<Map<String, GroupScheduleDto>>(sample)

        val group = result.getValue("21.1")
        assertNull(group.today)
        assertNull(group.tomorrow)
    }
}
