package com.example.wattnext.server

import java.sql.Connection
import java.sql.DriverManager

// Підключення до PostgreSQL через JDBC — стандартний для Java/Kotlin спосіб працювати з реляційною базою.
// Параметри за замовчуванням збігаються з docker-compose.yml; змінні середовища DB_URL, DB_USER, DB_PASSWORD
// дозволяють підключитися до іншої бази без зміни коду
class Database(
    val url: String = System.getenv("DB_URL") ?: "jdbc:postgresql://127.0.0.1:5432/wattnext",
    private val user: String = System.getenv("DB_USER") ?: "wattnext",
    private val password: String = System.getenv("DB_PASSWORD") ?: "wattnext",
) {

    // Відкрити з'єднання, виконати block і обов'язково закрити з'єднання (use — навіть якщо сталася помилка)
    fun <T> connect(block: (Connection) -> T): T =
        DriverManager.getConnection(url, user, password).use(block)

    // Створити таблицю позначок, якщо її ще немає (IF NOT EXISTS — безпечно викликати при кожному запуску)
    fun createTables() {
        connect { connection ->
            connection.createStatement().use { statement ->
                statement.execute(CREATE_REPORTS)
                statement.execute(CREATE_REPORTS_INDEX)
            }
        }
    }

    private companion object {
        // Одна позначка «Є / Немає світла» від одного користувача
        const val CREATE_REPORTS = """
            CREATE TABLE IF NOT EXISTS reports (
                id         BIGSERIAL   PRIMARY KEY,             -- номер запису, база видає сама: 1, 2, 3…
                operator   TEXT        NOT NULL,                -- оператор, як enum у застосунку: "KYIV"
                queue      TEXT        NOT NULL,                -- черга: "20.1"
                has_light  BOOLEAN     NOT NULL,                -- true — «Є світло», false — «Немає світла»
                created_at TIMESTAMPTZ NOT NULL DEFAULT now()   -- коли надіслано; час ставить сервер
            )
        """

        // Індекс для головного запиту «позначки черги за останню годину»: база знаходить їх, не переглядаючи всю таблицю
        const val CREATE_REPORTS_INDEX = """
            CREATE INDEX IF NOT EXISTS reports_queue_time ON reports (operator, queue, created_at)
        """
    }
}
