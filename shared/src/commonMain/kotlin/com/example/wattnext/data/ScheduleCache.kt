package com.example.wattnext.data

import com.example.wattnext.db.CachedDay
import com.example.wattnext.db.WattNextDatabase

// Останній успішно завантажений графік; зберігається лише для останньої адреси
class ScheduleCache(database: WattNextDatabase) {

    private val queries = database.cachedScheduleQueries

    // savedAtMillis — коли графік отримано з мережі
    fun save(address: UserAddress, schedule: QueueSchedule, savedAtMillis: Long = currentMillis()) {
        queries.transaction {
            queries.clearSlots()
            queries.clearDays()
            saveDay(dayIndex = 0, address = address, day = schedule.today, savedAtMillis = savedAtMillis)
            saveDay(dayIndex = 1, address = address, day = schedule.tomorrow, savedAtMillis = savedAtMillis)
        }
    }

    // null — кешу немає або він для іншої адреси
    fun load(address: UserAddress): QueueSchedule? {
        val days = queries.selectDays().executeAsList()
        if (days.size != 2) return null

        // Показати чужий графік гірше, ніж нічого
        val sameAddress = days.all { it.operatorName == address.operator.name && it.queue == address.queue }
        if (!sameAddress) return null

        return QueueSchedule(
            today = loadDay(days[0]),
            tomorrow = loadDay(days[1]),
            updatedAtMillis = days[0].savedAt.takeIf { it > 0 },  // 0 — збережено до появи цього поля
        )
    }

    private fun saveDay(dayIndex: Long, address: UserAddress, day: DaySchedule, savedAtMillis: Long) {
        queries.insertDay(
            dayIndex = dayIndex,
            operatorName = address.operator.name,
            queue = address.queue,
            date = day.date,
            savedAt = savedAtMillis,
        )
        day.slots.forEach { slot ->
            queries.insertSlot(
                dayIndex = dayIndex,
                startMinute = slot.start.toLong(),
                endMinute = slot.end.toLong(),
                type = slot.type.name,
            )
        }
    }

    private fun loadDay(day: CachedDay): DaySchedule {
        val slots = queries.selectSlots(day.dayIndex).executeAsList().map { row ->
            OutageSlot(
                start = row.startMinute.toInt(),
                end = row.endMinute.toInt(),
                type = SlotType.entries.firstOrNull { it.name == row.type } ?: SlotType.MAYBE,
            )
        }
        return DaySchedule(date = day.date, slots = slots)
    }
}
