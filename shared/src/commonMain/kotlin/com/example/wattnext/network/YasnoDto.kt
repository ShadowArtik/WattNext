    package com.example.wattnext.network

import kotlinx.serialization.Serializable

// Відповідь YASNO: { "1.1": { "today": {...}, "tomorrow": {...}, "updatedOn": "..." }, "2.1": ... }

// start, end — хвилини від 00:00; type: "Definite" — відключення, "NotPlanned" — світло є
@Serializable
data class SlotDto(
    val start: Int,
    val end: Int,
    val type: String,
)

// Значення за замовчуванням — на випадок, якщо поля немає у відповіді
@Serializable
data class DayDto(
    val slots: List<SlotDto> = emptyList(),
    val date: String = "",
    val status: String = "",
)

@Serializable
data class GroupScheduleDto(
    val today: DayDto? = null,
    val tomorrow: DayDto? = null,
    val updatedOn: String = "",
)
