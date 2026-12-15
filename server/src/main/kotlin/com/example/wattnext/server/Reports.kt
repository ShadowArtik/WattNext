package com.example.wattnext.server

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

// Позначка від застосунку (тіло POST /reports), наприклад {"operator":"KYIV","queue":"20.1","hasLight":false}
@Serializable
data class ReportRequest(
    val operator: String,
    val queue: String,
    val hasLight: Boolean,
)

// Відповідь сервера: скільки людей черги за останню годину повідомили «Є світло» і «Немає світла»
@Serializable
data class QueueReports(
    val withLight: Int,
    val withoutLight: Int,
)

// Захист від сміття: оператор — латинські великі літери ("KYIV", "DNIPRO_DTEK"), черга — "20.1", "6.2"
fun ReportRequest.isValid(): Boolean =
    operator.matches(Regex("[A-Z_]{1,20}")) && queue.matches(Regex("\\d{1,2}\\.\\d"))

// Сховище позначок. Інтерфейс потрібен, щоб тести маршрутів могли підставити просту версію в пам'яті
interface ReportStorage {
    suspend fun add(report: ReportRequest)
    suspend fun lastHour(operator: String, queue: String): QueueReports
}

// Справжнє сховище — таблиця reports у PostgreSQL
class PostgresReportStorage(private val database: Database) : ReportStorage {

    // JDBC блокує потік, поки база відповідає, тому виконуємо його в Dispatchers.IO —
    // окремому пулі потоків для очікування, щоб не гальмувати обробку інших запитів
    override suspend fun add(report: ReportRequest) = withContext(Dispatchers.IO) {
        database.connect { connection ->
            // Знаки ? — параметри: значення передаються окремо від тексту SQL, тож SQL-ін'єкція неможлива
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
                    result.next()  // COUNT завжди повертає рівно один рядок
                    QueueReports(
                        withLight = result.getInt("with_light"),
                        withoutLight = result.getInt("without_light"),
                    )
                }
            }
        }
    }
}
