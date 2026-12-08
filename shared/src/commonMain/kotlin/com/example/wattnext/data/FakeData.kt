package com.example.wattnext.data

// Тестові дані, які ще не замінені справжніми
object FakeData {

    // Адреса за замовчуванням: показується при першому запуску, поки користувач не зберіг свою
    val address = UserAddress(operator = Operator.KYIV, queue = "20.1", details = "вул. Хрещатик, 12")

    // Тестовий «поточний час» у хвилинах (450 = 07:30); справжній годинник — етап 4
    val nowMinute = 450

    // Години без світла за останні 7 днів; справжня статистика — етап 4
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
