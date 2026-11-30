    package com.example.wattnext.data

import com.example.wattnext.network.DayDto
import com.example.wattnext.network.GroupScheduleDto
import com.example.wattnext.network.SlotDto
import com.example.wattnext.network.YasnoApi

// Репозиторій — єдине місце, звідки екрани беруть графіки.
// Екран не знає, звідки дані: зараз з мережі, на етапі 3 додамо локальну базу.
class ScheduleRepository(
    private val api: YasnoApi = YasnoApi(),
) {
    // Графік черги користувача на сьогодні й завтра
    suspend fun loadSchedule(address: UserAddress): QueueSchedule {
        val all = api.loadSchedules(address.operator.regionId, address.operator.dsoId)
        val group = all[address.queue] ?: error("Черга ${address.queue} не знайдена у відповіді сервера")
        return group.toQueueSchedule()
    }
}

// Перетворення DTO (формат YASNO) у модель застосунку

internal fun GroupScheduleDto.toQueueSchedule() = QueueSchedule(
    today = today.toDaySchedule(),
    tomorrow = tomorrow.toDaySchedule(),
)

internal fun DayDto?.toDaySchedule(): DaySchedule {
    if (this == null) return DaySchedule(date = "", slots = emptyList())
    return DaySchedule(
        date = formatDate(date),
        slots = slots.map { it.toOutageSlot() },
    )
}

internal fun SlotDto.toOutageSlot() = OutageSlot(
    start = start,
    end = end,
    type = when (type) {
        "Definite" -> SlotType.OFF     // точно відключення
        "NotPlanned" -> SlotType.ON    // відключення не заплановано
        else -> SlotType.MAYBE         // будь-який інший тип вважаємо можливим відключенням
    },
)

// "2026-11-30T00:00:00+02:00" -> "30.11.2026"
internal fun formatDate(iso: String): String {
    val parts = iso.take(10).split("-")
    return if (parts.size == 3) "${parts[2]}.${parts[1]}.${parts[0]}" else iso
}
