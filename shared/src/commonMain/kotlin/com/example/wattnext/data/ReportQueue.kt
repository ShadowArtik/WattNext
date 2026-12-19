package com.example.wattnext.data

import com.example.wattnext.db.WattNextDatabase

// Позначка «Є / Немає світла», що чекає на надсилання
data class LightReport(
    val id: Long,              // за ним видаляємо після надсилання
    val operator: Operator,
    val queue: String,
    val hasLight: Boolean,
    val createdAtMillis: Long,
)

// Ненадіслані позначки в локальній базі — без інтернету вони не губляться
class ReportQueue(database: WattNextDatabase) {

    private val queries = database.pendingReportQueries

    fun add(address: UserAddress, hasLight: Boolean, atMillis: Long) {
        queries.insertPending(
            operatorName = address.operator.name,
            queue = address.queue,
            hasLight = if (hasLight) 1L else 0L,
            createdAt = atMillis,
        )
    }

    // Від найстарішої; рядки з невідомим оператором пропускаємо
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

    fun remove(id: Long) {
        queries.deletePending(id)
    }

    fun removeOlderThan(beforeMillis: Long) {
        queries.deleteOlderThan(beforeMillis)
    }
}
