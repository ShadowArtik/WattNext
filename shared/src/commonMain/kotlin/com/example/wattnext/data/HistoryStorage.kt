package com.example.wattnext.data

import com.example.wattnext.db.WattNextDatabase
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

// Історія для статистики: для кожної черги й дати — скільки хвилин без світла за графіком
class HistoryStorage(database: WattNextDatabase) {

    private val queries = database.dayHistoryQueries

    // Дні без опублікованого графіка пропускаємо — про них ще нічого не відомо
    fun record(address: UserAddress, schedule: QueueSchedule) {
        queries.transaction {
            listOf(schedule.today, schedule.tomorrow)
                .filter { day -> day.slots.isNotEmpty() }
                .forEach { day ->
                    queries.saveHistoryDay(
                        operatorName = address.operator.name,
                        queue = address.queue,
                        date = day.date,
                        minutesOff = day.minutesOff().toLong(),
                    )
                }
        }
    }

    // Дат без даних у словнику не буде
    fun minutesOff(address: UserAddress, dates: List<String>): Map<String, Int> =
        queries.selectHistory(address.operator.name, address.queue, dates)
            .executeAsList()
            .associate { row -> row.date to row.minutesOff.toInt() }

    // 7 днів до сьогодні включно, від найстаршого
    fun lastWeek(address: UserAddress, today: LocalDate): List<DayStat> {
        val days = (6 downTo 0).map { daysAgo -> today.minus(daysAgo, DateTimeUnit.DAY) }
        val minutes = minutesOff(address, days.map { it.dateText() })

        return days.map { day ->
            DayStat(
                label = "${day.weekdayShort()} ${day.dateText().take(2)}",  // "Вт 08"
                hoursOff = minutes[day.dateText()]?.let { it / 60.0 },     // null — немає даних
            )
        }
    }
}
