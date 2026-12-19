package com.example.wattnext.data

enum class SlotType { ON, OFF, MAYBE }

// start, end — хвилини від 00:00 (540 = 09:00, 1440 = 24:00)
data class OutageSlot(
    val start: Int,
    val end: Int,
    val type: SlotType,
)

// Порожній slots — графік ще не опубліковано
data class DaySchedule(
    val date: String,
    val slots: List<OutageSlot>,
)

// Лише точні відключення: при MAYBE світло може й бути
fun DaySchedule.minutesOff(): Int =
    slots.filter { it.type == SlotType.OFF }.sumOf { it.end - it.start }

// fromCache — графік із локальної бази (немає мережі); updatedAtMillis — коли його завантажено з мережі
data class QueueSchedule(
    val today: DaySchedule,
    val tomorrow: DaySchedule,
    val fromCache: Boolean = false,
    val updatedAtMillis: Long? = null,
)

// regionId і dsoId — ідентифікатори оператора в API YASNO
enum class Operator(val title: String, val place: String, val regionId: Int, val dsoId: Int) {
    KYIV("ДТЕК Київські електромережі", "Київ", 25, 902),
    DNIPRO_DTEK("ДТЕК Дніпровські електромережі", "Дніпропетровська обл.", 3, 301),
    DNIPRO_CEK("ЦЕК", "Дніпропетровська обл.", 3, 303),
}

data class UserAddress(
    val operator: Operator,
    val queue: String,
    val details: String? = null,
) {
    // "Київ · вул. Хрещатик, 12 · черга 20.1"
    val label: String
        get() = listOfNotNull(operator.place, details, "черга $queue").joinToString(" · ")
}

data class ReminderSettings(
    val enabled: Boolean = false,
    val minutesBefore: Int = 30,
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

// hoursOff = null — даних немає (застосунок того дня не відкривали)
data class DayStat(
    val label: String,
    val hoursOff: Double?,
)
