package com.example.wattnext.data

// Тип відрізка доби: світло є, відключення або можливе відключення
enum class SlotType { ON, OFF, MAYBE }

// Відрізок доби: start і end — хвилини від 00:00 (наприклад, 540 = 09:00, 1440 = 24:00)
data class OutageSlot(
    val start: Int,
    val end: Int,
    val type: SlotType,
)

// Графік на один день; порожній список slots означає, що графік ще не опубліковано
data class DaySchedule(
    val date: String,
    val slots: List<OutageSlot>,
)

// Налаштування нагадувань: чи увімкнені та за скільки хвилин до відключення попереджати
data class ReminderSettings(
    val enabled: Boolean = false,
    val minutesBefore: Int = 30,
)

// Статистика одного дня: підпис дня та скільки годин не було світла
data class DayStat(
    val label: String,
    val hoursOff: Double,
)
