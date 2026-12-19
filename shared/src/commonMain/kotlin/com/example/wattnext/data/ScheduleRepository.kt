    package com.example.wattnext.data

import com.example.wattnext.network.DayDto
import com.example.wattnext.network.GroupScheduleDto
import com.example.wattnext.network.SlotDto
import com.example.wattnext.network.YasnoApi
import kotlin.coroutines.cancellation.CancellationException

// Єдине джерело графіків для екранів: мережа, а без неї — кеш
class ScheduleRepository(
    private val api: YasnoApi,
    private val cache: ScheduleCache,
    private val history: HistoryStorage,
) {
    suspend fun loadSchedule(address: UserAddress): QueueSchedule {
        return try {
            val fresh = loadFromNetwork(address)
            cache.save(address, fresh)
            history.record(address, fresh)
            fresh
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val cached = cache.load(address) ?: throw e
            cached.copy(fromCache = true)
        }
    }

    private suspend fun loadFromNetwork(address: UserAddress): QueueSchedule {
        val all = api.loadSchedules(address.operator.regionId, address.operator.dsoId)
        val group = all[address.queue] ?: error("Черга ${address.queue} не знайдена у відповіді сервера")
        return group.toQueueSchedule()
    }
}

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
        "Definite" -> SlotType.OFF
        "NotPlanned" -> SlotType.ON
        else -> SlotType.MAYBE         // інші типи — можливе відключення
    },
)

// "2026-11-30T00:00:00+02:00" -> "30.11.2026"
internal fun formatDate(iso: String): String {
    val parts = iso.take(10).split("-")
    return if (parts.size == 3) "${parts[2]}.${parts[1]}.${parts[0]}" else iso
}
