package com.example.wattnext.data

import com.example.wattnext.db.WattNextDatabase
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

// Історія для статистики: для кожної черги й дати — скільки хвилин без світла за графіком
class HistoryStorage(database: WattNextDatabase) {

    // Згенеровані SQLDelight функції запитів із файлу DayHistory.sq
    private val queries = database.dayHistoryQueries

    // Записати дні свіжого графіка. Дні без опублікованого графіка пропускаємо — про них ще нічого не відомо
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

    // Хвилини без світла за потрібні дати: словник «дата -> хвилини».
    // Дат, про які немає даних, у словнику не буде
    fun minutesOff(address: UserAddress, dates: List<String>): Map<String, Int> =
        queries.selectHistory(address.operator.name, address.queue, dates)
            .executeAsList()
            .associate { row -> row.date to row.minutesOff.toInt() }

    // Статистика за 7 днів, що закінчуються сьогоднішнім днем (від найстаршого до сьогодні)
    fun lastWeek(address: UserAddress, today: LocalDate): List<DayStat> {
        // 6 днів тому, 5 днів тому, … 0 днів тому (сьогодні)
        val days = (6 downTo 0).map { daysAgo -> today.minus(daysAgo, DateTimeUnit.DAY) }
        val minutes = minutesOff(address, days.map { it.dateText() })

        return days.map { day ->
            DayStat(
                label = "${day.weekdayShort()} ${day.dateText().take(2)}",  // "Вт 08"
                hoursOff = minutes[day.dateText()]?.let { it / 60.0 },     // хвилини -> години; немає даних -> null
            )
        }
    }
}
