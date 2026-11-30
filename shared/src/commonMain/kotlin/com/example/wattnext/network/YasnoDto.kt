    package com.example.wattnext.network

import kotlinx.serialization.Serializable

// Класи DTO (Data Transfer Object) точно повторюють структуру JSON, який повертає YASNO.
// Анотація @Serializable каже плагіну компілятора згенерувати код перетворення JSON <-> об'єкт.
//
// Приклад відповіді (ключ — номер черги):
// {
//   "1.1": {
//     "today":    { "slots": [ { "start": 0, "end": 360, "type": "NotPlanned" }, ... ],
//                   "date": "2026-11-30T00:00:00+02:00", "status": "ScheduleApplies" },
//     "tomorrow": { "slots": [], "date": "2026-12-01T00:00:00+02:00", "status": "WaitingForSchedule" },
//     "updatedOn": "2026-11-30T09:30:01+00:00"
//   },
//   "2.1": { ... }
// }

// Відрізок доби: start і end — хвилини від 00:00; type — "Definite" (відключення), "NotPlanned" (світло є) тощо
@Serializable
data class SlotDto(
    val start: Int,
    val end: Int,
    val type: String,
)

// Графік на один день. Значення за замовчуванням рятують, якщо якогось поля немає у відповіді
@Serializable
data class DayDto(
    val slots: List<SlotDto> = emptyList(),
    val date: String = "",
    val status: String = "",
)

// Графік однієї черги на сьогодні й завтра
@Serializable
data class GroupScheduleDto(
    val today: DayDto? = null,
    val tomorrow: DayDto? = null,
    val updatedOn: String = "",
)
