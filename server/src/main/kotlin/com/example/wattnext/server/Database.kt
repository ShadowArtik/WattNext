package com.example.wattnext.server

import java.sql.Connection
import java.sql.DriverManager

// PostgreSQL через JDBC. За замовчуванням — як у docker-compose.yml; DB_URL, DB_USER, DB_PASSWORD перевизначають
class Database(
    val url: String = System.getenv("DB_URL") ?: "jdbc:postgresql://127.0.0.1:5432/wattnext",
    private val user: String = System.getenv("DB_USER") ?: "wattnext",
    private val password: String = System.getenv("DB_PASSWORD") ?: "wattnext",
) {

    fun <T> connect(block: (Connection) -> T): T =
        DriverManager.getConnection(url, user, password).use(block)

    // Безпечно викликати при кожному запуску (IF NOT EXISTS)
    fun createTables() {
        connect { connection ->
            connection.createStatement().use { statement ->
                statement.execute(CREATE_REPORTS)
                statement.execute(CREATE_REPORTS_INDEX)
            }
        }
    }

    private companion object {
        const val CREATE_REPORTS = """
            CREATE TABLE IF NOT EXISTS reports (
                id         BIGSERIAL   PRIMARY KEY,             -- номер запису, база видає сама: 1, 2, 3…
                operator   TEXT        NOT NULL,                -- оператор, як enum у застосунку: "KYIV"
                queue      TEXT        NOT NULL,                -- черга: "20.1"
                has_light  BOOLEAN     NOT NULL,                -- true — «Є світло», false — «Немає світла»
                created_at TIMESTAMPTZ NOT NULL DEFAULT now()   -- коли надіслано; час ставить сервер
            )
        """

        // Індекс під головний запит «позначки черги за останню годину»
        const val CREATE_REPORTS_INDEX = """
            CREATE INDEX IF NOT EXISTS reports_queue_time ON reports (operator, queue, created_at)
        """
    }
}
