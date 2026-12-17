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

// Скільки хвилин за графіком немає світла. Рахуємо лише точні відключення (OFF);
// «можливі» (MAYBE) не враховуємо — світло тоді може й бути
fun DaySchedule.minutesOff(): Int =
    slots.filter { it.type == SlotType.OFF }.sumOf { it.end - it.start }

// Графік черги на сьогодні й завтра; fromCache = true — графік узято з локальної бази, бо мережа недоступна.
// updatedAtMillis — коли збережений графік було завантажено з мережі (null — невідомо)
data class QueueSchedule(
    val today: DaySchedule,
    val tomorrow: DaySchedule,
    val fromCache: Boolean = false,
    val updatedAtMillis: Long? = null,
)

// Оператор системи розподілу (DSO). regionId і dsoId — номери, за якими його знає API YASNO
enum class Operator(val title: String, val place: String, val regionId: Int, val dsoId: Int) {
    KYIV("ДТЕК Київські електромережі", "Київ", 25, 902),
    DNIPRO_DTEK("ДТЕК Дніпровські електромережі", "Дніпропетровська обл.", 3, 301),
    DNIPRO_CEK("ЦЕК", "Дніпропетровська обл.", 3, 303),
}

// Адреса користувача: оператор, черга та необов'язкові подробиці (вулиця, будинок)
data class UserAddress(
    val operator: Operator,
    val queue: String,
    val details: String? = null,
) {
    // Підпис для головного екрана, наприклад "Київ · вул. Хрещатик, 12 · черга 20.1"
    val label: String
        get() = listOfNotNull(operator.place, details, "черга $queue").joinToString(" · ")
}

// Налаштування нагадувань: чи увімкнені та за скільки хвилин до відключення попереджати
data class ReminderSettings(
    val enabled: Boolean = false,
    val minutesBefore: Int = 30,
)

// Тема оформлення, яку обрав користувач: як у системі, завжди світла або завжди темна
enum class ThemeMode { SYSTEM, LIGHT, DARK }

// Статистика одного дня: підпис дня та скільки годин не було світла;
// hoursOff = null — даних за цей день немає (застосунок тоді не відкривали)
data class DayStat(
    val label: String,
    val hoursOff: Double?,
)
