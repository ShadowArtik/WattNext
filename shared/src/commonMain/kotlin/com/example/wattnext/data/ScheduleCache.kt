package com.example.wattnext.data

import com.example.wattnext.db.CachedDay
import com.example.wattnext.db.WattNextDatabase

// Кеш графіка в локальній базі: останній успішно завантажений графік на сьогодні й завтра.
// Зберігається лише один графік — для тієї адреси, яку завантажували останньою
class ScheduleCache(database: WattNextDatabase) {

    // Згенеровані SQLDelight функції запитів із файлу CachedSchedule.sq
    private val queries = database.cachedScheduleQueries

    // Зберегти графік, замінивши попередній
    fun save(address: UserAddress, schedule: QueueSchedule) {
        // Транзакція: усі команди виконуються як одна — або всі, або жодна
        queries.transaction {
            queries.clearSlots()
            queries.clearDays()
            saveDay(dayIndex = 0, address = address, day = schedule.today)
            saveDay(dayIndex = 1, address = address, day = schedule.tomorrow)
        }
    }

    // Прочитати збережений графік; null — кешу немає або він для іншої адреси
    fun load(address: UserAddress): QueueSchedule? {
        val days = queries.selectDays().executeAsList()
        if (days.size != 2) return null

        // Кеш іншої черги нам не підходить: показати чужий графік гірше, ніж нічого
        val sameAddress = days.all { it.operatorName == address.operator.name && it.queue == address.queue }
        if (!sameAddress) return null

        return QueueSchedule(
            today = loadDay(days[0]),
            tomorrow = loadDay(days[1]),
        )
    }

    private fun saveDay(dayIndex: Long, address: UserAddress, day: DaySchedule) {
        queries.insertDay(
            dayIndex = dayIndex,
            operatorName = address.operator.name,
            queue = address.queue,
            date = day.date,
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
