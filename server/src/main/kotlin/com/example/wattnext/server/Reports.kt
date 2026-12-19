package com.example.wattnext.server

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

// Тіло POST /reports, наприклад {"operator":"KYIV","queue":"20.1","hasLight":false}
@Serializable
data class ReportRequest(
    val operator: String,
    val queue: String,
    val hasLight: Boolean,
)

// Кількість позначок черги за останню годину
@Serializable
data class QueueReports(
    val withLight: Int,
    val withoutLight: Int,
)

// Захист від сміття: оператор — латинські великі літери ("KYIV", "DNIPRO_DTEK"), черга — "20.1", "6.2"
fun ReportRequest.isValid(): Boolean =
    operator.matches(Regex("[A-Z_]{1,20}")) && queue.matches(Regex("\\d{1,2}\\.\\d"))

// Інтерфейс — щоб тести маршрутів могли підставити версію в пам'яті
interface ReportStorage {
    suspend fun add(report: ReportRequest)
    suspend fun lastHour(operator: String, queue: String): QueueReports
}

class PostgresReportStorage(private val database: Database) : ReportStorage {

    // JDBC блокує потік — виконуємо в Dispatchers.IO, щоб не гальмувати інші запити
    override suspend fun add(report: ReportRequest) = withContext(Dispatchers.IO) {
        database.connect { connection ->
            // Параметри ? передаються окремо від SQL — захист від SQL-ін'єкцій
            connection.prepareStatement(
                "INSERT INTO reports (operator, queue, has_light) VALUES (?, ?, ?)"
            ).use { statement ->
                statement.setString(1, report.operator)
                statement.setString(2, report.queue)
                statement.setBoolean(3, report.hasLight)
                statement.executeUpdate()
            }
        }
        Unit
    }

    override suspend fun lastHour(operator: String, queue: String): QueueReports = withContext(Dispatchers.IO) {
        database.connect { connection ->
            // COUNT(*) FILTER (WHERE …) — PostgreSQL рахує дві кількості за один прохід таблиці
            connection.prepareStatement(
                """
                SELECT COUNT(*) FILTER (WHERE has_light)     AS with_light,
                       COUNT(*) FILTER (WHERE NOT has_light) AS without_light
                FROM reports
                WHERE operator = ? AND queue = ? AND created_at > now() - INTERVAL '1 hour'
                """
            ).use { statement ->
                statement.setString(1, operator)
                statement.setString(2, queue)
                statement.executeQuery().use { result ->
                    result.next()
                    QueueReports(
                        withLight = result.getInt("with_light"),
                        withoutLight = result.getInt("without_light"),
                    )
                }
            }
        }
    }
}
