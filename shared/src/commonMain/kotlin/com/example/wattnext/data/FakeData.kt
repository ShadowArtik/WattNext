package com.example.wattnext.data

// Тестові дані для екранів, поки застосунок не завантажує справжні графіки з мережі
object FakeData {

    // Тестова адреса та черга користувача
    val address = "Київ · вул. Хрещатик, 12 · черга 20.1"

    // Тестовий «поточний час» у хвилинах (450 = 07:30), щоб статус не залежав від справжнього годинника
    val nowMinute = 450

    val today = DaySchedule(
        date = "30.11.2026",
        slots = listOf(
            OutageSlot(start = 0, end = 120, type = SlotType.ON),       // 00:00–02:00
            OutageSlot(start = 120, end = 540, type = SlotType.OFF),    // 02:00–09:00
            OutageSlot(start = 540, end = 690, type = SlotType.ON),     // 09:00–11:30
            OutageSlot(start = 690, end = 1110, type = SlotType.OFF),   // 11:30–18:30
            OutageSlot(start = 1110, end = 1260, type = SlotType.ON),   // 18:30–21:00
            OutageSlot(start = 1260, end = 1440, type = SlotType.OFF),  // 21:00–24:00
        ),
    )

    val tomorrow = DaySchedule(
        date = "01.12.2026",
        slots = listOf(
            OutageSlot(start = 0, end = 240, type = SlotType.OFF),      // 00:00–04:00
            OutageSlot(start = 240, end = 600, type = SlotType.ON),     // 04:00–10:00
            OutageSlot(start = 600, end = 900, type = SlotType.MAYBE),  // 10:00–15:00
            OutageSlot(start = 900, end = 1440, type = SlotType.ON),    // 15:00–24:00
        ),
    )

    // Години без світла за останні 7 днів; останній день — сьогодні (17 год, як у графіку today)
    val week = listOf(
        DayStat(label = "Вт 24", hoursOff = 12.0),
        DayStat(label = "Ср 25", hoursOff = 10.5),
        DayStat(label = "Чт 26", hoursOff = 14.0),
        DayStat(label = "Пт 27", hoursOff = 8.0),
        DayStat(label = "Сб 28", hoursOff = 11.5),
        DayStat(label = "Нд 29", hoursOff = 9.0),
        DayStat(label = "Пн 30", hoursOff = 17.0),
    )
}
