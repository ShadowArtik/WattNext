package com.example.wattnext.data

import com.example.wattnext.db.WattNextDatabase

// Позначка «Є / Немає світла», що чекає на надсилання
data class LightReport(
    val id: Long,              // номер рядка в таблиці pendingReport — за ним видаляємо після надсилання
    val operator: Operator,
    val queue: String,
    val hasLight: Boolean,
    val createdAtMillis: Long, // коли натиснуто кнопку
)

// Черга ненадісланих позначок у локальній базі (таблиця pendingReport).
// Застосунок спершу кладе позначку сюди, а потім пробує надіслати — так вона не губиться без інтернету
class ReportQueue(database: WattNextDatabase) {

    // Згенеровані SQLDelight функції запитів із файлу PendingReport.sq
    private val queries = database.pendingReportQueries

    // Додати позначку для черги з адреси
    fun add(address: UserAddress, hasLight: Boolean, atMillis: Long) {
        queries.insertPending(
            operatorName = address.operator.name,
            queue = address.queue,
            hasLight = if (hasLight) 1L else 0L,
            createdAt = atMillis,
        )
    }

    // Усі позначки, що чекають, від найстарішої. Рядки з невідомим оператором пропускаємо
    fun all(): List<LightReport> =
        queries.selectPending().executeAsList().mapNotNull { row ->
            val operator = Operator.entries.firstOrNull { it.name == row.operatorName } ?: return@mapNotNull null
            LightReport(
                id = row.id,
                operator = operator,
                queue = row.queue,
                hasLight = row.hasLight == 1L,
                createdAtMillis = row.createdAt,
            )
        }

    // Позначку надіслано — прибрати з черги
    fun remove(id: Long) {
        queries.deletePending(id)
    }

    // Прибрати позначки, натиснуті раніше за момент beforeMillis (вони вже не відображають поточний стан)
    fun removeOlderThan(beforeMillis: Long) {
        queries.deleteOlderThan(beforeMillis)
    }
}
